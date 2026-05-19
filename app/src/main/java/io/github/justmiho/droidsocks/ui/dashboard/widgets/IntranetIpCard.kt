package io.github.justmiho.droidsocks.ui.dashboard.widgets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.justmiho.droidsocks.net.getLocalIpv4Address
import io.github.justmiho.droidsocks.ui.common.CardHeader
import io.github.justmiho.droidsocks.ui.common.CommonCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun IntranetIpCard(modifier: Modifier = Modifier) {
    var ip by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        ip = withContext(Dispatchers.IO) { getLocalIpv4Address() } ?: "未连接"
    }

    CommonCard(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp),
        onClick = {},
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CardHeader(title = "内网 IP", icon = Icons.Filled.Devices)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp)
                    .height(24.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (ip != null) {
                    Text(
                        text = ip!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
    }
}
