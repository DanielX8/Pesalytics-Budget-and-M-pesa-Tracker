package com.pesalytics.data

import com.pesalytics.model.Transaction
import com.pesalytics.model.TransactionType

/** Turns M-PESA SMS text into transactions. Pure Kotlin so it can be unit tested. */
object MpesaParser {
    /** Fuliza companion-SMS details for the paired transaction (same receipt ref). */
    data class FulizaEnrichment(val outstanding: Double, val dueDate: String?, val accessFee: Double, val amount: Double)

    private data class SmsFields(
        val receipt: String,
        val amount: Double,
        val payee: String,
        val balance: Double,
        val fee: Double,
        val accountRef: String?
    )

    fun parseMpesaSms(
        body: String,
        timestamp: Long,
        customRules: List<com.pesalytics.model.CustomRule>,
        pendingEnrichments: MutableMap<String, FulizaEnrichment>
    ): List<Transaction> {
        val results = mutableListOf<Transaction>()

        // Fuliza companion SMS: captures outstanding balance, access fee, and due date.
        // Stores in pendingEnrichments map — applied to the paired transaction after all SMS are parsed,
        // fixing the timing bug where enrichFulizaTransaction fired before insertTransactions.
        if (body.contains("Total Fuliza M-PESA outstanding amount is", ignoreCase = true)) {
            val outstandingRegex = Regex(
                """([A-Z0-9]+).*?Fuliza M-PESA amount is Ksh\s*([\d,]+\.\d{2}).*?Access Fee charged Ksh\s*([\d,]+\.\d{2}).*?Total Fuliza M-PESA outstanding amount is Ksh([\d,]+\.\d{2}).*?[Dd]ue on (\d{1,2}/\d{1,2}/\d{2,4})""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )
            outstandingRegex.find(body)?.let { match ->
                val ref = match.groupValues[1]
                val fulizaAmount = match.groupValues[2].replace(",", "").toDoubleOrNull() ?: 0.0
                val accessFee = match.groupValues[3].replace(",", "").toDoubleOrNull() ?: 0.0
                val outstandingBalance = match.groupValues[4].replace(",", "").toDoubleOrNull() ?: 0.0
                val dueDate = match.groupValues[5]
                pendingEnrichments[ref] = FulizaEnrichment(outstandingBalance, dueDate, accessFee, fulizaAmount)
            }
            return results // empty — no duplicate transaction for the companion SMS
        }

        // === Fuliza repayment ("has been used to fully/partially pay your outstanding Fuliza M-PESA") ===
        if (body.contains("has been used to", ignoreCase = true) &&
            body.contains("pay your outstanding Fuliza", ignoreCase = true)) {
            val fulizaRepayRegex = Regex(
                """([A-Z0-9]+)\s+Confirmed\.\s+Ksh\s*([\d,]+\.\d{2})\s+from your (?:Fuliza )?M-PESA has been used to (?:fully|partially) pay your outstanding Fuliza M-PESA\.?\s*(?:Your )?[Aa]vailable Fuliza M-PESA limit is Ksh\s*([\d,]+\.\d{2})\.?\s*Your (?:Fuliza )?M-PESA balance is\s*(?:Ksh\s*)?([\d,]+\.?\d{0,2})\.?""",
                RegexOption.IGNORE_CASE
            )
            fulizaRepayRegex.find(body)?.let { m ->
                val receipt = m.groupValues[1]
                val amount = m.groupValues[2].replace(",", "").toDoubleOrNull() ?: 0.0
                val availableLimit = m.groupValues[3].replace(",", "").toDoubleOrNull() ?: 0.0
                val mpesaBalance = m.groupValues[4].replace(",", "").toDoubleOrNull() ?: 0.0
                results.add(Transaction(
                    amount = amount,
                    payee = "Fuliza M-PESA",
                    timestamp = timestamp,
                    type = TransactionType.FULIZA,
                    remoteRef = receipt,
                    category = if (body.contains("fully", ignoreCase = true))
                        "Fuliza Full Repayment"
                    else
                        "Fuliza Partial Repayment",
                    fee = 0.0,
                    balanceAfter = mpesaBalance,
                    fulizaLimitAfter = availableLimit,
                    fulizaOutstandingBalance = 0.0,
                    originalSms = body
                ))
                return results
            }
        }

        // === Mshwari transfer — insert before RECEIVE_MONEY to avoid misclassification ===
        if (body.contains("M-Shwari", ignoreCase = true) && body.contains("transferred", ignoreCase = true)) {
            val mshwariWithdrawRegex = Regex(
                """([A-Z0-9]+)\s+Confirmed\.?\s*Ksh\s*([\d,]+\.\d{2})\s+transferred from (?:your )?M-Shwari (?:saving |savings |lock savings )?account on\s+(\d{1,2}/\d{1,2}/\d{2,4})\s+at\s+(\d{1,2}:\d{2}\s*[APM]{2})\.?\s*(?:New )?M-Shwari (?:saving |savings |lock savings )?account balance is Ksh\s*([\d,]+\.\d{2})\.?\s*(?:New )?M-PESA balance is Ksh\s*([\d,]+\.\d{2})""",
                RegexOption.IGNORE_CASE
            )
            val mshwariDepositRegex = Regex(
                """([A-Z0-9]+)\s+Confirmed\.?\s*Ksh\s*([\d,]+\.\d{2})\s+transferred to (?:your )?M-Shwari (?:saving |savings |lock savings )?account on\s+(\d{1,2}/\d{1,2}/\d{2,4})\s+at\s+(\d{1,2}:\d{2}\s*[APM]{2})\.?\s*(?:New )?M-PESA balance is Ksh\s*([\d,]+\.\d{2})\.?\s*(?:New )?M-Shwari (?:saving |savings |lock savings )?account balance is Ksh\s*([\d,]+\.\d{2})""",
                RegexOption.IGNORE_CASE
            )
            mshwariWithdrawRegex.find(body)?.let { m ->
                val amount = m.groupValues[2].replace(",", "").toDoubleOrNull() ?: 0.0
                val mshwariBalance = m.groupValues[5].replace(",", "").toDoubleOrNull() ?: 0.0
                val mpesaBalance = m.groupValues[6].replace(",", "").toDoubleOrNull() ?: 0.0
                results.add(Transaction(
                    amount = amount, payee = "M-Shwari", timestamp = timestamp,
                    type = TransactionType.MSHWARI_TRANSFER, remoteRef = m.groupValues[1],
                    category = "Savings", fee = 0.0,
                    balanceAfter = mpesaBalance, mshwariBalanceAfter = mshwariBalance, originalSms = body
                ))
                return results
            }
            mshwariDepositRegex.find(body)?.let { m ->
                val amount = m.groupValues[2].replace(",", "").toDoubleOrNull() ?: 0.0
                val mpesaBalance = m.groupValues[5].replace(",", "").toDoubleOrNull() ?: 0.0
                val mshwariBalance = m.groupValues[6].replace(",", "").toDoubleOrNull() ?: 0.0
                results.add(Transaction(
                    amount = amount, payee = "M-Shwari", timestamp = timestamp,
                    type = TransactionType.MSHWARI_TRANSFER, remoteRef = m.groupValues[1],
                    category = "Savings", fee = 0.0,
                    balanceAfter = mpesaBalance, mshwariBalanceAfter = mshwariBalance, originalSms = body
                ))
                return results
            }
        }

        // M-Shwari wording the strict patterns don't know yet: keep it as a transfer.
        if (body.contains("M-Shwari", ignoreCase = true) && body.contains("transferred", ignoreCase = true) &&
            body.contains("Confirmed", ignoreCase = true) && !body.startsWith("Failed", ignoreCase = true)) {
            fun money(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE).find(body)
                ?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
            val amount = money("""Ksh\s*([\d,]+\.\d{2})""")
            if (amount > 0.0) {
                results.add(Transaction(
                    amount = amount, payee = "M-Shwari", timestamp = timestamp,
                    type = TransactionType.MSHWARI_TRANSFER,
                    remoteRef = Regex("^[A-Z0-9]+").find(body)?.value ?: "SMS_$timestamp",
                    category = "Savings", fee = 0.0,
                    balanceAfter = money("""M-PESA balance is Ksh\s*([\d,]+\.\d{2})"""),
                    mshwariBalanceAfter = money("""M-Shwari [a-z ]*balance is Ksh\s*([\d,]+\.\d{2})"""),
                    originalSms = body
                ))
                return results
            }
        }

        // === Pochi la Biashara (business wallet owner) ===
        // P2/P3: internal M-PESA ↔ Pochi transfers ("has been moved from your X account to your Y account")
        if (body.contains("has been moved from your", ignoreCase = true) &&
            body.contains("account to your", ignoreCase = true)) {
            val pochiTransferRegex = Regex(
                """([A-Z0-9]+)\s+Confirmed,\s+Ksh\s*([\d,]+\.\d{2})\s+has been moved from your (M-PESA|Pochi|business) account to your (M-PESA|Pochi|business) account on\s+(\d{1,2}/\d{1,2}/\d{2,4})\s+at\s+(\d{1,2}:\d{2}\s*[APM]{2})\.?\s*New (?:business|Pochi) balance is Ksh\s*([\d,]+\.\d{2})\.?\s*New M-PESA balance is Ksh\s*([\d,]+\.\d{2})""",
                RegexOption.IGNORE_CASE
            )
            pochiTransferRegex.find(body)?.let { m ->
                val sourceAccount = m.groupValues[3]
                val amount = m.groupValues[2].replace(",", "").toDoubleOrNull() ?: 0.0
                val pochiBalance = m.groupValues[7].replace(",", "").toDoubleOrNull() ?: 0.0
                val mpesaBalance = m.groupValues[8].replace(",", "").toDoubleOrNull() ?: 0.0
                val category = "Business"
                results.add(Transaction(
                    amount = amount, payee = "Pochi la Biashara", timestamp = timestamp,
                    type = TransactionType.POCHI_TRANSFER, remoteRef = m.groupValues[1],
                    category = category, fee = 0.0,
                    balanceAfter = mpesaBalance, pochiBalanceAfter = pochiBalance, originalSms = body
                ))
                return results
            }
        }

        // P4: customer payment received into Pochi ("You have received...New Pochi/business balance is")
        if ((body.contains("New Pochi balance is", ignoreCase = true) ||
             body.contains("New business balance is", ignoreCase = true)) &&
            body.contains("You have received", ignoreCase = true)) {
            val pochiReceiveRegex = Regex(
                """([A-Z0-9]+)\s+Confirmed\.\s*You have received Ksh\s*([\d,]+\.\d{2})\s+from\s+(.+?)\s+on\s+(\d{1,2}/\d{1,2}/\d{2,4})\s+at\s+(\d{1,2}:\d{2}\s*[APM]{2})\.?\s*New (?:Pochi|business) balance is Ksh\s*([\d,]+\.\d{2})""",
                RegexOption.IGNORE_CASE
            )
            pochiReceiveRegex.find(body)?.let { m ->
                val amount = m.groupValues[2].replace(",", "").toDoubleOrNull() ?: 0.0
                val payer = m.groupValues[3].trim().replace(Regex("\\s+"), " ")
                val pochiBalance = m.groupValues[6].replace(",", "").toDoubleOrNull() ?: 0.0
                results.add(Transaction(
                    amount = amount, payee = payer, timestamp = timestamp,
                    type = TransactionType.POCHI_RECEIVE, remoteRef = m.groupValues[1],
                    category = "Business", fee = 0.0,
                    balanceAfter = 0.0, pochiBalanceAfter = pochiBalance, originalSms = body
                ))
                return results
            }
        }

        // P1: send from business wallet to a person ("Confirmed. Ksh...sent to...New Pochi/business balance is")
        if ((body.contains("New business balance is", ignoreCase = true) ||
             body.contains("New Pochi balance is", ignoreCase = true)) &&
            body.contains("sent to", ignoreCase = true)) {
            val pochiSendRegex = Regex(
                """([A-Z0-9]+)\s+Confirmed\.\s*Ksh\s*([\d,]+\.\d{2})\s+sent to\s+(.+?)\s+on\s+(\d{1,2}/\d{1,2}/\d{2,4})\s+at\s+(\d{1,2}:\d{2}\s*[APM]{2})\.?\s*New (?:Pochi|business) balance is Ksh\s*([\d,]+\.\d{2})""",
                RegexOption.IGNORE_CASE
            )
            pochiSendRegex.find(body)?.let { m ->
                val amount = m.groupValues[2].replace(",", "").toDoubleOrNull() ?: 0.0
                val payee = m.groupValues[3].trim()
                val pochiBalance = m.groupValues[6].replace(",", "").toDoubleOrNull() ?: 0.0
                results.add(Transaction(
                    amount = amount, payee = payee, timestamp = timestamp,
                    type = TransactionType.POCHI_SEND, remoteRef = m.groupValues[1],
                    category = "Business", fee = 0.0,
                    balanceAfter = 0.0, pochiBalanceAfter = pochiBalance, originalSms = body
                ))
                return results
            }
        }

        // Secondary Fuliza Overdraft Match
        val fulizaRegex = Regex("Fuliza M-Pesa amount is Ksh([\\d,]+\\.\\d{2})", RegexOption.IGNORE_CASE)
        val fulizaMatch = fulizaRegex.find(body)
        val usedFulizaAmount = fulizaMatch?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

        data class RuleEntry(val type: TransactionType, val regex: Regex, val extract: (MatchResult) -> SmsFields?)

        val rules = listOf(
            // Cash deposit at an agent: the user's own money moving into M-PESA, so neither income nor spend.
            RuleEntry(TransactionType.MANUAL_TRANSFER, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*[APM]{2})\\s*Give Ksh\\s*([\\d,]+\\.\\d{2})\\s+cash to\\s+(.+?)\\s*New M-PESA balance is Ksh\\s*([\\d,]+\\.\\d{2})", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[4].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues[5].trim().trimEnd('.'), m.groupValues[6].replace(",","").toDoubleOrNull() ?: 0.0, 0.0, null)
            },
            RuleEntry(TransactionType.BUY_GOODS, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*Ksh([\\d,]+\\.\\d{2})\\s+paid to\\s+(.+?)\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*[APM]{2})\\.?\\s*New M-PESA balance is Ksh([\\d,]+\\.\\d{2})\\.(?:\\s*Transaction cost,?\\s*Ksh([\\d,]+\\.\\d{2})\\.?)?", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[2].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues[3].trim().trimEnd('.'), m.groupValues[6].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues.getOrNull(7)?.replace(",","")?.toDoubleOrNull() ?: 0.0, null)
            },
            RuleEntry(TransactionType.PAYBILL, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*Ksh([\\d,]+\\.\\d{2})\\s+(?:sent to|paid to)\\s+(.+?)\\.?\\s*(?:for account|Account Number)\\s+(.+?)\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*[APM]{2})\\.?\\s*New M-PESA balance is Ksh([\\d,]+\\.\\d{2})\\.(?:\\s*Transaction cost,?\\s*Ksh([\\d,]+\\.\\d{2})\\.?)?", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[2].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues[3].trim().trimEnd('.'), m.groupValues[7].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues.getOrNull(8)?.replace(",","")?.toDoubleOrNull() ?: 0.0, m.groupValues[4].trim())
            },
            RuleEntry(TransactionType.SEND_MONEY, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*Ksh([\\d,]+\\.\\d{2})\\s+sent to\\s+(.+?)\\s+(\\d{7,15})\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*[APM]{2})\\.?\\s*New M-PESA balance is Ksh([\\d,]+\\.\\d{2})\\.(?:\\s*Transaction cost,?\\s*Ksh([\\d,]+\\.\\d{2})\\.?)?", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[2].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues[3].trim(), m.groupValues[7].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues.getOrNull(8)?.replace(",","")?.toDoubleOrNull() ?: 0.0, null)
            },
            RuleEntry(TransactionType.RECEIVE_MONEY, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*You have received Ksh([\\d,]+\\.\\d{2})\\s+from\\s+(.+?)\\s+(\\d{7,15})\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*[APM]{2})\\.?\\s*New M-PESA balance is Ksh([\\d,]+\\.\\d{2})", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[2].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues[3].trim(), m.groupValues[7].replace(",","").toDoubleOrNull() ?: 0.0, 0.0, null)
            },
            RuleEntry(TransactionType.WITHDRAW, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*[APM]{2})\\s+Withdraw Ksh([\\d,]+\\.\\d{2})\\s+from\\s+(.+?)\\.?\\s*New M-PESA balance is Ksh([\\d,]+\\.\\d{2})\\.(?:\\s*Transaction cost,?\\s*Ksh([\\d,]+\\.\\d{2})\\.?)?", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[4].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues[5].trim().trimEnd('.'), m.groupValues[6].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues.getOrNull(7)?.replace(",","")?.toDoubleOrNull() ?: 0.0, null)
            },
            RuleEntry(TransactionType.AIRTIME, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*You bought Ksh([\\d,]+\\.\\d{2})\\s+of airtime on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*[APM]{2})\\.?\\s*New M-PESA balance is Ksh([\\d,]+\\.\\d{2})\\.(?:\\s*Transaction cost,?\\s*Ksh([\\d,]+\\.\\d{2})\\.?)?", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[2].replace(",","").toDoubleOrNull() ?: 0.0, "Safaricom", m.groupValues[5].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues.getOrNull(6)?.replace(",","")?.toDoubleOrNull() ?: 0.0, null)
            },
            RuleEntry(TransactionType.MANUAL_EXPENSE, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*Ksh([\\d,]+\\.\\d{2})\\s+deducted.*?settle your Fuliza", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[2].replace(",","").toDoubleOrNull() ?: 0.0, "Fuliza", 0.0, 0.0, null)
            },
            // Pochi la Biashara — payment to a business wallet (no account number, "sent to" phrasing)
            RuleEntry(TransactionType.SEND_MONEY, Regex("([A-Z0-9]+)\\s+Confirmed\\.?\\s*Ksh([\\d,]+\\.\\d{2})\\s+sent to\\s+(.+?)\\s+Pochi la Biashara\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}\\s*[APM]{2})\\.?\\s*New M-PESA balance is Ksh([\\d,]+\\.\\d{2})\\.(?:\\s*Transaction cost,?\\s*Ksh([\\d,]+\\.\\d{2})\\.?)?", RegexOption.IGNORE_CASE)) { m ->
                SmsFields(m.groupValues[1], m.groupValues[2].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues[3].trim(), m.groupValues[6].replace(",","").toDoubleOrNull() ?: 0.0, m.groupValues.getOrNull(7)?.replace(",","")?.toDoubleOrNull() ?: 0.0, null)
            }
        )

        var fields: SmsFields? = null
        var matchedType: TransactionType? = null

        for (rule in rules) {
            val match = rule.regex.find(body)
            if (match != null) {
                fields = rule.extract(match)
                matchedType = rule.type
                break
            }
        }

        // Fallback only for confirmed money movements; failed, reversed, balance and limit notices are not transactions.
        val looksLikeTransaction = body.contains("Confirmed", ignoreCase = true) &&
            !body.startsWith("Failed", ignoreCase = true) &&
            !body.contains("reversed", ignoreCase = true) &&
            listOf("sent to", "paid to", "received", "Withdraw", "airtime").any { body.contains(it, ignoreCase = true) }
        if (fields == null && looksLikeTransaction) {
            fields = fallbackParseSms(body, timestamp)
            if (fields != null) {
                matchedType = when {
                    body.contains("bought airtime", ignoreCase = true) -> TransactionType.AIRTIME
                    body.contains("Fuliza", ignoreCase = true) -> TransactionType.MANUAL_EXPENSE
                    body.contains("Withdraw", ignoreCase = true) -> TransactionType.WITHDRAW
                    body.contains("sent to", ignoreCase = true) -> TransactionType.SEND_MONEY
                    body.contains("received", ignoreCase = true) -> TransactionType.RECEIVE_MONEY
                    body.contains("paid to", ignoreCase = true) && body.contains("Account Number", ignoreCase = true) -> TransactionType.PAYBILL
                    body.contains("paid to", ignoreCase = true) -> TransactionType.BUY_GOODS
                    else -> TransactionType.MANUAL_EXPENSE
                }
            }
        }

        if (fields != null && matchedType != null && fields.amount > 0.0) {
            val payeeRaw = fields.payee.replace(Regex("\\s+\\d{4,}$"), "").trim()

            var category: String? = if (matchedType == TransactionType.MANUAL_TRANSFER) "Cash Deposit" else customRules.find { payeeRaw.contains(it.payeePattern, ignoreCase = true) }?.mappedCategory
                ?: MerchantCategoryEngine.categorize(payeeRaw)
            if (category == null) {
                category = when (matchedType) {
                    TransactionType.BUY_GOODS -> "Shopping"
                    TransactionType.PAYBILL -> "Bills"
                    TransactionType.SEND_MONEY -> "Transfer"
                    TransactionType.RECEIVE_MONEY -> "Income"
                    TransactionType.WITHDRAW -> "Cash"
                    TransactionType.AIRTIME -> "Airtime"
                    TransactionType.MANUAL_EXPENSE -> if (body.contains("Fuliza", ignoreCase = true)) "Fuliza" else "Other"
                    else -> "Other"
                }
            }

            val effectiveFuliza = if (matchedType == TransactionType.MANUAL_EXPENSE && body.contains("Fuliza", ignoreCase = true)) {
                if (usedFulizaAmount > 0.0) usedFulizaAmount else fields.amount
            } else {
                usedFulizaAmount
            }

            results.add(
                Transaction(
                    amount = fields.amount,
                    payee = payeeRaw,
                    timestamp = timestamp,
                    type = matchedType,
                    remoteRef = fields.receipt,
                    category = category,
                    fee = fields.fee,
                    balanceAfter = fields.balance,
                    accountRef = fields.accountRef,
                    isFeeTransaction = false,
                    usedFulizaAmount = effectiveFuliza,
                    originalSms = body
                )
            )
        }

        return results
    }

    private fun fallbackParseSms(body: String, timestamp: Long): SmsFields? {
        val refRegex = Regex("^[A-Z0-9]+")
        val ref = refRegex.find(body)?.value ?: "SMS_$timestamp"

        val kshRegex = Regex("Ksh([\\d,]+\\.\\d{2})")
        val amountMatch = kshRegex.find(body)
        val amount = amountMatch?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull() ?: return null

        var payee = "M-PESA"
        if (body.contains("sent to", ignoreCase = true)) {
            val toRegex = Regex("sent to (.*?)(?= on| for|\\.|$)")
            payee = toRegex.find(body)?.groupValues?.getOrNull(1)?.trim() ?: payee
        } else if (body.contains("paid to", ignoreCase = true)) {
            val toRegex = Regex("paid to (.*?)(?= on| for|\\.|$)")
            payee = toRegex.find(body)?.groupValues?.getOrNull(1)?.trim() ?: payee
        } else if (body.contains("from", ignoreCase = true)) {
            val fromRegex = Regex("from (.*?)(?= on| for|\\.|$)")
            payee = fromRegex.find(body)?.groupValues?.getOrNull(1)?.trim() ?: payee
        }

        var fee = 0.0
        val feeRegex = Regex("Transaction cost[s]?[^\\d]*([\\d,]+\\.\\d{2})", RegexOption.IGNORE_CASE)
        feeRegex.find(body)?.let { fee = it.groupValues[1].replace(",", "").toDoubleOrNull() ?: 0.0 }

        var balanceAfter = 0.0
        val balanceRegex = Regex("balance is Ksh([\\d,]+\\.\\d{2})", RegexOption.IGNORE_CASE)
        balanceRegex.find(body)?.let { balanceAfter = it.groupValues[1].replace(",", "").toDoubleOrNull() ?: 0.0 }

        var accountRef: String? = null
        val accountRegex = Regex("Account Number (.+?) on", RegexOption.IGNORE_CASE)
        accountRegex.find(body)?.let { accountRef = it.groupValues[1].trim() }

        return SmsFields(ref, amount, payee, balanceAfter, fee, accountRef)
    }

    private val BALANCE_ENQUIRY = Regex("""your [\w\- ]*balance was""", RegexOption.IGNORE_CASE)

    /** True for messages that moved no money. Deliberately narrow: it also drives deletion of old rows. */
    fun isNonTransactionSms(body: String): Boolean =
        !body.contains("Confirmed", ignoreCase = true) ||
            body.startsWith("Failed", ignoreCase = true) ||
            BALANCE_ENQUIRY.containsMatchIn(body)
}
