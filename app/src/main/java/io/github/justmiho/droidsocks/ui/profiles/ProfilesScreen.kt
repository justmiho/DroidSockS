package io.github.justmiho.droidsocks.ui.profiles

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.justmiho.droidsocks.socks5.Socks5Link
import io.github.justmiho.droidsocks.socks5.Socks5ProfileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

private const val PREFS_NAME = Socks5ProfileStore.PREFS_NAME
private const val KEY_PORT = Socks5ProfileStore.KEY_PORT
private const val KEY_USERNAME = Socks5ProfileStore.KEY_USERNAME
private const val KEY_PASSWORD = Socks5ProfileStore.KEY_PASSWORD
private val DEFAULT_PORT = Socks5ProfileStore.DEFAULT_PORT.toString()

private const val SOCKS5_PASSWORD_CHARS =
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789" +
        "!#\$%&()*+,-./:;<=>?@[]^_{|}~"

private fun sanitizePassword(input: String): String =
    input.filter { it in SOCKS5_PASSWORD_CHARS }

private fun randomPort(): String = Random.nextInt(10_000, 65_536).toString()

private fun randomPassword(length: Int = 16): String =
    (1..length).map { SOCKS5_PASSWORD_CHARS.random() }.joinToString("")

private data class ProfileData(val port: String, val username: String, val password: String)

private fun Context.loadProfile(): ProfileData {
    val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return ProfileData(
        port = prefs.getString(KEY_PORT, DEFAULT_PORT) ?: DEFAULT_PORT,
        username = prefs.getString(KEY_USERNAME, "") ?: "",
        password = prefs.getString(KEY_PASSWORD, "") ?: "",
    )
}

private fun Context.saveProfile(data: ProfileData) {
    getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
        putString(KEY_PORT, data.port)
        putString(KEY_USERNAME, data.username)
        putString(KEY_PASSWORD, data.password)
        apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(contentPadding: PaddingValues = PaddingValues()) {
    val layoutDirection = LocalLayoutDirection.current
    val sidesOnly = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection),
        end = contentPadding.calculateEndPadding(layoutDirection),
        bottom = contentPadding.calculateBottomPadding(),
        top = 0.dp,
    )

    val context = LocalContext.current
    val initial = remember { context.loadProfile() }
    var port by rememberSaveable { mutableStateOf(initial.port) }
    var username by rememberSaveable { mutableStateOf(initial.username) }
    var password by rememberSaveable { mutableStateOf(initial.password) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .padding(sidesOnly),
        topBar = {
            TopAppBar(
                title = { Text("配置") },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val portInt = port.toIntOrNull()?.takeIf { it in 1..65535 }
                                ?: Socks5ProfileStore.DEFAULT_PORT
                            val link = withContext(Dispatchers.IO) {
                                Socks5Link.build(portInt, username, password)
                            }
                            val clipboard = context
                                .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("SOCKS5", link))
                            snackbarHostState.showSnackbar("已复制：$link")
                        }
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "复制 SOCKS5 链接")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    context.saveProfile(ProfileData(port, username, password))
                    scope.launch { snackbarHostState.showSnackbar("已保存") }
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = { Icon(Icons.Filled.Save, contentDescription = null) },
                text = { Text("保存") },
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = port,
                onValueChange = { v ->
                    val digits = v.filter { it.isDigit() }.take(5)
                    val n = digits.toIntOrNull()
                    port = when {
                        digits.isEmpty() -> ""
                        n != null && n in 0..65535 -> digits
                        else -> port
                    }
                },
                label = { Text("端口") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                trailingIcon = {
                    IconButton(onClick = { port = randomPort() }) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "随机端口")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = sanitizePassword(it) },
                label = { Text("用户名") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = sanitizePassword(it) },
                label = { Text("密码") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    Row {
                        IconButton(onClick = { password = randomPassword() }) {
                            Icon(Icons.Filled.Shuffle, contentDescription = "随机密码")
                        }
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Filled.VisibilityOff
                                } else {
                                    Icons.Filled.Visibility
                                },
                                contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

