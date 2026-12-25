package com.idepstudio.ziocamstamp.feature.update

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioPrimaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSecondaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.core.update.AppUpdateState
import com.idepstudio.ziocamstamp.feature.splash.ZioBrandMark

/**
 * Full-screen, non-dismissible mandatory update gate.
 * Prevents older versions from accessing Camera, Gallery, Studio, or Settings until updated.
 */
@Composable
fun ForceUpdateBlockingScreen(
    state: AppUpdateState.MandatoryUpdate,
    isChecking: Boolean,
    onRetryCheck: () -> Unit
) {
    // Intercept hardware/gesture Back button so the mandatory gate cannot be bypassed
    BackHandler(enabled = true) { /* intentionally blocked */ }

    val context = LocalContext.current
    val missingUrlToast = tr("Link download belum diatur oleh developer.", "Download link is not configured yet.")
    val openFailedToast = tr("Gagal membuka link update.", "Failed to open update link.")

    fun openDownloadUrl(url: String) {
        if (url.isBlank()) {
            Toast.makeText(context, missingUrlToast, Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, openFailedToast, Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZioColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ZioBrandMark(size = 82.dp)

            ZioStatusBadge(
                label = tr("UPDATE WAJIB", "REQUIRED UPDATE"),
                tone = BadgeTone.DANGER,
                showDot = true
            )

            Text(
                text = tr("Pembaruan ZioCamStamp Diperlukan", "ZioCamStamp Update Required"),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                text = tr(
                    "Versi aplikasi yang terpasang di perangkat ini sudah tidak didukung. Silakan perbarui ke versi terbaru untuk melanjutkan penggunaan ZioCamStamp.",
                    "The installed version on this device is no longer supported. Please update to the latest version to continue using ZioCamStamp."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ZioColors.TextSecondary,
                textAlign = TextAlign.Center
            )

            // Version comparison badge row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ZioColors.Surface)
                    .border(1.dp, ZioColors.Border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr("VERSI SAAT INI", "CURRENT VERSION"), style = ZioTextStyles.MonoBadge, color = ZioColors.TextTertiary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "v${state.currentVersionName}",
                        style = ZioTextStyles.MonoData.copy(fontWeight = FontWeight.Bold),
                        color = ZioColors.Danger
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = ZioColors.PrimaryYellow,
                    modifier = Modifier.size(20.dp)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr("VERSI TERBARU", "LATEST VERSION"), style = ZioTextStyles.MonoBadge, color = ZioColors.TextTertiary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "v${state.latestVersionName}",
                        style = ZioTextStyles.MonoData.copy(fontWeight = FontWeight.Bold),
                        color = ZioColors.PrimaryYellow
                    )
                }
            }

            if (state.changelog.isNotBlank()) {
                ZioCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = ZioColors.PrimaryYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("Apa yang Baru", "What's New"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.changelog,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZioColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            ZioPrimaryButton(
                text = tr("Download & Update Sekarang", "Download & Update Now"),
                icon = Icons.Rounded.Download,
                enabled = state.downloadUrl.isNotBlank(),
                onClick = { openDownloadUrl(state.downloadUrl) },
                modifier = Modifier.fillMaxWidth()
            )

            ZioSecondaryButton(
                text = if (isChecking) tr("Memeriksa...", "Checking...") else tr("Cek Ulang Versi", "Recheck Version"),
                icon = Icons.Rounded.Refresh,
                enabled = !isChecking,
                onClick = onRetryCheck,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "IDEP STUDIO · ZioCamStamp",
                style = ZioTextStyles.MonoBadge,
                color = ZioColors.TextTertiary
            )
        }
    }
}

/**
 * Dismissible dialog shown only when a non-mandatory (optional) update is published.
 */
@Composable
fun OptionalUpdateDialog(
    state: AppUpdateState.OptionalUpdate,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZioColors.Surface,
        titleContentColor = Color.White,
        textContentColor = ZioColors.TextSecondary,
        title = {
            Text(
                text = tr("Update Tersedia (v${state.latestVersionName})", "Update Available (v${state.latestVersionName})"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    tr(
                        "Versi baru ZioCamStamp telah tersedia untuk diunduh.",
                        "A new version of ZioCamStamp is available to download."
                    )
                )
                if (state.changelog.isNotBlank()) {
                    Text(
                        text = state.changelog,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (state.downloadUrl.isNotBlank()) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(state.downloadUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                    onDismiss()
                }
            ) {
                Text("Update", color = ZioColors.PrimaryYellow, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Nanti", "Later"), color = ZioColors.TextSecondary)
            }
        }
    )
}
