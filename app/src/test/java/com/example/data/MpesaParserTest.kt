package com.pesalytics.data

import com.pesalytics.model.TransactionType.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** Formats follow real Safaricom messages; all names, numbers and receipts are made up. */
class MpesaParserTest {
    private val enrichments = mutableMapOf<String, MpesaParser.FulizaEnrichment>()
    private fun parse(body: String) = runBlocking { MpesaParser.parseMpesaSms(body, 0L, emptyList(), enrichments) }
    private fun one(body: String) = parse(body).single()

    @Test fun sendMoney() {
        val t = one("TEST000001 Confirmed. Ksh650.00 sent to JANE  DOE on 2/11/26 at 6:10 PM. New M-PESA balance is Ksh210.00. Transaction cost, Ksh13.00. Amount you can transact within the day is 498,000.00.")
        assertEquals(SEND_MONEY, t.type); assertEquals(650.0, t.amount, 0.0); assertEquals(13.0, t.fee, 0.0); assertEquals(210.0, t.balanceAfter, 0.0)
    }

    @Test fun paybillSentToForAccount() {
        val t = one("TEST000002 Confirmed. Ksh240.00 sent to SAMPLE UNIVERSITY (SU) for account SHOP on 2/11/26 at 3:33 PM New M-PESA balance is Ksh900.00. Transaction cost, Ksh5.00.Amount you can transact within the day is 499,000.00.")
        assertEquals(PAYBILL, t.type); assertEquals("SHOP", t.accountRef); assertEquals(5.0, t.fee, 0.0)
    }

    @Test fun receivedFromCompany() {
        val t = one("TEST000003 Confirmed.You have received Ksh7,500.00 from  SAMPLE CAPITAL LTD            1234567 on 3/11/26 at 9:20 PM New M-PESA balance is Ksh7,500.00.")
        assertEquals(RECEIVE_MONEY, t.type); assertEquals(7500.0, t.amount, 0.0)
    }

    @Test fun fulizaRepaymentCurrentWording() {
        val t = one("TEST000004\n Confirmed. Ksh 61.20 from your Fuliza M-PESA has been used to fully pay your outstanding Fuliza M-PESA. Available Fuliza M-PESA limit is Ksh 400.00. Your Fuliza M-PESA balance is 5120.75.")
        assertEquals(FULIZA, t.type); assertEquals("Fuliza Full Repayment", t.category); assertEquals(400.0, t.fulizaLimitAfter, 0.0)
    }

    @Test fun fulizaCompanionMessageKeepsAmountAndAddsNoRow() {
        val rows = parse("TEST000005 Confirmed. Fuliza M-PESA amount is Ksh 60.59. Access Fee charged Ksh 0.61. Total Fuliza M-PESA outstanding amount is Ksh61.20 due on 04/01/27. To check daily charges, Dial *334#OK Select Query Charges")
        assertTrue(rows.isEmpty())
        assertEquals(60.59, enrichments.getValue("TEST000005").amount, 0.0)
    }

    @Test fun cashDepositIsATransferNotAnExpense() {
        val t = one("AB1DEP0001 Confirmed. on 6/12/26 at 8:00 AM Give Ksh500.00 cash to SAMPLE AGENT SHOP New M-PESA balance is Ksh1,000.00.")
        assertEquals(MANUAL_TRANSFER, t.type); assertEquals("Cash Deposit", t.category); assertEquals(1000.0, t.balanceAfter, 0.0)
    }

    @Test fun unfamiliarMshwariWordingStaysATransfer() {
        val t = one("AB1MSW0001 Confirmed. You have transferred Ksh200.00 to M-Shwari. M-PESA balance is Ksh50.00.")
        assertEquals(MSHWARI_TRANSFER, t.type); assertEquals(200.0, t.amount, 0.0)
    }

    @Test fun nonTransactionsProduceNothing() {
        listOf(
            "Failed. You do not have enough money in your M-PESA account to send Ksh500.00. Your M-PESA balance is Ksh20.00.",
            "AB1BAL0001 Confirmed. Your account balance was: M-PESA Account : Ksh5,000.00 Business Account : Ksh0.00 on 6/12/26 at 8:00 AM. Transaction cost, Ksh0.00.",
            "Your Fuliza M-PESA limit has been increased to Ksh2,000.00. Dial *234# to opt in.",
            "AB1REV0001 Confirmed. Transaction TEST000006 has been reversed. Your account balance is now Ksh730.00."
        ).forEach { assertTrue(it, parse(it).isEmpty()) }
    }

    @Test fun cleanupPredicateKeepsRealTransactions() {
        assertTrue(MpesaParser.isNonTransactionSms("AB1BAL0001 Confirmed. Your M-PESA balance was Ksh5,000.00 on 6/12/26."))
        assertTrue(MpesaParser.isNonTransactionSms("Failed. You do not have enough money to send Ksh5.00."))
        assertFalse(MpesaParser.isNonTransactionSms("TEST000007 Confirmed. Ksh45.00 paid to SAMPLE SHOP. on 2/11/26 at 4:54 PM.New M-PESA balance is Ksh730.00."))
        assertFalse(MpesaParser.isNonTransactionSms("AB1DEP0001 Confirmed. on 6/12/26 at 8:00 AM Give Ksh500.00 cash to SAMPLE AGENT New M-PESA balance is Ksh1,000.00."))
    }
}
