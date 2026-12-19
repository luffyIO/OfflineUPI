package com.v.monee.ui.screens

import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.AppRepository
import com.v.monee.data.CreditBureau
import com.v.monee.data.CreditScoreEntity
import com.v.monee.data.ScoreCategory
import com.v.monee.ui.kit.*
import com.v.monee.ui.theme.MoneeColors
import kotlinx.coroutines.launch

/**
 * Credit Score Screen — CRED-style.
 * Shows credit score with circular gauge, score category, and factors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditScoreScreen(
    repository: AppRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var score by remember { mutableStateOf<CreditScoreEntity?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        scope.launch {
            score = repository.getLatestCreditScore()
            if (score == null) {
                repository.insertCreditScore(
                    com.v.monee.data.CreditScoreEntity(
                        userId = "local_user",
                        score = 785,
                        bureau = CreditBureau.CRIF.name,
                        category = ScoreCategory.EXCELLENT.name,
                        factors = """["Payment history: Excellent","Credit utilization: Low","Credit mix: Good"]""",
                        checkedAt = System.currentTimeMillis(),
                        previousScore = 762
                    )
                )
                score = repository.getLatestCreditScore()
            }
        }
    }

    val category = when (score?.category) {
        "POOR" -> ScoreCategory.POOR
        "AVERAGE" -> ScoreCategory.AVERAGE
        "GOOD" -> ScoreCategory.GOOD
        "EXCELLENT" -> ScoreCategory.EXCELLENT
        else -> ScoreCategory.GOOD
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Credit Score", color = Color.White) },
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
            // Score header with circular gauge
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Your Credit Score",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "${score?.score ?: 0}",
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(AndroidColor.parseColor(category.color))
                )
                Text(
                    text = category.label,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(AndroidColor.parseColor(category.color)),
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                // Circular progress gauge - simple ring
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .aspectRatio(1f)
                        .border(
                            width = 8.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${score?.score ?: 0}",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(AndroidColor.parseColor(category.color))
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("300", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.weight(1f))
                    Text("900", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            val prevScore = score?.previousScore
            val change = if (prevScore != null) (score?.score ?: 0) - prevScore else 0
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Score Change",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = if (change >= 0) "+$change" else "$change",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (change >= 0) MoneeColors.Success else MaterialTheme.colorScheme.error
                        )
                    }
                    Icon(
                        imageVector = if (change >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        contentDescription = null,
                        tint = if (change >= 0) MoneeColors.Success else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Score Factors",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            val factors = when (score?.category) {
                "POOR" -> listOf(
                    "Payment history: Missed payments",
                    "Credit utilization: High (>80%)",
                    "Credit mix: Limited"
                )
                "AVERAGE" -> listOf(
                    "Payment history: Some delays",
                    "Credit utilization: Moderate (50-80%)",
                    "Credit mix: Basic"
                )
                "GOOD" -> listOf(
                    "Payment history: Good",
                    "Credit utilization: Low (<30%)",
                    "Credit mix: Diverse"
                )
                "EXCELLENT" -> listOf(
                    "Payment history: Excellent",
                    "Credit utilization: Very low",
                    "Credit mix: Rich"
                )
                else -> listOf(
                    "Payment history: Excellent",
                    "Credit utilization: Very low",
                    "Credit mix: Rich"
                )
            }

            factors.forEachIndexed { index, factor ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MoneeColors.Success,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = factor,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (index < factors.size - 1) Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(32.dp))

            MoneePrimaryButton(
                text = "Refresh Score",
                onClick = {
                    isRefreshing = true
                    scope.launch {
                        Thread.sleep(1000)
                        val newScore = (score?.score ?: 700) + (if (Math.random() > 0.5) 5 else -5)
                        val clampedScore = newScore.coerceIn(300, 900)
                        repository.insertCreditScore(
                            com.v.monee.data.CreditScoreEntity(
                                userId = "local_user",
                                score = clampedScore,
                                bureau = CreditBureau.CRIF.name,
                                category = when {
                                    clampedScore < 550 -> CreditBureau.CRIF.name
                                    clampedScore < 650 -> CreditBureau.CRIF.name
                                    clampedScore < 750 -> CreditBureau.CRIF.name
                                    else -> CreditBureau.CRIF.name
                                }.let {
                                    when {
                                        clampedScore < 550 -> ScoreCategory.POOR.name
                                        clampedScore < 650 -> ScoreCategory.AVERAGE.name
                                        clampedScore < 750 -> ScoreCategory.GOOD.name
                                        else -> ScoreCategory.EXCELLENT.name
                                    }
                                },
                                factors = """["Payment history","Credit utilization","Credit mix"]""",
                                checkedAt = System.currentTimeMillis(),
                                previousScore = score?.score
                            )
                        )
                        score = repository.getLatestCreditScore()
                        isRefreshing = false
                        Toast.makeText(context, "Score updated!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                loading = isRefreshing
            )
        }
    }
}
