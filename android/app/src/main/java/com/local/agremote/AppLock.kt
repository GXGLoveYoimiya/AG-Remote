package com.local.agremote

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.addCallback
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.local.agremote.ui.AgAppTheme
import com.local.agremote.ui.I18n

/** 应用锁：刚启动、或离开 App 超过一分钟再回来时，要先验证指纹或锁屏密码。 */
object AppLock {
    private const val GRACE_MS = 60_000L
    @Volatile private var locked = true // 进程刚启动时视为锁着
    @Volatile private var leftAt = 0L // 0 = 正在用，没有离开

    fun deviceSecure(ctx: Context) = ctx.getSystemService(KeyguardManager::class.java).isDeviceSecure

    /** 现在要不要挡住界面。手机没有锁屏密码时没法验证，就不锁，免得进不去。 */
    fun check(ctx: Context, prefs: Prefs): Boolean {
        if (!prefs.appLock || !deviceSecure(ctx)) return false
        if (!locked && leftAt > 0 && SystemClock.elapsedRealtime() - leftAt > GRACE_MS) locked = true
        return locked
    }

    fun onLeave() { if (!locked) leftAt = SystemClock.elapsedRealtime() }
    /** 回到 App 且不用验证。 */
    fun onEnter() { leftAt = 0L }
    fun unlock() { locked = false; leftAt = 0L }
}

/** 盖在主界面上的锁定页。单独一个 Activity，主界面里的弹窗和底部面板也能一起挡住。 */
class LockActivity : ComponentActivity() {
    private var cancel: CancellationSignal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        I18n.currentLang = com.local.agremote.ui.resolveAppLang(prefs.language)
        onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) } // 返回键回桌面，不能绕过去
        setContent {
            AgAppTheme(prefs.themeConfig) {
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Lock, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Text(I18n.t("验证身份后继续使用"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = { ask() }) { Text(I18n.t("解锁")) }
                }
            }
        }
        if (savedInstanceState == null) window.decorView.post { ask() }
    }

    override fun onStart() {
        super.onStart()
        if (!AppLock.check(this, Prefs(this))) finish() // 锁着的时候手机的锁屏密码被取消了，没法验证，直接放行
    }

    private fun ask() {
        if (cancel != null || isFinishing) return
        val b = BiometricPrompt.Builder(this).setTitle(getString(R.string.app_name)).setSubtitle(I18n.t("验证身份后继续使用"))
        if (Build.VERSION.SDK_INT >= 30) {
            b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        } else {
            @Suppress("DEPRECATION") b.setDeviceCredentialAllowed(true)
        }
        val c = CancellationSignal().also { cancel = it }
        runCatching {
            b.build().authenticate(c, mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    cancel = null
                    AppLock.unlock()
                    finish()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) { cancel = null }
            })
        }.onFailure { cancel = null }
    }

    override fun onDestroy() { cancel?.cancel(); cancel = null; super.onDestroy() }

    companion object {
        fun show(ctx: Context) = ctx.startActivity(Intent(ctx, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION))
    }
}
