package com.nbtube.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

// Google's page in the app's language (nothing on it is parsed); YouTube's landing stays English.
private fun signInUrl() =
    "https://accounts.google.com/ServiceLogin?service=youtube&uilel=3&passive=true&hl=${AppLanguage.webTag}" +
        "&continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue%26app%3Dm%26hl%3Den%26next%3D%252F"

/**
 * Google's own sign-in page. nbtube never sees the password; once the page lands back on
 * YouTube signed in, the youtube.com cookies are taken over (encrypted) and the WebView's
 * copy is wiped.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SignInScreen(onDone: () -> Unit, onCancel: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var finishing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(c.surface).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).pressable(onClick = onCancel), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, stringResource(R.string.ui_cancel))
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ui_sign_in_title), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, null, tint = c.onSurfaceVariant, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.ui_sign_in_line), color = c.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        }
        Box(Modifier.weight(1f)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    val cookies = CookieManager.getInstance()
                    // Start clean so a half-finished earlier attempt can't leak in.
                    cookies.removeAllCookies(null)
                    cookies.setAcceptCookie(true)
                    WebView(context).apply {
                        cookies.setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        // Google refuses sign-in from user agents that announce an embedded
                        // WebView ("; wv"); this is the same Chrome engine without the marker.
                        settings.userAgentString = WebSettings.getDefaultUserAgent(context).replace("; wv", "")
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String) {
                                if (finishing) return
                                val header = cookies.getCookie(Account.ORIGIN)
                                if (!Account.looksSignedIn(header)) return
                                finishing = true
                                scope.launch {
                                    runCatching { Account.completeSignIn(header) }
                                        .onSuccess {
                                            cookies.removeAllCookies(null)
                                            cookies.flush()
                                            onDone()
                                        }
                                        .onFailure {
                                            finishing = false
                                            error = str(R.string.ui_sign_in_error)
                                        }
                                }
                            }
                        }
                        loadUrl(signInUrl())
                    }
                },
            )
            if (finishing || error != null) {
                Column(
                    Modifier.fillMaxSize().background(c.surface).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    if (error == null) {
                        CircularProgressIndicator(color = c.primary, strokeWidth = 4.dp, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.ui_finishing_sign_in), fontWeight = FontWeight.Bold)
                    } else {
                        Text(error.orEmpty(), textAlign = TextAlign.Center, color = c.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        PillButton(stringResource(R.string.ui_close), onCancel)
                    }
                }
            }
        }
    }
}

/** The account switcher's sheet: open flag, set by the avatar's double tap and by Settings › Account. */
object AccountSwitcher {
    var open by mutableStateOf(false)
}

/** Every saved account (the active one first, ticked), then "Add account". A tap switches, like Instagram. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSwitcherSheet(onDismiss: () -> Unit, onAdd: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val unlockTitle = stringResource(R.string.guest_unlock_title)
    val unlockLine = stringResource(R.string.guest_unlock_line)
    val unlockLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) GuestMode.set(false)
    }
    // Turning guest mode off asks for the phone's screen lock (PIN, pattern or biometrics) first.
    fun turnOffGuest() {
        val activity = context.findActivity()
        val keyguard = activity?.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (activity == null || keyguard == null || !keyguard.isDeviceSecure) {
            GuestMode.set(false)
            return
        }
        if (Build.VERSION.SDK_INT >= 30 && confirmWithBiometrics(activity, unlockTitle, unlockLine) { GuestMode.set(false) }) return
        val intent = runCatching { keyguard.createConfirmDeviceCredentialIntent(unlockTitle, unlockLine) }.getOrNull()
        if (intent == null) GuestMode.set(false) else runCatching { unlockLauncher.launch(intent) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        ) {
            Text(stringResource(R.string.ui_accounts_title), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Spacer(Modifier.height(8.dp))
            SheetSwitch(stringResource(R.string.guest_title), stringResource(R.string.guest_line), GuestMode.active) { on ->
                when {
                    on -> GuestMode.set(true)
                    GuestMode.active -> turnOffGuest()
                }
            }
            Spacer(Modifier.height(6.dp))
            Account.accounts.forEach { account ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .pressable(pressedScale = 0.98f) {
                            if (account.id != Account.activeId) Account.switchTo(account.id)
                            onDismiss()
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChannelAvatar(account.avatar, account.name, size = 40)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(account.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                        account.handle?.let { Text(it, color = c.onSurfaceVariant, fontSize = 12.5.sp, maxLines = 1) }
                    }
                    if (account.id == Account.activeId) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .pressable(pressedScale = 0.98f, onClick = onAdd)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.tertiaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = c.onTertiaryContainer, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.ui_account_add), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Shows the system biometric/PIN prompt; false when it can't (no biometric/PIN, old phone) so the caller falls back. */
@RequiresApi(30)
private fun confirmWithBiometrics(activity: Activity, title: String, line: String, onOk: () -> Unit): Boolean {
    val allowed = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val manager = activity.getSystemService(BiometricManager::class.java) ?: return false
    if (manager.canAuthenticate(allowed) != BiometricManager.BIOMETRIC_SUCCESS) return false
    val prompt = BiometricPrompt.Builder(activity)
        .setTitle(title)
        .setDescription(line)
        .setAllowedAuthenticators(allowed)
        .build()
    prompt.authenticate(
        CancellationSignal(),
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onOk()
        },
    )
    return true
}

/** Account button in the headers: the avatar when signed in, a person icon otherwise. A double tap switches accounts. */
@Composable
fun AccountAction(onClick: () -> Unit) {
    val profile = Account.profile
    if (profile == null) {
        CircleAction(Icons.Rounded.AccountCircle, stringResource(R.string.ui_sign_in), onClick)
    } else {
        Box(
            Modifier
                .size(44.dp)
                // One tap opens Settings as before; two, or a long press, the account list.
                .pointerInput(Account.accounts.size) {
                    detectTapGestures(
                        onTap = { onClick() },
                        onDoubleTap = { AccountSwitcher.open = true },
                        onLongPress = { AccountSwitcher.open = true },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            ChannelAvatar(profile.avatar, profile.name, size = 40)
        }
    }
}
