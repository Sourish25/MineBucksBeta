package com.Sourish25.MineBucks.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.filled.Warning // Added import
import androidx.compose.material.icons.automirrored.filled.ArrowForward // Added import
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff // Added import
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import com.Sourish25.MineBucks.ui.theme.ExpressiveMotion
import com.Sourish25.MineBucks.ui.theme.GoldOre
import com.Sourish25.MineBucks.ui.theme.ObsidianBlack
import com.Sourish25.MineBucks.ui.theme.ObsidianDark
import com.Sourish25.MineBucks.ui.theme.StoneGrey
import com.Sourish25.MineBucks.ui.theme.RedstoneRed
import com.Sourish25.MineBucks.ui.theme.EmeraldGreen
import java.text.NumberFormat
import java.util.Locale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.viewmodel.compose.viewModel
import com.Sourish25.MineBucks.ui.ExpenseViewModel


// ... (Existing content)

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun DashboardScreen(
    viewModel: RevenueViewModel,
    expenseViewModel: ExpenseViewModel = viewModel(factory = ExpenseViewModel.Factory),
    uiState: RevenueUiState,
    onOpenSettings: () -> Unit,
    onViewExpenses: () -> Unit
) {
    val greeting = viewModel.getGreeting()
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    val expenses by expenseViewModel.expenses.collectAsState(initial = emptyList())
    val totalExpenses by expenseViewModel.totalExpenses.collectAsState(initial = 0.0)
    val currency = uiState.targetCurrency

    // Add Expense Dialog State
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var expenseAmount by remember { mutableStateOf("") }
    var expenseCategory by remember { mutableStateOf("Server") }
    var expenseNote by remember { mutableStateOf("") }
    val expenseCategories = remember { ExpenseCategories.CATEGORIES }

    // Refresh data on entry
    LaunchedEffect(Unit) {
        viewModel.refreshData()
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = uiState.isLoading,
        onRefresh = { viewModel.refreshData() }
    )
    
    // --- BACKGROUND SCRAPER ---
    // Invisible WebView to keep data fresh using saved cookies
    if (uiState.onboarded && !uiState.curseForgeCookies.isNullOrBlank()) {
        var webView by remember { mutableStateOf<android.webkit.WebView?>(null) }

        DisposableEffect(Unit) {
            onDispose {
                webView?.stopLoading()
                webView?.destroy()
                webView = null
            }
        }

        androidx.compose.ui.viewinterop.AndroidView(
            modifier = Modifier.size(0.dp), // Invisible
            factory = { ctx ->
                android.webkit.WebView(ctx).also { wv ->
                    webView = wv
                    wv.settings.javaScriptEnabled = true
                    wv.settings.domStorageEnabled = true
                    wv.settings.userAgentString = com.Sourish25.MineBucks.util.Constants.UA_MOBILE

                    val cookieManager = android.webkit.CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    val url = "https://authors.curseforge.com/#/transactions"
                    val cookies = uiState.curseForgeCookies
                    cookieManager.setCookie("https://authors.curseforge.com", cookies)
                    cookieManager.setCookie("https://curseforge.com", cookies)

                    wv.webViewClient = object : android.webkit.WebViewClient() {
                        override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                            if (url?.contains("login") == true || url?.contains("signin") == true) {
                                viewModel.resetCurseForgeSession()
                            } else if (url?.contains("authors.curseforge.com") == true) {
                                val js = """
                                    (function() {
                                        var body = document.body.innerText;
                                        var match = body.match(/(?:^|[\(\s>])([\d,.]+)\s*points/i);
                                        if (match) { return match[1].replace(/,/g, ''); }
                                        return null;
                                    })();
                                """.trimIndent()
                                view?.postDelayed({
                                    view.evaluateJavascript(js) { result ->
                                        if (result != null && result != "null" && result != "\"null\"") {
                                            val points = result.replace("\"", "").toDoubleOrNull()
                                            if (points != null) {
                                                viewModel.saveCurseForgePoints(points)
                                            }
                                        }
                                    }
                                }, 3000)
                            }
                        }
                    }
                    wv.loadUrl(url)
                }
            }
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    
    // Error Handling
    if (uiState.error != null) {
        val errorMessage = uiState.error
        LaunchedEffect(errorMessage) {
            if (errorMessage != null) {
                snackbarHostState.showSnackbar(errorMessage)
                viewModel.clearError()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            ObsidianDark.copy(alpha = 0.2f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .pullRefresh(pullRefreshState)
        ) {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
            
            // 1. Greeting & Settings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                         GreetingSection(greeting, uiState.userName, uiState.userAvatarUrl)
                         // Offline Indicator
                         if (uiState.connectionError) {
                             Spacer(modifier = Modifier.width(8.dp))
                             Icon(
                                 imageVector = Icons.Outlined.CloudOff,
                                 contentDescription = "Offline",
                                 tint = MaterialTheme.colorScheme.error,
                                 modifier = Modifier.size(20.dp)
                             )
                         }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(com.Sourish25.MineBucks.R.string.settings))
                    }
                }
            }
            
            // ... (Permission Rationale Placeholder) ...

            // Session Expired Warning
            if (uiState.onboarded && uiState.curseForgeCookies.isNullOrBlank() && uiState.curseForgePoints > 0.0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(androidx.compose.material.icons.Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(com.Sourish25.MineBucks.R.string.session_expired_title),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
            
            // 2. Total Revenue Card
            item {
                TotalRevenueCard(uiState.totalRevenue, uiState.modrinthRevenueLast24h, uiState.targetCurrency)
            }

            // Net Profit Card - Dramatic Ore & Obsidian style
            item {
                val profit = (uiState.totalRevenue ?: 0.0) - totalExpenses
                val isPositive = profit >= 0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Gradient background
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        colors = if (isPositive)
                                            listOf(GoldOre.copy(alpha = 0.15f), ObsidianDark.copy(alpha = 0.3f))
                                        else
                                            listOf(RedstoneRed.copy(alpha = 0.15f), ObsidianDark.copy(alpha = 0.3f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .padding(20.dp)
                                .align(Alignment.CenterStart),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Net Profit",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isPositive) GoldOre else RedstoneRed
                                )
                                Text(
                                    text = "Revenue − Expenses",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoneGrey
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyUtils.format(profit, currencyCode),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isPositive) GoldOre else RedstoneRed
                                )
                                Text(
                                    text = if (isPositive) "▲ Profit" else "▼ Loss",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPositive) EmeraldGreen else RedstoneRed
                                )
                            }
                        }
                    }
                }
            }

            // Last Updated Text
            if (uiState.lastUpdateText != null) {
                item {
                    Text(
                        text = "Last updated: ${uiState.lastUpdateText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Rate Limit Warning
            if (uiState.rateLimited) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Rate limited. Try again in a few minutes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
            
            item {
                Text(stringResource(com.Sourish25.MineBucks.R.string.breakdown), style = MaterialTheme.typography.titleLarge)
            }
            
            // 3. Platform Breakdown using Expressive shapes
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PlatformCard(
                        title = stringResource(com.Sourish25.MineBucks.R.string.modrinth),
                        amount = uiState.modrinthRevenue,
                        currency = uiState.targetCurrency,
                        color = com.Sourish25.MineBucks.ui.theme.ModrinthGreen,
                        iconRes = com.Sourish25.MineBucks.R.drawable.ic_modrinth,
                        modifier = Modifier.weight(1f),
                        onClick = { uriHandler.openUri("https://modrinth.com/dashboard/revenue") }
                    )
                    PlatformCard(
                        title = stringResource(com.Sourish25.MineBucks.R.string.curseforge),
                        amount = uiState.curseForgeRevenueUSD,
                        currency = uiState.targetCurrency,
                        color = com.Sourish25.MineBucks.ui.theme.CurseForgeOrange,
                        iconRes = com.Sourish25.MineBucks.R.drawable.ic_curseforge,
                        modifier = Modifier.weight(1f),
                        onClick = { uriHandler.openUri("https://authors.curseforge.com/#/transactions") }
                    )
                }
            }
            
            // History Section
            
            // Insights Card
            item {
                InsightsCard(uiState = uiState)
            }
            
            // Goal Card
            item {
                GoalCard(uiState = uiState, viewModel = viewModel)
            }

            // Expenses Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Expenses", style = MaterialTheme.typography.titleLarge)
                    Row {
                        TextButton(onClick = onViewExpenses) {
                            Text("View All")
                        }
                        Button(onClick = { showAddExpenseDialog = true }) {
                            Text("Add")
                        }
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Total Expenses: ${CurrencyUtils.format(totalExpenses, currency)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpenseList(
                            expenses = expenses.take(5), // Show last 5 expenses
                            currency = currency,
                            onDeleteExpense = { expenseViewModel.deleteExpense(it) }
                        )
                        // Expense Breakdown by Category
                        if (expenses.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("By Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val breakdown = expenses.groupBy({ it.category }, { it.amount }).mapValues { it.value.sum() }
                            breakdown.forEach { (cat, amt) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat, style = MaterialTheme.typography.bodySmall)
                                    Text("${CurrencyUtils.format(amt, currency)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
            
            item {
                    // Time Range Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(7 to "7D", 30 to "30D", 90 to "90D", 180 to "6M", 365 to "1Y", -1 to "All").forEach { (days, label) ->
                            FilterChip(
                                selected = uiState.graphTimeRange == days,
                                onClick = { viewModel.setGraphTimeRange(days) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(com.Sourish25.MineBucks.R.string.revenue_history),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                val result = viewModel.exportGraphAsCsv(context, uiState.dailyHistory, uiState.targetCurrency)
                                android.widget.Toast.makeText(context, result, android.widget.Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painterResource(id = com.Sourish25.MineBucks.R.drawable.ic_export),
                                contentDescription = "Export Graph",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    RevenueHistoryGraph(
                        dailyHistory = uiState.dailyHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .graphicsLayer()
                    )
                    
                    // Navigation Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.previousWeek() }) {
                            Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Week")
                        }
                        
                        val weeksText = if (uiState.currentWeekOffset == 0) 
                             stringResource(com.Sourish25.MineBucks.R.string.current_week) 
                        else 
                             stringResource(com.Sourish25.MineBucks.R.string.weeks_ago, kotlin.math.abs(uiState.currentWeekOffset))
                             
                        Text(
                            text = weeksText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        IconButton(
                            onClick = { viewModel.nextWeek() },
                            enabled = uiState.currentWeekOffset < 0
                        ) {
                            Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Week")
                        }
                    }
                }
            }
            
            item {
                Text(
                    text = stringResource(com.Sourish25.MineBucks.R.string.recent_activity),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            
            // REPLACED RevenueHistoryList with direct Items for Lazy performance
            if (uiState.dailyRecents.isEmpty()) {
                item {
                    Text(stringResource(com.Sourish25.MineBucks.R.string.no_recent_activity), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(uiState.dailyRecents.size) { index ->
                    val daily = uiState.dailyRecents[index]
                    HistoryItem(daily, uiState.targetCurrency)
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                }
            }
            
            // Support Us Pill Button
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SupportUsButton(onClick = { uriHandler.openUri("https://ko-fi.com/sourish25") })
            }

            // Developer Links
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = { uriHandler.openUri("https://github.com/Sourish25") }) {
                        Text(stringResource(com.Sourish25.MineBucks.R.string.github), color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    TextButton(onClick = { uriHandler.openUri("https://ko-fi.com/sourish25") }) {
                        Text(stringResource(com.Sourish25.MineBucks.R.string.kofi), color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Spacer(modifier = Modifier.height(48.dp)) // Final padding
            }
        }

        PullRefreshIndicator(
            refreshing = uiState.isLoading,
            state = pullRefreshState,
            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
        )

        // Add Expense Dialog
        if (showAddExpenseDialog) {
            AlertDialog(
                onDismissRequest = { showAddExpenseDialog = false },
                title = { Text("Add Expense") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = expenseAmount,
                            onValueChange = { expenseAmount = it },
                            label = { Text("Amount") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        )
                        // Category Dropdown
                        var categoryExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = categoryExpanded,
                            onExpandedChange = { categoryExpanded = !categoryExpanded }
                        ) {
                            OutlinedTextField(
                                value = expenseCategory,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Category") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false }
                            ) {
                                expenseCategories.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category) },
                                        onClick = {
                                            expenseCategory = category
                                            categoryExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = expenseNote,
                            onValueChange = { expenseNote = it },
                            label = { Text("Note (Optional)") }
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val amount = expenseAmount.toDoubleOrNull()
                        if (amount != null && amount > 0) {
                            expenseViewModel.addExpense(amount, expenseCategory, expenseNote)
                            expenseAmount = ""
                            expenseNote = ""
                            showAddExpenseDialog = false
                        }
                    }) {
                        Text("Add")
                    }
                },
                dismissButton = {
                    Button(onClick = { showAddExpenseDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
}

// ... (GreetingSection adapted below) ...

@Composable
fun GreetingSection(greeting: String, name: String, avatarUrl: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (avatarUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "Profile",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Spacer(modifier = Modifier.width(16.dp))
        }

        Column {
            Text(
                text = "$greeting,",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = name,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun TotalRevenueCard(amount: Double?, last24h: Double?, currencyCode: String) {
    // PERFORMANCE FIX: Only animate when Resumed
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(false) }
    
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            isResumed = (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Only run infinite transition if resumed
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    
    val phase by if (isResumed) {
         infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp), // Taller for boldness
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer // Bolder container
        ),
        shape = RoundedCornerShape(32.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Background Wavy Graph
                WavyGraphCanvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 80.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f), // Subtle wave on bold bg
                    phase = phase
                )
            
            // Content
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .align(Alignment.TopStart)
            ) {
                Text(
                    text = if (amount != null) CurrencyUtils.format(amount, currencyCode) else "N/A",
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Black), // HUGE text
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(com.Sourish25.MineBucks.R.string.total_revenue),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            
            // Bottom Right Stats (Last 24h)
            if (last24h != null && last24h > 0) {
                 Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 16.dp, end = 24.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "+${CurrencyUtils.format(last24h, currencyCode)}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                     Text(
                        text = stringResource(com.Sourish25.MineBucks.R.string.last_24h),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformCard(
    title: String,
    amount: Double?,
    currency: String,
    color: Color,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(160.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
        shape = RoundedCornerShape(8.dp), // Blocky Minecraft corners
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Blocky border effect
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(2.dp, color.copy(alpha = 0.3f), shape = RoundedCornerShape(8.dp))
            )
            // Watermark Icon (Bottom Right, Faded)
            Icon(
                painter = androidx.compose.ui.res.painterResource(id = iconRes),
                contentDescription = null,
                tint = color.copy(alpha = 0.08f),
                modifier = Modifier
                    .size(100.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 20.dp, y = 20.dp)
            )

            // Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(id = iconRes),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(24.dp) // Small Header Icon
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                Text(
                    text = if (amount != null) CurrencyUtils.format(amount, currency) else "N/A",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black), // Bolder
                    color = color
                )
            }
        }
    }
}

@Composable
fun WavyGraphCanvas(modifier: Modifier, color: Color, phase: Float) {
    // Optimization: Reuse Path objects to avoid allocation on every frame
    val wavePath = remember { Path() }
    val fillPath = remember { Path() }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        
        // Reset before drawing
        wavePath.reset()
        fillPath.reset()
        
        // 1. Calculate the Wave Path (Open)
        
        // Points for the wave
        val points = listOf(0.2f, 0.45f, 0.15f, 0.6f, 0.3f, 0.8f, 0.4f)
        val stepX = width / (points.size - 1)
        
        var previousX = 0f
        var previousY = height // Start low
        
        points.forEachIndexed { index, point ->
            // Animate height slightly based on phase
            val animatedPoint = point + (kotlin.math.sin(phase * 2 * Math.PI + index).toFloat() * 0.08f)
            
            val x = index * stepX
            // Invert Y: 0 is top, height is bottom.
            val y = height - (animatedPoint * height * 0.7f) // Scale height so it doesn't hit top
            
            if (index == 0) {
                wavePath.moveTo(x, y)
                previousX = x
                previousY = y
            } else {
                val controlX1 = previousX + (x - previousX) / 2
                val controlY1 = previousY
                val controlX2 = previousX + (x - previousX) / 2
                val controlY2 = y
                wavePath.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
                previousX = x
                previousY = y
            }
        }
        
        // 2. Draw Fill (Closed Path)
        fillPath.addPath(wavePath)
        fillPath.lineTo(width, height)
        fillPath.lineTo(0f, height)
        fillPath.close()
        
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color, color.copy(alpha = 0.05f)), // Fade to near transparent
                startY = 0f,
                endY = height
            )
        )
        
        // 3. Draw Stroke (Open Path ONLY)
        // This avoids drawing the bottom line!
        drawPath(
            path = wavePath,
            color = color.copy(alpha = 1f),
            style = Stroke(
                width = 5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun InsightsCard(uiState: RevenueUiState) {
    val best = uiState.bestEarningDay
    val worst = uiState.worstEarningDay
    val total = uiState.totalEarningsAllTime
    if (best == null && worst == null && total == null) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Insights",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (best != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📈 Best: ", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${CurrencyUtils.format(best.amount, currency)} on ${java.text.SimpleDateFormat("MMM dd").format(java.util.Date(best.dateMillis))",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (worst != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📉 Worst: ", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${CurrencyUtils.format(worst.amount, currency)} on ${java.text.SimpleDateFormat("MMM dd").format(java.util.Date(worst.dateMillis))",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (total != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("💰 Total earned: ", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = CurrencyUtils.format(total, currency),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun GoalCard(uiState: RevenueUiState, viewModel: RevenueViewModel) {
    val dailyGoal = uiState.dailyGoal
    val monthlyGoal = uiState.monthlyGoal
    val dailyProgress = uiState.dailyGoalProgress
    val monthlyProgress = uiState.monthlyGoalProgress
    
    if (dailyGoal == 0.0 && monthlyGoal == 0.0) return
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Revenue Goals",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            if (dailyGoal > 0) {
                Text(
                    text = "Daily Goal: $$${CurrencyUtils.format(dailyGoal, currency)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = dailyProgress ?: 0f,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                val dailyAmount = (dailyProgress ?: 0f) * dailyGoal
                Text(
                    text = "$${CurrencyUtils.format(dailyAmount, currency)} / $$${CurrencyUtils.format(dailyGoal, currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            if (monthlyGoal > 0) {
                Text(
                    text = "Monthly Goal: $$${CurrencyUtils.format(monthlyGoal, currency)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = monthlyProgress ?: 0f,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                val monthlyAmount = (monthlyProgress ?: 0f) * monthlyGoal
                Text(
                    text = "$${CurrencyUtils.format(monthlyAmount, currency)} / $$${CurrencyUtils.format(monthlyGoal, currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


