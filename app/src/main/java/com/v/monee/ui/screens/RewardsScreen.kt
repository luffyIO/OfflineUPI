package com.v.monee.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.AppRepository
import com.v.monee.data.CoinTransactionType
import com.v.monee.data.RedemptionStatus
import com.v.monee.data.Reward
import com.v.monee.data.RewardCategory
import com.v.monee.data.RewardEntity
import com.v.monee.ui.kit.*
import com.v.monee.ui.theme.MoneeColors
import kotlinx.coroutines.launch

/**
 * Monee Balance & Rewards Store Screen.
 * Shows coin balance, rewards catalog, and redemption history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardsScreen(
    repository: AppRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var coins by remember { mutableStateOf<com.v.monee.data.CredCoinsEntity?>(null) }
    var rewards by remember { mutableStateOf(listOf<RewardEntity>()) }
    var redemptions by remember { mutableStateOf(listOf<com.v.monee.data.RewardRedemptionEntity>()) }

    LaunchedEffect(Unit) {
        scope.launch {
            repository.seedInitialData()
            coins = repository.getCredCoins()
            repository.allRewards.collect { rewards = it }
            repository.allRewardRedemptions.collect { redemptions = it }
        }
    }

    val coinBalance = coins?.balance ?: 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Monee Balance", color = Color.White) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Coin balance header
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Monee Balance",
                                fontSize = 14.sp,
                                color = Color.Black.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "$coinBalance",
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Total Earned",
                                fontSize = 12.sp,
                                color = Color.Black.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "${coins?.totalEarned ?: 0}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black
                            )
                        }
                        Column {
                            Text(
                                text = "Redeemed",
                                fontSize = 12.sp,
                                color = Color.Black.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "${coins?.totalRedeemed ?: 0}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Rewards catalog
            Text(
                text = "Rewards Store",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (rewards.isEmpty()) {
                MoneeEmptyState(
                    icon = Icons.Default.Star,
                    title = "No rewards available",
                    description = "Check back later for exciting rewards",
                    modifier = Modifier.fillMaxWidth(),

                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rewards, key = { it.id }) { reward ->
                        RewardCard(
                            reward = reward,
                            coinBalance = coinBalance,
                            onRedeem = {
                                scope.launch {
                                    val success = repository.redeemReward(reward)
                                    if (success) {
                                        coins = repository.getCredCoins()
                                        repository.allRewardRedemptions.collect { redemptions = it }
                                        Toast.makeText(context, "Reward redeemed! Check your redemptions.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Insufficient coins", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Recent redemptions
            if (redemptions.isNotEmpty()) {
                Text(
                    text = "Recent Redemptions",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(redemptions.take(5), key = { it.id }) { redemption ->
                        RedemptionItem(redemption = redemption)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // How to earn section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "How to Earn Monee Balance",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        EarnItem(
                            icon = Icons.Default.Payment,
                            title = "Pay Bills",
                            description = "Pay credit card bills to earn coins",
                            coins = "+500"
                        )
                        EarnItem(
                            icon = Icons.Default.TrendingUp,
                            title = "Improve Score",
                            description = "Increase your credit score",
                            coins = "+200"
                        )
                        EarnItem(
                            icon = Icons.Default.People,
                            title = "Refer Friends",
                            description = "Invite friends to join Monee",
                            coins = "+1000"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardCard(
    reward: RewardEntity,
    coinBalance: Int,
    onRedeem: () -> Unit
) {
    val canAfford = coinBalance >= reward.coinsRequired

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = reward.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                    Text(
                        text = reward.description,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 2
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${reward.coinsRequired}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoneeColors.Gold
                    )
                    Text(
                        text = "COINS",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            MoneePrimaryButton(
                text = if (canAfford) "Redeem" else "Insufficient Coins",
                onClick = { onRedeem() },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                enabled = canAfford
            )
        }
    }
}

@Composable
private fun RedemptionItem(
    redemption: com.v.monee.data.RewardRedemptionEntity
) {
    val statusColor = when (redemption.status) {
        RedemptionStatus.COMPLETED.name -> Color(0xFF2ED573)
        RedemptionStatus.FAILED.name -> MaterialTheme.colorScheme.error
        RedemptionStatus.PENDING.name -> Color(0xFFFFA502)
        RedemptionStatus.EXPIRED.name -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = MoneeColors.Gold,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = redemption.rewardTitle,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Spent ${redemption.coinsSpent} coins",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = redemption.status,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = statusColor
        )
    }
}

@Composable
private fun EarnItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    coins: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MoneeColors.Gold,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = description,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Text(
            text = coins,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MoneeColors.Success
        )
    }
}
