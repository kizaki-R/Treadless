package com.kizakiworks.treadless.ui

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kizakiworks.stepcore.HealthConnectManager
import com.kizakiworks.treadless.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 「授權 Health Connect」的唯一入口，依系統版本分流。回傳的 lambda 給按鈕呼叫。
 *
 * - **Android 14+**：開 HC 設定頁，**與 1.0.1 行為完全相同**。刻意不走權限請求——
 *   繁中語系下 HC 自己的請求頁會崩，詳見 [HealthConnectManager.openSettings]。
 * - **Android 13 以下**：走權限請求（issue #1）。前提是 manifest 的 rationale action
 *   寫對，見 [HealthConnectManager.settingsListsDeclaredApps]。
 *
 * 1.0.2 曾在這裡跳「暫時切英文」的提示，1.0.3 拿掉：13 以下是 Play 版 HC，繁中請求頁
 * 實測不會崩（Android 13 模擬器，zh-Hant-TW），崩潰只出在 14+ 的系統內建 HC，
 * 而 14+ 根本不走請求流程。
 *
 * 這個函式除了回傳 lambda，也負責畫「沒有回應」彈窗（Dialog 有自己的視窗，放在哪一層都行）。
 * 用彈窗不用 Toast：targetSdk 31+ 的 Toast 在 Android 12 以上最多兩行，會被截斷。
 * [onResult] 只在走請求流程時回呼；設定頁那條路的結果交給各畫面原本的輪詢。
 *
 * 13 以下另有「沒有回應」彈窗（issue #1 回報 1.0.2 按下去毫無動靜）：launch 丟例外，
 * 或按下後 [NO_RESPONSE_MS] 內畫面一直沒離開前景、結果也沒回來，就當作 HC 沒接到請求。
 * 有了它，回報時才分得出「HC 沒打開」跟「HC 打開了但沒授權」。
 */
@Composable
fun rememberHealthConnectAccess(onResult: (granted: Boolean) -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var showNoResponse by remember { mutableStateOf(false) }
    // 每按一次 +1，讓下面的 LaunchedEffect 重新計時；結果回來就清掉 waiting
    var launchCount by remember { mutableStateOf(0) }
    var waiting by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        waiting = false
        val ok = granted.containsAll(HealthConnectManager.REQUIRED_PERMISSIONS)
        Log.i(TAG, "permission result: granted=$granted")
        onResult(ok)
    }

    LaunchedEffect(launchCount) {
        if (launchCount == 0) return@LaunchedEffect
        // HC 有打開的話，我們的畫面會掉出 RESUMED；一直沒掉就是請求沒被接住
        val left = withTimeoutOrNull(NO_RESPONSE_MS) {
            lifecycle.currentStateFlow.first { !it.isAtLeast(Lifecycle.State.RESUMED) }
        }
        if (left == null && waiting) {
            Log.w(TAG, "no response from Health Connect within ${NO_RESPONSE_MS}ms")
            waiting = false
            showNoResponse = true
        }
    }

    if (showNoResponse) {
        AppDialog(
            title = stringResource(R.string.hc_no_response_title),
            onDismiss = { showNoResponse = false },
            buttons = {
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = { showNoResponse = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        ) {
            Text(
                text = stringResource(R.string.hc_no_response_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            )
        }
    }

    return remember(launcher, context) {
        {
            if (HealthConnectManager.settingsListsDeclaredApps()) {
                HealthConnectManager.openSettings(context)
            } else {
                runCatching {
                    waiting = true
                    launcher.launch(HealthConnectManager.ALL_PERMISSIONS)
                    launchCount++
                }.onFailure {
                    Log.w(TAG, "permission request failed to launch", it)
                    waiting = false
                    showNoResponse = true
                }
            }
        }
    }
}

private const val TAG = "HealthConnectAccess"

/** 按下授權後等 HC 畫面出現的上限；一般手機 HC 不到一秒就會蓋上來。 */
private const val NO_RESPONSE_MS = 3_000L
