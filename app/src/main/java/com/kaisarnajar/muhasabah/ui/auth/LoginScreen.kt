package com.kaisarnajar.muhasabah.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kaisarnajar.muhasabah.data.ApiResult
import com.kaisarnajar.muhasabah.data.repo.SessionRepository
import com.kaisarnajar.muhasabah.ui.components.Deep
import com.kaisarnajar.muhasabah.ui.components.DeepStatusBar
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.PrimaryButton
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.factoryOf
import com.kaisarnajar.muhasabah.ui.home.Quote
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.Space
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginState(val busy: Boolean = false, val error: String? = null)

class LoginViewModel(private val session: SessionRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginState())
    val state = _state.asStateFlow()

    fun signIn(email: String, password: String) {
        if (_state.value.busy) return
        if (email.isBlank() || password.isEmpty()) {
            _state.value = LoginState(error = "Enter your email and password.")
            return
        }
        _state.value = LoginState(busy = true)
        viewModelScope.launch {
            val result = session.signIn(email, password)
            _state.value = LoginState(error = (result as? ApiResult.Err)?.message)
        }
    }
}

@Composable
fun LoginScreen(viewModel: LoginViewModel = viewModel(factory = factoryOf { LoginViewModel(it.session) })) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    // Not saved with the screen's state, which can be written to disk.
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    val submit = {
        focus.clearFocus()
        viewModel.signIn(email, password)
    }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Deep(Modifier.fillMaxWidth().clip(Radius.band)) {
            Quote(Modifier.align(Alignment.Center).statusBarsPadding().padding(horizontal = Space.margin).padding(top = 16.dp, bottom = 28.dp).widthIn(max = 480.dp))
        }
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 24.dp).padding(top = 28.dp, bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.padding(bottom = 8.dp)) {
                Text("Muhasabah", Modifier.semantics { heading() }, style = AppTheme.type.display)
                QuietText("Take account of your day.")
            }
            Field(
                email, { email = it }, "Email",
                Modifier.semantics { contentType = ContentType.EmailAddress },
                enabled = !state.busy,
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            Field(
                password, { password = it }, "Password",
                Modifier.semantics { contentType = ContentType.Password },
                enabled = !state.busy,
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                actions = KeyboardActions(onGo = { submit() }),
                transformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = {
                    IconButton({ visible = !visible }) {
                        Icon(
                            if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            if (visible) "Hide password" else "Show password",
                        )
                    }
                },
            )
            state.error?.let {
                Text(
                    it, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = AppTheme.colors.negative, style = AppTheme.type.label,
                )
            }
            PrimaryButton(
                if (state.busy) "Signing in" else "Sign in", submit,
                Modifier.fillMaxWidth().padding(top = 8.dp), busy = state.busy,
            )
        }
    }
    DeepStatusBar(scroll)
}
