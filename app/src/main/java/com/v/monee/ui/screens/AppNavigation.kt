package com.v.monee.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.AppRepository
import com.v.monee.data.CreditCardEntity
import com.v.monee.data.CreditScoreEntity
import com.v.monee.data.CredCoinsEntity
import com.v.monee.data.Transaction
import com.v.monee.data.TransactionType
import com.v.monee.receipt.ReceiptManager
import com.v.monee.security.SecurityManager as MoneeSecurityManager
import com.v.monee.ui.kit.*
import com.v.monee.ui.theme.CredTheme
import com.v.monee.ui.theme.CredThemeMode
import com.v.monee.utils.formatCurrency
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.composable
import androidx.navigation.compose.NavHost

sealed class Screen(
    val route: String,
    val title: String
) {
    object Home : Screen("home", "Home")
    object Cards : Screen("cards", "Cards")
    object Pay : Screen("pay", "Pay")
    object Rewards : Screen("rewards", "Rewards")
    object Settings : Screen("settings", "Settings")
    object CreditScore : Screen("credit_score", "Credit Score")
}

val items = listOf<Screen>(
    Screen.Home,
    Screen.Cards,
    Screen.Pay,
    Screen.Rewards,
    Screen.Settings,
    Screen.CreditScore
)

class AppState(
    val themeMode: CredThemeMode,
    val onThemeModeChange: (CredThemeMode) -> Unit,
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
    repository: AppRepository,
    receiptManager: ReceiptManager,
    securityManager: MoneeSecurityManager,
    onScanQR: () -> Unit = {},
    onCheckBalance: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var themeMode by rememberSaveable {
        mutableStateOf(
            runCatching { CredThemeMode.valueOf(prefs.getString("theme_mode", null) ?: "") }
                .getOrDefault(CredThemeMode.DARK)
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

    var payPrefill by remember { mutableStateOf<Transaction?>(null) }

    CredTheme(themeMode = themeMode) {
        Scaffold(
            floatingActionButton = {
                OfflineShieldBadge(
                    modifier = Modifier.padding(16.dp),
                    onClick = { appState.onOfflineModeChange(!appState.isOfflineMode) }
                )
            },
            bottomBar = {
                BottomNavigationBar(
                    navController = navController,
                    items = items,
                    onTabSelected = { index ->
                        navController.navigate(items[index].route)
                    }
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() },
                        navController = navController
                    )
                }
                composable(Screen.Cards.route) {
                    CreditCardScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.Pay.route) {
                    PayScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() },
                        prefill = payPrefill,
                        onPrefillConsumed = { payPrefill = null }
                    )
                }
                composable(Screen.Rewards.route) {
                    RewardsScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        receiptManager = receiptManager,
                        repository = repository,
                        securityManager = securityManager,
                        appState = appState,
                        onCheckBalance = onCheckBalance
                    )
                }
                composable(Screen.CreditScore.route) {
                    CreditScoreScreen(
                        repository = repository,
                        onBackClick = { navController.navigateUp() }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    navController: NavController,
    modifier: Modifier = Modifier,
    onTabSelected: (Int) -> Unit,
    items: List<Screen>
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val accent = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(MaterialTheme.colorScheme.surface),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEachIndexed { index, screen ->
            val selected = currentRoute == screen.route
            Text(
                text = screen.title,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onTabSelected(index) }
                    .padding(vertical = 8.dp)
                    .align(Alignment.CenterVertically),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun HomeScreen(
    repository: AppRepository,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    navController: NavController = rememberNavController()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var creditScore by remember { mutableStateOf<CreditScoreEntity?>(null) }
    var creditCards by remember { mutableStateOf(listOf<CreditCardEntity>()) }
    var credCoins by remember { mutableStateOf<CredCoinsEntity?>(null) }

    LaunchedEffect(Unit) {
        scope.launch {
            repository.seedInitialData()
            creditScore = repository.getLatestCreditScore()
            creditCards = repository.allCreditCards.first()
            credCoins = repository.getCredCoins()
        }
    }

    val totalOutstanding = creditCards.sumOf { it.outstandingBalance }
    val totalCreditLimit = creditCards.sumOf { it.creditLimit }
    val coinBalance = credCoins?.balance ?: 0
    val scoreValue = creditScore?.score ?: 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // App header
        Text(
            text = "Monee",
            style = MoneeTokens.Typography.H2,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Credit score card — glassmorphism
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = MoneeTokens.SpaceMd),
            borderColor = MoneeTokens.Colors.GlassBorder,
            background = MoneeTokens.Colors.GlassBackground,
            shape = MoneeTokens.RadiusLg
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Credit Score",
                    style = MoneeTokens.Typography.Caption
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$scoreValue",
                    style = TextStyle(
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        scoreValue >= 750 -> "Excellent"
                        scoreValue >= 650 -> "Good"
                        scoreValue >= 550 -> "Average"
                        else -> "Poor"
                    },
                    style = MoneeTokens.Typography.Caption,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(MoneeTokens.SpaceLg))

        // Balance row — two glass cards side by side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCard(
                modifier = Modifier.weight(1f),
                borderColor = MoneeTokens.Colors.GlassBorder,
                background = MoneeTokens.Colors.GlassBackground,
                shape = MoneeTokens.RadiusMd
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Monee Balance",
                        style = MoneeTokens.Typography.Caption
                    )
                    Text(
                        text = "$coinBalance",
                        style = MoneeTokens.Typography.H3,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            GlassCard(
                modifier = Modifier.weight(1f),
                borderColor = MoneeTokens.Colors.GlassBorder,
                background = MoneeTokens.Colors.GlassBackground,
                shape = MoneeTokens.RadiusMd
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Total Outstanding",
                        style = MoneeTokens.Typography.Caption
                    )
                    Text(
                        text = "₹${totalOutstanding.toInt()}",
                        style = MoneeTokens.Typography.H3,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(MoneeTokens.SpaceLg))

        Text(
            text = "Credit Cards",
            style = MoneeTokens.Typography.Label,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (creditCards.isEmpty()) {
            Text("No credit cards added")
        } else {
            creditCards.forEach { card ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable { navController.navigate(Screen.Cards.route) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = card.bankName.take(1).uppercase(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = card.bankName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "\u2022\u2022\u2022\u2022 ${card.cardNumberLast4}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "₹${card.outstandingBalance.toInt()}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Due ${card.dueDate}th",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
                if (card != creditCards.last()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Divider(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradientPrimaryButton(
                text = "Pay Bill",
                onClick = { navController.navigate(Screen.Pay.route) },
                modifier = Modifier.weight(1f).height(48.dp)
            )
            GradientPrimaryButton(
                text = "Add Card",
                onClick = { navController.navigate(Screen.Cards.route) },
                modifier = Modifier.weight(1f).height(48.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoneeSecondaryButton(
                text = "Check Score",
                onClick = { navController.navigate(Screen.CreditScore.route) },
                modifier = Modifier.weight(1f).height(48.dp)
            )
            MoneeSecondaryButton(
                text = "Rewards",
                onClick = { navController.navigate(Screen.Rewards.route) },
                modifier = Modifier.weight(1f).height(48.dp)
            )
        }
    }
}
