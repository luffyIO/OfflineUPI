package com.v.monee.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.v.monee.ui.theme.MoneeTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.v.monee.data.AppRepository
import com.v.monee.data.PaymentMode
import com.v.monee.data.Transaction
import com.v.monee.data.TransactionStatus
import com.v.monee.data.TransactionType
import com.v.monee.receipt.ReceiptManager
import com.v.monee.security.SecurityManager as MoneeSecurityManager
import com.v.monee.ui.theme.ThemeMode
import com.v.monee.ui.theme.UberColors
import com.v.monee.ui.theme.GenZColors
import com.v.monee.utils.formatCompact
import com.v.monee.utils.formatCurrency
import com.v.monee.utils.formatRelativeTime
import java.util.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import com.v.monee.ui.screens.CryptoWalletViewModel
import com.v.monee.ui.screens.CryptoWalletScreen
import com.v.monee.ui.screens.ContactsScreen
import com.v.monee.ui.screens.ScheduledPaymentsScreen
import com.v.monee.ui.screens.VoiceCommandsScreen
import com.v.monee.ui.screens.BillPaymentScreen
import com.v.monee.ui.screens.CreditCardScreen
import com.v.monee.ui.screens.CreditScoreScreen
import com.v.monee.ui.screens.RewardsScreen
import com.v.monee.ui.screens.UssdResponseScreen

