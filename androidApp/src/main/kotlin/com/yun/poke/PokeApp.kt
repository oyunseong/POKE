package com.yun.poke

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel

private enum class Screen { MAIN, WEB, SETTINGS }

@Composable
fun PokeApp(viewModel: WolViewModel = viewModel()) {
    var screen by remember { mutableStateOf(Screen.WEB) }

    MaterialTheme {
        when (screen) {
            Screen.MAIN -> MainScreen(
                viewModel = viewModel,
                onOpenWeb = { screen = Screen.WEB },
                onOpenSettings = { screen = Screen.SETTINGS },
            )
            Screen.WEB -> WebScreen(
                url = viewModel.settings.value.baseUrl,
                onBack = { screen = Screen.MAIN },
            )
            Screen.SETTINGS -> SettingsScreen(
                viewModel = viewModel,
                onBack = { screen = Screen.MAIN },
            )
        }
    }
}

@Composable
private fun MainScreen(
    viewModel: WolViewModel,
    onOpenWeb: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text("⚙️ 설정", fontSize = 16.sp)
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("🖥", fontSize = 72.sp)

                Spacer(Modifier.height(32.dp))

                Button(
                    onClick = viewModel::poke,
                    enabled = uiState !is WolUiState.Loading,
                    shape = CircleShape,
                    modifier = Modifier.size(160.dp),
                ) {
                    Text("콕", fontSize = 40.sp)
                }

                Spacer(Modifier.height(24.dp))

                Box(
                    modifier = Modifier.height(56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (val state = uiState) {
                        WolUiState.Idle -> Text(
                            "버튼을 눌러 PC를 깨우세요",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        WolUiState.Loading -> CircularProgressIndicator()
                        WolUiState.Success -> Text(
                            "✅ PC가 켜지고 있어요!",
                            fontSize = 18.sp,
                        )
                        is WolUiState.Error -> Text(
                            "❌ 실패: ${state.message}",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                TextButton(onClick = onOpenWeb) {
                    Text("🌐 웹으로 열기", fontSize = 15.sp)
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebScreen(url: String, onBack: () -> Unit) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.padding(4.dp)
            ) {
                Text("← 뒤로")
            }

            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest,
                            ) = false // 모든 URL을 WebView 내에서 처리
                        }
                        loadUrl(url)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SettingsScreen(viewModel: WolViewModel, onBack: () -> Unit) {
    val saved by viewModel.settings.collectAsState()
    var id by remember { mutableStateOf(saved.id) }
    var password by remember { mutableStateOf(saved.password) }
    var baseUrl by remember { mutableStateOf(saved.baseUrl) }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("설정", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = id,
                onValueChange = { id = it },
                label = { Text("라우터 로그인 아이디") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("비밀번호") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("서버 주소") },
                placeholder = { Text("http://192.168.45.1:8079") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    viewModel.saveSettings(id, password, baseUrl)
                    viewModel.resetState()
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("저장")
            }

            TextButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("취소")
            }
        }
    }
}
