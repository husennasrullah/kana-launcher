package com.kidslaunch.parent.ui.auth

import com.kidslaunch.parent.ui.common.ParentScaffold
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.shared.brand.BrandMark

@Composable
fun LoginScreen(
    state: AuthUiState,
    onLogin: (email: String, password: String) -> Unit,
    onGoRegister: () -> Unit,
    onErrorShown: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it)
            onErrorShown()
        }
    }

    ParentScaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            val viewportHeight = maxHeight
            LoginWave(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(45.dp))
            Column(
                Modifier.align(Alignment.TopCenter).widthIn(max = 460.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).heightIn(min = viewportHeight)
                    .padding(start = 32.dp, end = 32.dp, top = 24.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    Modifier.align(Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BrandMark()
                    Column {
                        Text("Kana Parent", style = MaterialTheme.typography.titleLarge)
                        Text("Ruang Digital Anak", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Image(
                    painterResource(R.drawable.family_tablet_login), null,
                    Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(.94f).heightIn(max = 200.dp).aspectRatio(1.5f),
                )
                Spacer(Modifier.height(16.dp))
                Text("Aman, fokus,\ndan sesuai usia.", style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(8.dp))
                Text("Temani anak menjelajahi dunia digital dengan tenang.", color = ParentColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(20.dp))
                AuthForm {
                    AuthTextField(
                        value = email, onValueChange = { email = it }, label = "Email", error = state.fieldErrors.email,
                        keyboardType = KeyboardType.Email, enabled = !state.loading,
                    )
                    AuthTextField(
                        value = password, onValueChange = { password = it }, label = "Password", error = state.fieldErrors.password,
                        keyboardType = KeyboardType.Password, password = true, imeAction = ImeAction.Done, enabled = !state.loading,
                    )
                    AuthSubmitButton("Masuk", state.loading) { onLogin(email, password) }
                    TextButton(onClick = onGoRegister, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
                        Text(buildAnnotatedString {
                            withStyle(SpanStyle(color = ParentColors.Ink)) { append("Belum punya akun? ") }
                            append("Daftar")
                        }, color = ParentColors.Primary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginWave(modifier: Modifier) {
    Canvas(modifier) {
        val wave = Path().apply {
            moveTo(0f, size.height * .2f)
            cubicTo(size.width * .14f, -size.height * .3f, size.width * .14f, size.height * .88f, size.width * .27f, size.height * .72f)
            cubicTo(size.width * .39f, size.height * .53f, size.width * .4f, size.height * .87f, size.width * .47f, size.height)
            lineTo(size.width * .77f, size.height)
            cubicTo(size.width * .87f, size.height * .8f, size.width * .88f, size.height * .15f, size.width, size.height * .32f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(wave, ParentColors.AccentLight.copy(alpha = .34f))
    }
}