// Navigation Items
sealed class Screen(
    val route: String,
    val title: String,
    val iconFilled: ImageVector,
    val iconOutlined: ImageVector
) {
    object Home : Screen("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    object Pay : Screen("pay", "Pay", Icons.Filled.Payment, Icons.Outlined.Payment)
    object Wallet : Screen("wallet", "Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
    object Currency : Screen("currency", "Currency", Icons.Filled.AttachMoney, Icons.Outlined.AttachMoney)
    object Settings : Screen("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
    object Scan : Screen("scan", "Scan", Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner)
    object History : Screen("history", "History", Icons.Filled.History, Icons.Outlined.History)
    object Expenses : Screen("expenses", "Bills", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance)
    object Banks : Screen("banks", "Banks", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance)
    object Online : Screen("online", "Online", Icons.Filled.AttachMoney, Icons.Outlined.AttachMoney)
    object Contacts : Screen("contacts", "Contacts", Icons.Filled.People, Icons.Outlined.People)
    object Scheduled : Screen("scheduled", "Scheduled", Icons.Filled.Schedule, Icons.Outlined.Schedule)
    object Voice : Screen("voice", "Voice", Icons.Filled.Mic, Icons.Outlined.Mic)
    object UssdResponse : Screen("ussd_response", "USSD", Icons.Filled.ContentCopy, Icons.Outlined.ContentCopy)
    object Bills : Screen("bills", "Bills", Icons.Filled.Receipt, Icons.Outlined.Receipt)
    object CreditCards : Screen("credit_cards", "Cards", Icons.Filled.CreditCard, Icons.Outlined.CreditCard)
    object CreditScore : Screen("credit_score", "Score", Icons.Filled.TrendingUp, Icons.Outlined.TrendingUp)
    object Rewards : Screen("rewards", "Rewards", Icons.Default.MonetizationOn, Icons.Default.MonetizationOn)
}

/** Shared app-level UI state passed to all screens. */
class AppState(
    val themeMode: ThemeMode,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val hideBalances: Boolean,
    val onHideBalancesChange: (Boolean) -> Unit,
    val isOfflineMode: Boolean = false,
    val onOfflineModeChange: (Boolean) -> Unit = {},
    val language: String = "en",
    val onLanguageChange: (String) -> Unit = {},
    val appLockEnabled: Boolean = false,
    val onAppLockChange: (Boolean) -> Unit = {}
)

@Composable
fun AppNavigation(
    onScanQR: () -> Unit,
    onCheckBalance: () -> Unit,
    repository: AppRepository,
    receiptManager: ReceiptManager,
    securityManager: MoneeSecurityManager
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    // App-level preferences, persisted in SharedPreferences
    var themeMode by rememberSaveable {
        mutableStateOf(
            runCatching { ThemeMode.valueOf(prefs.getString("theme_mode", null) ?: "") }
                .getOrDefault(ThemeMode.SYSTEM)
        )
    }
    var hideBalances by rememberSaveable { mutableStateOf(prefs.getBoolean("hide_balances", false)) }
    var isOfflineMode by rememberSaveable { mutableStateOf(prefs.getBoolean("offline_mode", false)) }
    var language by rememberSaveable { mutableStateOf(prefs.getString("language", "en") ?: "en") }
    var appLockEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("app_lock_enabled", false)) }

    val appState = AppState(
        themeMode = themeMode,
        onThemeModeChange = {
            themeMode = it
            prefs.edit().putString("theme_mode", it.name).apply()
        },
        hideBalances = hideBalances,
        onHideBalancesChange = {
            hideBalances = it
            prefs.edit().putBoolean("hide_balances", it).apply()
        },
        isOfflineMode = isOfflineMode,
        onOfflineModeChange = {
            isOfflineMode = it
            prefs.edit().putBoolean("offline_mode", it).apply()
        },
        language = language,
        onLanguageChange = {
            language = it
            prefs.edit().putString("language", it).apply()
        },
        appLockEnabled = appLockEnabled,
        onAppLockChange = {
            appLockEnabled = it
            prefs.edit().putBoolean("app_lock_enabled", it).apply()
        }
    )

    // Optional prefill handed to PayScreen via "Pay again"
    var payPrefill by remember { mutableStateOf<Transaction?>(null) }

    MoneeTheme(themeMode = themeMode) {
        Scaffold(
            floatingActionButton = {
                FloatingOfflineShield(
                    modifier = Modifier.padding(16.dp),
                    isOfflineMode = appState.isOfflineMode,
                    onOfflineModeChange = appState.onOfflineModeChange
                )
            },
            bottomBar = {
                BottomNavigationBar(navController = navController)
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.padding(paddingValues)
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        repository = repository,
                        appState = appState,
                        onScanClick = { navController.navigate(Screen.Scan.route) },
                        onPayClick = { navController.navigate(Screen.Pay.route) },
                        onHistoryClick = { navController.navigate(Screen.History.route) },
                        onSplitClick = { navController.navigate(Screen.Expenses.route) },
                        onPayAgain = { transaction ->
                            payPrefill = transaction
                            navController.navigate(Screen.Pay.route) {
                                launchSingleTop = true
                            }
                        },
                        onCheckBalance = onCheckBalance,
                        onBanksClick = { navController.navigate(Screen.Banks.route) }
                    )
                }
                composable(Screen.Banks.route) {
                    BanksScreen(repository = repository, onBackClick = { navController.navigateUp() })
                }
                composable(Screen.Pay.route) {
                    PayScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() },
                        prefill = payPrefill,
                        onPrefillConsumed = { payPrefill = null }
                    )
                }
                composable(Screen.Scan.route) {
                    ScanScreen(
                        onScanQR = onScanQR,
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.History.route) {
                    HistoryScreen(repository = repository, appState = appState)
                }
                composable(Screen.Expenses.route) {
                    ExpensesScreen(repository = repository)
                }
                composable(Screen.Wallet.route) {
                    // viewModel() scopes to the nav back-stack entry: state survives tab switches/rotation
                    CryptoWalletScreen()
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        repository = repository,
                        receiptManager = receiptManager,
                        securityManager = securityManager,
                        appState = appState,
                        onCheckBalance = onCheckBalance
                    )
                }
                composable(Screen.Online.route) {
                    OnlineFeaturesScreen(
                        repository = repository
                    )
                }
                composable(Screen.Currency.route) {
                    CurrencyConverterScreen(
                        repository = repository
                    )
                }
                composable(Screen.Contacts.route) {
                    ContactsScreen(
                        onContactSelected = { name, mobile, upiId ->
                            navController.navigate(Screen.Pay.route) {
                                launchSingleTop = true
                            }
                        },
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.Scheduled.route) {
                    ScheduledPaymentsScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.Voice.route) {
                    val scope = rememberCoroutineScope()
                    VoiceCommandsScreen(
                        onBackClick = { navController.navigateUp() },
                        onCheckBalance = onCheckBalance,
                        onSendMoney = { upiId, amount, remarks ->
                            scope.launch {
                                val txn = Transaction(
                                    userId = "local_user",
                                    recipientName = upiId.substringBefore("@"),
                                    recipientUpiId = upiId.trim(),
                                    amount = amount,
                                    type = TransactionType.PAYMENT,
                                    status = TransactionStatus.PENDING,
                                    paymentMode = PaymentMode.VOICE_COMMAND,
                                    remarks = remarks
                                )
                                repository.addTransaction(txn)
                            }
                            navController.navigate(Screen.Pay.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(Screen.UssdResponse.route) {
                    UssdResponseScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.Bills.route) {
                    BillPaymentScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.CreditCards.route) {
                    CreditCardScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.CreditScore.route) {
                    CreditScoreScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.Rewards.route) {
                    RewardsScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(
        Screen.Home,
        Screen.Pay,
        Screen.Contacts,
        Screen.CreditScore,
        Screen.Rewards,
        Screen.CreditCards,
        Screen.Settings
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val accent = MaterialTheme.colorScheme.primary

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            items.forEach { screen ->
                val selected = currentRoute == screen.route

                NavigationBarItem(
                    icon = {
                        Icon(
                            imageVector = if (selected) screen.iconFilled else screen.iconOutlined,
                            contentDescription = screen.title
                        )
                    },
                    label = {
                        Text(
                            screen.title,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    selected = selected,
                    onClick = {
                        if (currentRoute != screen.route) {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = accent,
                        selectedTextColor = accent,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        indicatorColor = accent.copy(alpha = 0.12f)
                    )
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    repository: AppRepository,
    appState: AppState,
    onScanClick: () -> Unit,
    onPayClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSplitClick: () -> Unit,
    onPayAgain: (Transaction) -> Unit = {},
    onCheckBalance: () -> Unit = {},
    onBanksClick: () -> Unit = {}
) {
    var recentTransactions by remember { mutableStateOf(listOf<Transaction>()) }
    var weekTransactions by remember { mutableStateOf(listOf<Transaction>()) }
    var totalSpent by remember { mutableDoubleStateOf(0.0) }
    var totalReceived by remember { mutableDoubleStateOf(0.0) }

    LaunchedEffect(Unit) {
        repository.allTransactions.collectLatest { list ->
            recentTransactions = list.take(3)
            totalSpent = list.filter { it.type == TransactionType.PAYMENT }.sumOf { it.amount }
            totalReceived = list.filter { it.type == TransactionType.RECEIPT }.sumOf { it.amount }
            weekTransactions = list.filter {
                it.timestamp > System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header row with privacy toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Monee",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Pay anywhere, anytime",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Hide-balance privacy toggle (eye icon)
            IconButton(onClick = { appState.onHideBalancesChange(!appState.hideBalances) }) {
                Icon(
                    imageVector = if (appState.hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (appState.hideBalances) "Show balances" else "Hide balances",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Balance Card
        BalanceCard(
            netBalance = totalReceived - totalSpent,
            totalSpent = totalSpent,
            totalReceived = totalReceived,
            hidden = appState.hideBalances
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Actions
        Text(
            text = "Quick Actions",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ActionButton(
                icon = Icons.Default.QrCodeScanner,
                title = "Scan",
                subtitle = "QR Code",
                color = UberColors.Blue,
                onClick = onScanClick,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            ActionButton(
                icon = Icons.Default.Payment,
                title = "Pay",
                subtitle = "via *99#",
                color = Color(0xFF9333EA),
                onClick = onPayClick,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ActionButton(
                icon = Icons.Default.AccountBalance,
                title = "Balance",
                subtitle = "*99*3# — no PIN in app",
                color = Color(0xFF0D9488),
                onClick = onCheckBalance,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            ActionButton(
                icon = Icons.Default.Group,
                title = "Split",
                subtitle = "Bills",
                color = Color(0xFFD97706),
                onClick = onSplitClick,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ActionButton(
                icon = Icons.Default.History,
                title = "History",
                subtitle = "Transactions",
                color = Color(0xFF0E7490),
                onClick = onHistoryClick,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            ActionButton(
                icon = Icons.Default.AccountBalanceWallet,
                title = "Banks",
                subtitle = "Balances",
                color = Color(0xFF7C3AED),
                onClick = onBanksClick,
                modifier = Modifier.weight(1f)
            )
        }

        // Weekly spending chart
        if (weekTransactions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            WeeklySpendingCard(weekTransactions)
        }

        // "Pay again" — one-tap repeat of recent payees
        if (recentTransactions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Pay again",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                recentTransactions
                    .filter { it.type == TransactionType.PAYMENT }
                    .groupBy { it.recipientUpiId ?: it.recipientName }
                    .values.map { it.first() }
                    .take(5)
                    .forEach { transaction ->
                        PayAgainChip(
                            name = transaction.recipientName,
                            onClick = { onPayAgain(transaction) }
                        )
                    }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Recent Transactions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent Activity",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "View all",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onHistoryClick() }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (recentTransactions.isEmpty()) {
            Text(
                text = "No transactions yet — make your first payment!",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            recentTransactions.forEach { transaction ->
                RecentTransactionItem(
                    title = transaction.recipientName,
                    amount = "${if (transaction.type == TransactionType.PAYMENT) "-" else "+"}${formatCurrency(transaction.amount)}",
                    time = formatRelativeTime(transaction.timestamp),
                    isPositive = transaction.type != TransactionType.PAYMENT,
                    hidden = appState.hideBalances
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

/** Simple 7-bar weekly spending chart (last 7 days, payments only). */
@Composable
private fun WeeklySpendingCard(transactions: List<Transaction>) {
    val accent = MaterialTheme.colorScheme.primary

    // Build daily totals for the last 7 days (oldest first)
    val dailyTotals = remember(transactions) {
        val calendar = Calendar.getInstance()
        (6 downTo 0).map { daysAgo ->
            calendar.timeInMillis = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysAgo.toLong())
            val dayStart = (calendar.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val dayEnd = dayStart + TimeUnit.DAYS.toMillis(1)
            val total = transactions
                .filter { it.type == TransactionType.PAYMENT && it.timestamp in dayStart until dayEnd }
                .sumOf { it.amount }
            total
        }
    }
    val maxTotal = dailyTotals.maxOrNull() ?: 0.0

    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = onSurface.copy(alpha = 0.5f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Spending this week",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurface
                )
                Text(
                    text = formatCompact(dailyTotals.sum()),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val dayLabels = listOf("S", "M", "T", "W", "T", "F", "S")
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = System.currentTimeMillis()
            val todayDow = calendar.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sunday

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                dailyTotals.forEachIndexed { index, total ->
                    val labelIndex = (todayDow - (6 - index) + 7) % 7

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        val fraction = if (maxTotal > 0) (total / maxTotal).toFloat() else 0f
                        val barHeight = if (total > 0) (fraction * 60).dp.coerceAtLeast(4.dp) else 2.dp

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeight)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (total > 0) accent else onSurface.copy(alpha = 0.15f))
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (index == 6) "Today" else dayLabels[labelIndex],
                            fontSize = 10.sp,
                            color = muted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceCard(
    netBalance: Double,
    totalSpent: Double,
    totalReceived: Double,
    hidden: Boolean
) {
    val gradientColors = listOf(GenZColors.FaveMagenta, GenZColors.FavePurple)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors()
    ) {
        Box(modifier = Modifier) {
            // Top gradient accent bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        brush = Brush.horizontalGradient(colors = gradientColors)
                    )
            )

            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Net Balance",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    // Sent / received pills
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatPill(
                            label = "Sent",
                            amount = if (hidden) "••••" else formatCurrency(totalSpent),
                            color = GenZColors.HyperPink
                        )
                        MiniStatPill(
                            label = "Received",
                            amount = if (hidden) "••••" else formatCurrency(totalReceived),
                            color = GenZColors.ElectricMint
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (hidden) "••••••" else formatCurrency(netBalance),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun onSurfaceColor(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)

@Composable
private fun MiniStat(label: String, amount: String, color: Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(text = label, fontSize = 11.sp, color = onSurfaceColor())
        Text(text = amount, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

/** Fave-style pill stat for balance card sub-entries */
@Composable
private fun MiniStatPill(label: String, amount: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 11.sp, color = onSurfaceColor())
        Box(
            modifier = Modifier
                .background(
                    color = color.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = amount,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .border(
                width = 2.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(color, color.copy(alpha = 0.5f))
                ),
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .height(IntrinsicSize.Min)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentTransactionItem(
    title: String,
    amount: String,
    time: String,
    isPositive: Boolean,
    hidden: Boolean = false
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Initial avatar instead of arrow icon
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPositive) UberColors.Success.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title.take(1).uppercase(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPositive) UberColors.Success else MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = time,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Text(
                text = if (hidden) "••••" else amount,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isPositive) UberColors.Success else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** Circular avatar + name, one tap to repeat a payment to this payee. */
@Composable
private fun PayAgainChip(name: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.take(1).uppercase(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(56.dp)
        )
    }
}
