package com.leaf.classifier.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaf.classifier.ml.ClassificationResult
import com.leaf.classifier.ui.theme.*
import kotlin.math.roundToInt

/**
 * Result Screen — displays the captured image and all classification results
 * sorted from highest to lowest probability.
 *
 * Each result row shows:
 *  - Rank number
 *  - Class label
 *  - Animated probability bar
 *  - Percentage text
 */
@Composable
fun ResultScreen(
    bitmap: Bitmap?,
    results: List<ClassificationResult>,
    isLoading: Boolean,
    onRecapture: () -> Unit,
    onHome: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {

        // ── Header ────────────────────────────────────────────────────────
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Green900, Green700))
                    )
                    .padding(20.dp)
            ) {
                Text(
                    text       = "Classification Results",
                    color      = OnGreen,
                    fontSize   = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // ── Captured image ────────────────────────────────────────────────
        item {
            bitmap?.let { bmp ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape  = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Image(
                        bitmap             = bmp.asImageBitmap(),
                        contentDescription = "Captured leaf image",
                        contentScale       = ContentScale.Crop,
                        modifier           = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }
        }

        // ── Loading spinner ───────────────────────────────────────────────
        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Green700)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text  = "Running inference…",
                            color = Green700,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // ── Results section label ─────────────────────────────────────────
        if (!isLoading && results.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text       = "All Classes",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 16.sp,
                        color      = Green900
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text     = "(sorted by confidence)",
                        fontSize = 13.sp,
                        color    = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        // ── Result rows ───────────────────────────────────────────────────
        if (!isLoading) {
            itemsIndexed(results) { index, result ->
                ResultRow(rank = index + 1, result = result, isTop = index == 0)
            }
        }

        // ── Empty state ───────────────────────────────────────────────────
        if (!isLoading && results.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text  = "No results available.\nPlease try again.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // ── Action buttons ────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Recapture button
                OutlinedButton(
                    onClick  = onRecapture,
                    shape    = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(52.dp),
                    border   = BorderStroke(2.dp, Green700),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = Green700)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Recapture", fontWeight = FontWeight.SemiBold)
                }

                // Home button
                Button(
                    onClick  = onHome,
                    shape    = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = Green700)
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Home", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * A single row showing class label, animated probability bar, and score.
 */
@Composable
fun ResultRow(rank: Int, result: ClassificationResult, isTop: Boolean) {
    // Animate the bar width from 0 → actual probability
    val animatedProgress by animateFloatAsState(
        targetValue  = result.probability,
        animationSpec = tween(durationMillis = 600, delayMillis = rank * 80, easing = FastOutSlowInEasing),
        label        = "bar_${result.label}"
    )

    val barColor  = if (isTop) Green700 else Green400
    val bgColor   = if (isTop) Green50 else Color.White
    val textColor = if (isTop) Green900 else MaterialTheme.colorScheme.onSurface

    Card(
        modifier  = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape     = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(if (isTop) 3.dp else 1.dp),
        colors    = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier            = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment   = Alignment.CenterVertically
            ) {
                // Rank badge + label
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Rank number badge
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(barColor, shape = RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text       = "$rank",
                            color      = OnGreen,
                            fontSize   = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text       = result.label,
                        fontWeight = if (isTop) FontWeight.Bold else FontWeight.Normal,
                        fontSize   = 15.sp,
                        color      = textColor,
                        modifier   = Modifier.weight(1f)
                    )
                }

                // Percentage
                Text(
                    text       = "${(result.probability * 100).roundToInt()}%",
                    fontWeight = FontWeight.Bold,
                    fontSize   = 15.sp,
                    color      = barColor
                )
            }

            Spacer(Modifier.height(8.dp))

            // Probability bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor.copy(alpha = 0.15f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = animatedProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(barColor)
                )
            }

            // Raw probability value beneath the bar
            Text(
                text     = "Score: ${"%.4f".format(result.probability)}",
                fontSize = 11.sp,
                color    = textColor.copy(alpha = 0.55f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
