package com.kizakiworks.treadless.ui

import android.content.res.Resources
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.health.connect.client.PermissionController
import com.kizakiworks.stepcore.HealthConnectManager
import com.kizakiworks.treadless.R

/**
 * 「授權 Health Connect」的唯一入口，依系統版本分流。回傳的 lambda 給按鈕呼叫。
 *
 * - **Android 14+**：開 HC 設定頁，**與 1.0.1 行為完全相同**。刻意不走權限請求——
 *   繁中語系下 HC 自己的請求頁會崩，詳見 [HealthConnectManager.openSettings]。
 * - **Android 13 以下**：走權限請求。那裡的 HC 只列出請求過權限的 App，開設定頁
 *   會找不到 Treadless（issue #1）。
 *
 * 13 以下請求沒成功、而且系統語言是中文時，跳一個彈窗教使用者暫時切英文。
 * HC 頁面崩掉跟使用者按取消，App 端拿到的結果一模一樣分不出來，所以彈窗用條件句寫。
 * 用彈窗不用 Toast：targetSdk 31+ 的 Toast 在 Android 12 以上最多兩行，說明會被截斷，
 * 而回報 issue #1 的正是 Android 12。
 *
 * 這個函式除了回傳 lambda，也負責畫那個彈窗（Dialog 有自己的視窗，放在哪一層都行）。
 * [onResult] 只在走請求流程時回呼；設定頁那條路的結果交給各畫面原本的輪詢。
 */
@Composable
fun rememberHealthConnectAccess(onResult: (granted: Boolean) -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    var showHint by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        val ok = granted.containsAll(HealthConnectManager.REQUIRED_PERMISSIONS)
        if (!ok && systemLanguageIsChinese()) showHint = true
        onResult(ok)
    }

    if (showHint) {
        AppDialog(
            title = stringResource(R.string.hc_grant_hint_title),
            onDismiss = { showHint = false },
            buttons = {
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = { showHint = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        ) {
            Text(
                text = stringResource(R.string.hc_grant_hint_body),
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
                launcher.launch(HealthConnectManager.ALL_PERMISSIONS)
            }
        }
    }
}

/**
 * HC 跟著「系統」語言顯示，不是 Treadless 自己的語言設定——`context` 被
 * AppLocale 包過，讀它會拿到 App 語言，所以要讀系統的 Resources。
 */
private fun systemLanguageIsChinese(): Boolean =
    Resources.getSystem().configuration.locales[0].language == "zh"
