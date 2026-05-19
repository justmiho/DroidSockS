package io.github.justmiho.droidsocks.ui.dashboard.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.justmiho.droidsocks.socks5.Socks5Controller
import io.github.justmiho.droidsocks.ui.common.CardHeader
import io.github.justmiho.droidsocks.ui.common.CommonCard

private fun formatSpeed(bytesPerSec: Long): String {
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var v = bytesPerSec.toDouble()
    var u = 0
    while (v >= 1024.0 && u < units.lastIndex) {
        v /= 1024.0
        u++
    }
    val valueStr = if (u == 0) v.toInt().toString() else String.format("%.1f", v)
    return "$valueStr ${units[u]}/s"
}

@Composable
fun NetworkSpeedCard(modifier: Modifier = Modifier) {
    val stats by Socks5Controller.stats.collectAsState()

    val upPoints = stats.upHistory.map { it.toFloat() }
    val downPoints = stats.downHistory.map { it.toFloat() }
    val totalPoints = run {
        val n = minOf(upPoints.size, downPoints.size)
        List(n) { i -> upPoints[i] + downPoints[i] }
    }

    val color = MaterialTheme.colorScheme.primary
    val strokePx = with(LocalDensity.current) { 2.dp.toPx() }

    CommonCard(
        modifier = modifier
            .fillMaxWidth()
            .height(174.dp),
        onClick = {},
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CardHeader(
                title = "网络速度",
                icon = Icons.Filled.Speed,
                padding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp),
                trailing = {
                    Text(
                        text = "↑ ${formatSpeed(stats.upSpeed)}   ↓ ${formatSpeed(stats.downSpeed)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            LineChart(
                points = totalPoints,
                color = color,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 16.dp),
                strokeWidth = strokePx,
            )
        }
    }
}
