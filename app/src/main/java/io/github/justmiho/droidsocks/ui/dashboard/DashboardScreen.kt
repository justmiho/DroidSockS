package io.github.justmiho.droidsocks.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import io.github.justmiho.droidsocks.socks5.Socks5Controller
import io.github.justmiho.droidsocks.socks5.Socks5ProfileStore
import io.github.justmiho.droidsocks.ui.dashboard.widgets.IntranetIpCard
import io.github.justmiho.droidsocks.ui.dashboard.widgets.NetworkDetectionCard
import io.github.justmiho.droidsocks.ui.dashboard.widgets.NetworkSpeedCard
import io.github.justmiho.droidsocks.ui.dashboard.widgets.StartButton
import io.github.justmiho.droidsocks.ui.dashboard.widgets.TrafficUsageCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(contentPadding: PaddingValues = PaddingValues()) {
    val layoutDirection = LocalLayoutDirection.current
    val sidesOnly = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection),
        end = contentPadding.calculateEndPadding(layoutDirection),
        bottom = contentPadding.calculateBottomPadding(),
        top = 0.dp,
    )

    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val serviceState by Socks5Controller.state.collectAsState()
    val errorMsg by Socks5Controller.errors.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(errorMsg) {
        val msg = errorMsg
        if (!msg.isNullOrEmpty()) {
            snackbarHostState.showSnackbar(msg)
            Socks5Controller.consumeError()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .padding(sidesOnly),
        topBar = {
            TopAppBar(
                title = { Text("仪表盘") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            StartButton(
                running = serviceState.running,
                onToggle = {
                    if (serviceState.running) {
                        Socks5Controller.stop(appContext)
                    } else {
                        val profile = Socks5ProfileStore.load(appContext)
                        Socks5Controller.start(
                            appContext,
                            profile.port,
                            profile.username,
                            profile.password,
                        )
//                        scope.launch {
//                            val auth = if (profile.username.isEmpty() || profile.password.isEmpty()) {
//                                "无认证"
//                            } else {
//                                "用户名/密码"
//                            }
//                            snackbarHostState.showSnackbar("启动中 :${profile.port}（$auth）")
//                        }
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            NetworkSpeedCard()
            Row3(
                left = { NetworkDetectionCard(modifier = Modifier) },
                right = { IntranetIpCard(modifier = Modifier) },
            )
            Row3(
                left = { TrafficUsageCard(modifier = Modifier) },
                right = { Box(modifier = Modifier) },
            )

            Box(modifier = Modifier.padding(bottom = 88.dp))
        }
    }
}

@Composable
private fun Row3(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    androidx.compose.foundation.layout.Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) { left() }
        Box(modifier = Modifier.weight(1f)) { right() }
    }
}
