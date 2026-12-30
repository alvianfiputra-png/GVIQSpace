package com.gviq.space.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.gviq.space.audio.LocalSoundFx
import com.gviq.space.audio.Sfx
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.system.Permissions
import com.gviq.space.ui.common.GviqLogo
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.TextSecondary

private val Good = Color(0xFF69F0AE)

/**
 * Onboarding interaktif penuh (pengganti AlertDialog polos) dengan ceklis status izin live.
 */
@Composable
fun OnboardingOverlay(onFinish: () -> Unit) {
    val s = LocalStrings.current
    val sfx = LocalSoundFx.current
    val context = LocalContext.current

    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    val overlayOk = remember(tick) { Permissions.canDrawOverlays(context) }
    val usageOk = remember(tick) { Permissions.hasUsageAccess(context) }
    val notifOk = remember(tick) { Permissions.hasNotifications(context) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xD9050B16))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        val cardShape = RoundedCornerShape(26.dp)
        Row(
            Modifier
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0E203C), Color(0xFF091426)),
                    ),
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(BlueLight.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f)),
                    ),
                    cardShape,
                )
                .padding(22.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Sisi kiri: branding & CTA
            Column(Modifier.weight(0.42f)) {
                GviqLogo(logoSize = 46.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    s.setupTitle,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 24.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    s.setupBody,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
                Spacer(Modifier.height(18.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(BlueMid, BlueLight)))
                        .clickable {
                            sfx?.play(Sfx.CLICK)
                            onFinish()
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        s.start,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp,
                    )
                }
            }

            // Sisi kanan: daftar izin dengan indikator live
            Column(
                Modifier.weight(0.58f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepRow(
                    title = s.permOverlay,
                    desc = s.permOverlayDesc,
                    granted = overlayOk,
                    actionLabel = s.grant,
                    grantedLabel = s.granted,
                ) {
                    sfx?.play(Sfx.CLICK)
                    Permissions.open(context, Permissions.overlayIntent(context))
                }
                StepRow(
                    title = s.permUsage,
                    desc = s.permUsageDesc,
                    granted = usageOk,
                    actionLabel = s.grant,
                    grantedLabel = s.granted,
                ) {
                    sfx?.play(Sfx.CLICK)
                    Permissions.open(context, Permissions.usageIntent())
                }
                StepRow(
                    title = s.permNotif,
                    desc = s.permNotifDesc,
                    granted = notifOk,
                    actionLabel = s.grant,
                    grantedLabel = s.granted,
                ) {
                    sfx?.play(Sfx.CLICK)
                    if (Build.VERSION.SDK_INT >= 33) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepRow(
    title: String,
    desc: String,
    granted: Boolean,
    actionLabel: String,
    grantedLabel: String,
    onAction: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = if (granted) 0.08f else 0.05f))
            .border(
                1.dp,
                if (granted) Good.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.10f),
                shape,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (granted) Good.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (granted) "✓" else "•",
                color = if (granted) Good else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = TextSecondary, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Text(grantedLabel, color = Good, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        } else {
            Text(
                actionLabel,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BlueMid)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            )
        }
    }
}
