package io.github.justmiho.droidsocks.ui.dashboard.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DataSaverOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.justmiho.droidsocks.socks5.Socks5Controller
import io.github.justmiho.droidsocks.ui.common.CardHeader
import io.github.justmiho.droidsocks.ui.common.CommonCard

private fun formatBytes(bytes: Long): Pair<String, String> {
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var v = bytes.toDouble()
    var u = 0
    while (v >= 1024.0 && u < units.lastIndex) {
        v /= 1024.0
        u++
    }
    val valueStr = if (u == 0) v.toInt().toString() else String.format("%.2f", v)
    return valueStr to units[u]
}

@Composable
fun TrafficUsageCard(modifier: Modifier = Modifier) {
    val stats by Socks5Controller.stats.collectAsState()
    val upBytes = stats.upBytes
    val downBytes = stats.downBytes

    val primary = MaterialTheme.colorScheme.primary
    val secondary = primary.copy(alpha = 0.4f)

    CommonCard(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp),
        onClick = {},
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CardHeader(title = "流量统计", icon = Icons.Filled.DataSaverOff)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            DonutChart(
                                values = listOf(upBytes.toFloat(), downBytes.toFloat()),
                                colors = listOf(primary, secondary),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End,
                        ) {
                            LegendRow(color = primary, label = "上传")
                            Spacer(Modifier.height(4.dp))
                            LegendRow(color = secondary, label = "下载")
                        }

                        Spacer(Modifier.width(8.dp))
                    }
                }
                TrafficLine(
                    icon = Icons.Filled.ArrowUpward,
                    tint = primary,
                    bytes = upBytes,
                )
                Spacer(Modifier.height(8.dp))
                TrafficLine(
                    icon = Icons.Filled.ArrowDownward,
                    tint = secondary,
                    bytes = downBytes,
                )
            }
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 20.dp, height = 8.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TrafficLine(
    icon: ImageVector,
    tint: Color,
    bytes: Long,
) {
    val (value, unit) = formatBytes(bytes)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = unit,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

