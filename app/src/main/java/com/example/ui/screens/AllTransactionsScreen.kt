package com.pesalytics.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pesalytics.R

import androidx.compose.material.icons.filled.Notifications
import com.pesalytics.patterns.isUncategorized
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.navigation.NavController
import com.pesalytics.ui.navigation.PayeeHistory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllTransactionsScreen(viewModel: PesaViewModel, initialFilter: String = "All", navController: NavController? = null, onNavigateBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTransaction by remember { mutableStateOf<com.pesalytics.model.Transaction?>(null) }
    var showTransactionDetails by remember { mutableStateOf(false) }
    var showCategoryEdit by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    // Supported filter chips — Fuliza only shown when Fuliza transactions exist
    val hasFuliza by remember(uiState.transactions) {
        derivedStateOf {
            uiState.transactions.any {
                it.type == com.pesalytics.model.TransactionType.FULIZA ||
                it.usedFulizaAmount > 0 ||
                it.fulizaOutstandingBalance > 0
            }
        }
    }
    val filterOptions by remember(hasFuliza, initialFilter) {
        derivedStateOf {
            buildList {
                addAll(listOf("All", "Send Money", "Received", "Paybill", "Buy Goods", "Withdraw", "Airtime"))
                if (hasFuliza) add("Fuliza")
                if (initialFilter !in this && initialFilter != "All") {
                    add(initialFilter)
                }
            }
        }
    }
    val expenseFilterOptions = remember(filterOptions) {
        filterOptions.filter { it != "Received" }
    }
    var selectedCategory by remember { mutableStateOf(
        if (initialFilter != "All" && initialFilter != "Received") "Expenses" else "All"
    ) }
    var selectedFilter by remember { mutableStateOf(if (initialFilter in filterOptions) initialFilter else filterOptions[0]) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAccountScope by remember { mutableStateOf(com.pesalytics.model.AccountScope.ALL) }

    val monthFormat = remember { java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault()) }
    val currentMonth = remember { monthFormat.format(java.util.Date()) }
    var selectedMonth by remember { mutableStateOf(currentMonth) }
    
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    androidx.compose.runtime.LaunchedEffect(selectedMonth) {
        selectedDay = null
    }

    val parsedMonthYear = remember(selectedMonth) {
        val date = monthFormat.parse(selectedMonth) ?: java.util.Date()
        val cal = java.util.Calendar.getInstance().apply { time = date }
        cal.get(java.util.Calendar.MONTH) to cal.get(java.util.Calendar.YEAR)
    }

    val availableMonths by remember(uiState.transactions) {
        derivedStateOf {
            val months = uiState.transactions
                .map { monthFormat.format(java.util.Date(it.timestamp)) }
                .distinct()
                .sortedByDescending { monthFormat.parse(it)?.time ?: 0L }
            if (months.contains(currentMonth)) months else (listOf(currentMonth) + months).distinct().sortedByDescending { monthFormat.parse(it)?.time ?: 0L }
        }
    }

    val monthStartTimestamp = remember(parsedMonthYear) {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.YEAR, parsedMonthYear.second)
            set(java.util.Calendar.MONTH, parsedMonthYear.first)
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        cal.timeInMillis
    }

    val (dayStartTimestamp, dayEndTimestamp) = remember(monthStartTimestamp, selectedDay) {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = monthStartTimestamp }
        if (selectedDay != null) {
            cal.set(java.util.Calendar.DAY_OF_MONTH, selectedDay!!)
            val start = cal.timeInMillis
            cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
            start to cal.timeInMillis
        } else {
            val start = cal.timeInMillis
            cal.add(java.util.Calendar.MONTH, 1)
            start to cal.timeInMillis
        }
    }

    val filterCounts by remember(uiState.transactions, selectedCategory, monthStartTimestamp, selectedAccountScope) {
        derivedStateOf {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = monthStartTimestamp }
            cal.add(java.util.Calendar.MONTH, 1)
            val monthEndTimestamp = cal.timeInMillis
            
            val incomeTypes = setOf(
                com.pesalytics.model.TransactionType.RECEIVE_MONEY,
                com.pesalytics.model.TransactionType.MANUAL_INCOME,
                com.pesalytics.model.TransactionType.POCHI_RECEIVE
            )
            val transferTypes = setOf(
                com.pesalytics.model.TransactionType.POCHI_TRANSFER,
                com.pesalytics.model.TransactionType.MSHWARI_TRANSFER,
                com.pesalytics.model.TransactionType.MANUAL_TRANSFER,
                com.pesalytics.model.TransactionType.FULIZA
            )
            
            val transactionsInMonth = uiState.transactions.filter { t ->
                !t.isFeeTransaction &&
                t.timestamp in monthStartTimestamp until monthEndTimestamp &&
                when (selectedAccountScope) {
                    com.pesalytics.model.AccountScope.POCHI -> t.isPochiTransaction()
                    com.pesalytics.model.AccountScope.PERSONAL -> t.isPersonalTransaction()
                    else -> true
                } &&
                when (selectedCategory) {
                    "Income" -> t.type in incomeTypes
                    "Expenses" -> t.type !in incomeTypes && t.type !in transferTypes
                    else -> true
                }
            }
            expenseFilterOptions.associateWith { filter ->
                if (filter == "Yesterday" || filter == "Today") {
                    val cal = java.util.Calendar.getInstance()
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                    cal.set(java.util.Calendar.MINUTE, 0)
                    cal.set(java.util.Calendar.SECOND, 0)
                    cal.set(java.util.Calendar.MILLISECOND, 0)
                    val todayStart = cal.timeInMillis
                    val yesterdayStart = todayStart - 24L * 3600 * 1000L
                    
                    uiState.transactions.count { transaction ->
                        !transaction.isFeeTransaction && when (filter) {
                            "Yesterday" -> transaction.timestamp in yesterdayStart until todayStart
                            "Today" -> transaction.timestamp >= todayStart
                            else -> false
                        }
                    }
                } else {
                    transactionsInMonth.count { transaction ->
                        when (filter) {
                            "All" -> true
                            "Send Money" -> transaction.type == com.pesalytics.model.TransactionType.SEND_MONEY
                            "Paybill" -> transaction.type == com.pesalytics.model.TransactionType.PAYBILL
                            "Buy Goods" -> transaction.type == com.pesalytics.model.TransactionType.BUY_GOODS
                            "Withdraw" -> transaction.type == com.pesalytics.model.TransactionType.WITHDRAW
                            "Airtime" -> transaction.type == com.pesalytics.model.TransactionType.AIRTIME
                            "Fuliza" -> transaction.type == com.pesalytics.model.TransactionType.FULIZA || transaction.usedFulizaAmount > 0 || transaction.fulizaOutstandingBalance > 0
                            "uncategorized" -> transaction.isUncategorized()
                            else -> transaction.category.equals(filter, ignoreCase = true)
                        }
                    }
                }
            }
        }
    }

    val filteredTransactions by remember(uiState.transactions, selectedCategory, selectedFilter, dayStartTimestamp, dayEndTimestamp, searchQuery, selectedAccountScope) {
        derivedStateOf {
            val incomeTypes = setOf(
                com.pesalytics.model.TransactionType.RECEIVE_MONEY,
                com.pesalytics.model.TransactionType.MANUAL_INCOME,
                com.pesalytics.model.TransactionType.POCHI_RECEIVE
            )
            val transferTypes = setOf(
                com.pesalytics.model.TransactionType.POCHI_TRANSFER,
                com.pesalytics.model.TransactionType.MSHWARI_TRANSFER,
                com.pesalytics.model.TransactionType.MANUAL_TRANSFER,
                com.pesalytics.model.TransactionType.FULIZA
            )

            uiState.transactions.filter { transaction ->
                if (transaction.isFeeTransaction) return@filter false
                if (selectedAccountScope == com.pesalytics.model.AccountScope.POCHI && !transaction.isPochiTransaction()) return@filter false
                if (selectedAccountScope == com.pesalytics.model.AccountScope.PERSONAL && !transaction.isPersonalTransaction()) return@filter false

                val isDateFilter = selectedFilter == "Yesterday" || selectedFilter == "Today"
                if (!isDateFilter && transaction.timestamp !in dayStartTimestamp until dayEndTimestamp) return@filter false

                val matchesCategory = when (selectedCategory) {
                    "Income" -> transaction.type in incomeTypes
                    "Expenses" -> transaction.type !in incomeTypes && transaction.type !in transferTypes
                    else -> true
                }
                if (!isDateFilter && !matchesCategory) return@filter false

                val matchesFilter = if (!isDateFilter && selectedCategory != "Expenses") true else when (selectedFilter) {
                    "All" -> true
                    "Yesterday" -> {
                        val cal = java.util.Calendar.getInstance()
                        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                        cal.set(java.util.Calendar.MINUTE, 0)
                        cal.set(java.util.Calendar.SECOND, 0)
                        cal.set(java.util.Calendar.MILLISECOND, 0)
                        val todayStart = cal.timeInMillis
                        val yesterdayStart = todayStart - 24L * 3600 * 1000L
                        transaction.timestamp in yesterdayStart until todayStart
                    }
                    "Today" -> {
                        val cal = java.util.Calendar.getInstance()
                        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                        cal.set(java.util.Calendar.MINUTE, 0)
                        cal.set(java.util.Calendar.SECOND, 0)
                        cal.set(java.util.Calendar.MILLISECOND, 0)
                        val todayStart = cal.timeInMillis
                        transaction.timestamp >= todayStart
                    }
                    "Send Money" -> transaction.type == com.pesalytics.model.TransactionType.SEND_MONEY
                    "Paybill" -> transaction.type == com.pesalytics.model.TransactionType.PAYBILL
                    "Buy Goods" -> transaction.type == com.pesalytics.model.TransactionType.BUY_GOODS
                    "Withdraw" -> transaction.type == com.pesalytics.model.TransactionType.WITHDRAW
                    "Airtime" -> transaction.type == com.pesalytics.model.TransactionType.AIRTIME
                    "Fuliza" -> transaction.type == com.pesalytics.model.TransactionType.FULIZA ||
                                transaction.usedFulizaAmount > 0 ||
                                transaction.fulizaOutstandingBalance > 0
                    "uncategorized" -> transaction.isUncategorized()
                    else -> transaction.category.equals(selectedFilter, ignoreCase = true)
                }

                val matchesSearch = searchQuery.isEmpty() ||
                    transaction.payee.contains(searchQuery, ignoreCase = true) ||
                    transaction.remoteRef.contains(searchQuery, ignoreCase = true) ||
                    (transaction.accountRef?.contains(searchQuery, ignoreCase = true) == true)

                matchesFilter && matchesSearch
            }
        }
    }

    if (showCategoryEdit && selectedTransaction != null) {
        val txn = selectedTransaction!!
        var newCategoryName by remember { mutableStateOf(txn.category) }
        val predefinedCategories = listOf("Groceries", "Utilities", "Food & Dining", "Transport", "Shopping", "Entertainment", "Health", "Airtime", "Other")
        AlertDialog(
            onDismissRequest = { showCategoryEdit = false },
            title = { Text("Edit Category") },
            text = {
                Column {
                    Text("Change category for all past and future transactions from:", style = MaterialTheme.typography.bodySmall)
                    Text(txn.payee, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        predefinedCategories.forEach { category ->
                            FilterChip(
                                selected = newCategoryName.equals(category, ignoreCase = true),
                                onClick = { newCategoryName = category },
                                label = { Text(category) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("Custom Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCategoryName.isNotBlank()) {
                        viewModel.updateTransactionCategoryAndRetrain(txn.id, txn.payee, newCategoryName.trim())
                        selectedTransaction = txn.copy(category = newCategoryName.trim())
                    }
                    showCategoryEdit = false
                }) { Text("Save", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showCategoryEdit = false }) { Text("Cancel") }
            }
        )
    }

    if (showTransactionDetails && selectedTransaction != null) {
        val txn = selectedTransaction!!
        TransactionDetailsSheet(
            transaction = txn,
            onDismiss = { showTransactionDetails = false },
            onDelete = { viewModel.deleteTransaction(txn.id); showTransactionDetails = false },
            onEditCategory = { showCategoryEdit = true },
            onViewPayeeHistory = if (navController != null) {
                {
                    showTransactionDetails = false
                    navController.navigate(PayeeHistory(payee = txn.payee))
                }
            } else null,
            onShare = {
                val sendIntent: android.content.Intent = android.content.Intent().apply {
                    action = android.content.Intent.ACTION_SEND
                    putExtra(android.content.Intent.EXTRA_TEXT, "Pesalytics Transaction Receipt:\nRef: ${txn.remoteRef}\nPayee: ${txn.payee}\nAmount: KES ${formatCurrency(txn.amount)}")
                    type = "text/plain"
                }
                val shareIntent = android.content.Intent.createChooser(sendIntent, null)
                context.startActivity(shareIntent)
            }
        )
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                CenterAlignedTopAppBar(
                    title = { 
                        Image(
                            painter = androidx.compose.ui.res.painterResource(id = R.drawable.header_logo),
                            contentDescription = "Pesalytics",
                            modifier = Modifier.height(32.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        Box(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(48.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { /* Handle Notifications */ },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = MaterialTheme.colorScheme.onSurface)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .size(10.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(com.pesalytics.ui.theme.ExpenseRed)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
                )
                Text("ALL TRANSACTIONS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp, modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp))
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val incomeTypes = setOf(
                com.pesalytics.model.TransactionType.RECEIVE_MONEY,
                com.pesalytics.model.TransactionType.MANUAL_INCOME,
                com.pesalytics.model.TransactionType.POCHI_RECEIVE
            )
            val transferTypes = setOf(
                com.pesalytics.model.TransactionType.POCHI_TRANSFER,
                com.pesalytics.model.TransactionType.MSHWARI_TRANSFER,
                com.pesalytics.model.TransactionType.MANUAL_TRANSFER,
                com.pesalytics.model.TransactionType.FULIZA
            )
            val filteredAmount = filteredTransactions.sumOf { 
                when {
                    it.type in incomeTypes -> it.amount
                    it.type in transferTypes -> 0.0
                    else -> -it.amount
                }
            }
            val amtColor = if (filteredAmount >= 0) com.pesalytics.ui.theme.AccentGreenLight else com.pesalytics.ui.theme.ExpenseRed
            val amtPrefix = if (filteredAmount >= 0) "+KES " else "-KES "
            
            val listState = rememberLazyListState()

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    text = "$amtPrefix${formatCurrency(kotlin.math.abs(filteredAmount))}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = amtColor
                )
                Text(
                    text = "${filteredTransactions.size} transactions in ${if (selectedMonth == currentMonth) "This Month" else selectedMonth}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Pochi Account Scope Selector (only when Pochi data exists)
            if (uiState.hasPochi) {
                androidx.compose.foundation.layout.Row(
                    modifier = androidx.compose.ui.Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    horizontalArrangement = Arrangement.Center
                ) {
                    com.pesalytics.model.AccountScope.values().forEach { scope ->
                        FilterChip(
                            selected = selectedAccountScope == scope,
                            onClick = { selectedAccountScope = scope },
                            label = { Text(scope.displayName, style = MaterialTheme.typography.labelSmall) },
                            modifier = androidx.compose.ui.Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (scope == com.pesalytics.model.AccountScope.POCHI)
                                    androidx.compose.ui.graphics.Color(0xFF1565C0)
                                else
                                    com.pesalytics.ui.theme.AccentGreenDark,
                                selectedLabelColor = androidx.compose.ui.graphics.Color.White
                            )
                        )
                    }
                }
            }
            // Month Tabs
            val tabAccent = interactiveGreen
            ScrollableTabRow(
                selectedTabIndex = availableMonths.indexOf(selectedMonth).coerceAtLeast(0),
                modifier = Modifier.fillMaxWidth(),
                edgePadding = 16.dp,
                containerColor = Color.Transparent,
                contentColor = tabAccent,
                divider = {}
            ) {
                availableMonths.forEachIndexed { index, month ->
                    Tab(
                        selected = selectedMonth == month,
                        onClick = { selectedMonth = month },
                        selectedContentColor = tabAccent,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = {
                            Text(
                                text = if (month == currentMonth) "This Month" else month,
                                fontWeight = if (selectedMonth == month) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search payee, ref, account…", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
            )

            // Category filter row — All / Income / Expenses
            val chipAccent = interactiveGreen
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All", "Income", "Expenses")) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = category
                            selectedFilter = "All"
                        },
                        label = { Text(category, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipAccent,
                            selectedLabelColor = Color.White
                        ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                    )
                }
            }

            // Expense type sub-filter chips — only shown when Expenses is selected
            if (selectedCategory == "Expenses") {
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(expenseFilterOptions) { filter ->
                        val isSelected = filter == selectedFilter
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = filter },
                            label = { Text("$filter ${filterCounts[filter] ?: 0}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipAccent,
                                selectedLabelColor = Color.White
                            ),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                        )
                    }
                }
            }

            // Group by date string
            val today = java.util.Calendar.getInstance()
            val dayFormat = java.text.SimpleDateFormat("EEEE", java.util.Locale.getDefault())
            val dateFormat = java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault())

            val groupedTransactions = filteredTransactions.groupBy { transaction ->
                val cal = java.util.Calendar.getInstance().apply { timeInMillis = transaction.timestamp }
                when {
                    cal.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) && cal.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR) -> "TODAY"
                    cal.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) && cal.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR) - 1 -> "YESTERDAY"
                    today.get(java.util.Calendar.DAY_OF_YEAR) - cal.get(java.util.Calendar.DAY_OF_YEAR) < 7 && cal.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) -> dayFormat.format(cal.time).uppercase(java.util.Locale.getDefault())
                    else -> dateFormat.format(java.util.Date(transaction.timestamp)).uppercase(java.util.Locale.getDefault())
                }
            }

            // Day Carousel for day-level filtering
            com.pesalytics.ui.components.DayCarousel(
                selectedMonth = parsedMonthYear.first,
                selectedYear = parsedMonthYear.second,
                selectedDay = selectedDay,
                onDaySelected = { selectedDay = it },
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // AnimatedContent keyed on category + filter — crossfades when user taps a chip
            AnimatedContent(
                targetState = Triple(selectedCategory, selectedFilter, groupedTransactions),
                transitionSpec = {
                    fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
                },
                label = "FilteredTransactions",
                modifier = Modifier.weight(1f)
            ) { (_, _, grouped) ->
                if (grouped.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = when {
                                    selectedCategory == "Income" -> "No income transactions"
                                    selectedCategory == "Expenses" && selectedFilter != "All" -> "No $selectedFilter expenses"
                                    selectedCategory == "Expenses" -> "No expense transactions"
                                    else -> "No transactions"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Try a different filter",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        grouped.forEach { (dateString, transactionsForDate) ->
                            @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                            stickyHeader(key = "header_$dateString") {
                                Text(
                                    text = dateString.uppercase(java.util.Locale.getDefault()),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.95f))
                                        .padding(top = 16.dp, bottom = 8.dp)
                                        .animateItem()
                                )
                            }
                            
                            item(key = "card_$dateString") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(2.dp, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                                        .animateItem(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                                ) {
                                    Column {
                                        transactionsForDate.forEachIndexed { index, transaction ->
                                            TransactionItem(
                                                transaction = transaction,
                                                onClick = {
                                                    selectedTransaction = transaction
                                                    showTransactionDetails = true
                                                },
                                                onPayeeTap = if (navController != null) {
                                                    { navController.navigate(PayeeHistory(payee = transaction.payee)) }
                                                } else null
                                            )
                                            if (index < transactionsForDate.size - 1) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                                    modifier = Modifier.padding(horizontal = 16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
