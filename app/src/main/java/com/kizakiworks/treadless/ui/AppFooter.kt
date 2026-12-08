package com.kizakiworks.treadless.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kizakiworks.treadless.BuildConfig
import com.kizakiworks.treadless.R

private const val URL_REPO = "https://github.com/kizaki-R/Treadless"
private const val URL_RELEASES = "https://github.com/kizaki-R/Treadless/releases"
private const val URL_AUTHOR = "https://github.com/kizaki-R"

/**
 * 主畫面最下方的三顆藥丸：GitHub、版本號、作者。版型與 PixelGuise 一致（同系列 App 共用）。
 * 一律交給瀏覽器開，本 App 不需要網路權限。
 */
@Composable
internal fun AppFooter() {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FooterPill(
            description = stringResource(R.string.footer_github_desc),
            onClick = { openUrl(context, URL_REPO) },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_github),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
            )
            FooterText("GitHub")
        }
        FooterPill(
            description = stringResource(R.string.footer_releases_desc),
            onClick = { openUrl(context, URL_RELEASES) },
        ) {
            FooterText("v${BuildConfig.VERSION_NAME}", secondary = true)
        }
        FooterPill(
            description = stringResource(R.string.footer_author_desc),
            onClick = { openUrl(context, URL_AUTHOR) },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_author),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            FooterText(stringResource(R.string.footer_author))
        }
    }
}

@Composable
private fun FooterPill(
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .alpha(if (pressed) 0.6f else 1f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                CircleShape,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = description }
            .height(38.dp)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        content()
    }
}

@Composable
private fun FooterText(text: String, secondary: Boolean = false) {
    Text(
        text = text,
        color = if (secondary) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
    )
}

private fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
