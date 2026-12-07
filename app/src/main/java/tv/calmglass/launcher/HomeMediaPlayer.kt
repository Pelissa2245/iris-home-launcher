package tv.calmglass.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

internal class IrisMediaNotificationListener : NotificationListenerService()

internal fun hasMediaListenerAccess(context: Context): Boolean {
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
    return enabled.split(':').any { ComponentName.unflattenFromString(it)?.packageName == context.packageName }
}

private data class NowPlaying(
    val packageName: String,
    val appName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val controller: MediaController
)

private fun activeMedia(context: Context): NowPlaying? = runCatching {
    if (!hasMediaListenerAccess(context)) return null
    val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
    val sessions = manager.getActiveSessions(ComponentName(context, IrisMediaNotificationListener::class.java))
    val selected = sessions.firstOrNull { it.playbackState?.state in setOf(
        PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING
    ) } ?: sessions.firstOrNull { it.metadata != null } ?: return null
    val metadata = selected.metadata ?: return null
    val packageName = selected.packageName
    val label = runCatching {
        context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)
    val title = metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)
        ?: label
    val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
    val isPlaying = selected.playbackState?.state == PlaybackState.STATE_PLAYING
    NowPlaying(packageName, label, title, artist, isPlaying, selected)
}.getOrNull()

@Composable
internal fun HomeMediaPlayer(
    enabled: Boolean,
    language: String,
    palette: ThemePalette,
    onOpenAccessSettings: () -> Unit
) {
    if (!enabled) return
    val context = LocalContext.current
    val access = remember { mutableStateOf(hasMediaListenerAccess(context)) }
    var nowPlaying by remember { mutableStateOf<NowPlaying?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            access.value = hasMediaListenerAccess(context)
            nowPlaying = activeMedia(context)
            delay(1_500)
        }
    }
    val item = nowPlaying
    var cardFocused by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(0.38f).height(78.dp).clip(RoundedCornerShape(20.dp))
            .background(if (cardFocused) palette.focusFill else palette.glass)
            .border(if (cardFocused) 2.dp else 1.dp, if (cardFocused) palette.highlight else palette.line, RoundedCornerShape(20.dp))
            .registerDpadAction({ if (!access.value) onOpenAccessSettings() else openMediaApp(context, item) }, "media player")
            .onFocusChanged { cardFocused = it.isFocused }.focusable().clickable {
                if (!access.value) onOpenAccessSettings() else openMediaApp(context, item)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("♫", color = palette.highlight, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        Column(Modifier.weight(1f).clickable {
            if (!access.value) onOpenAccessSettings() else openMediaApp(context, item)
        }) {
            Text(
                item?.title ?: if (access.value) tr(language, "Nothing playing", "Nada reproduzindo") else tr(language, "Enable media access", "Ative o acesso à mídia"),
                color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                when {
                    !access.value -> tr(language, "Open Íris Home Settings to connect", "Abra as Configurações do Íris Home para conectar")
                    item == null -> tr(language, "Media player", "Player de mídia")
                    item.artist.isNotBlank() -> "${item.appName} · ${item.artist}"
                    else -> item.appName
                },
                color = palette.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (item != null) {
            MediaControlButton("⏮", tr(language, "Previous", "Anterior"), palette) { runCatching { item.controller.transportControls.skipToPrevious() } }
            MediaControlButton(if (item.isPlaying) "Ⅱ" else "▶", tr(language, if (item.isPlaying) "Pause" else "Play", if (item.isPlaying) "Pausar" else "Reproduzir"), palette) {
                runCatching { if (item.isPlaying) item.controller.transportControls.pause() else item.controller.transportControls.play() }
            }
            MediaControlButton("⏭", tr(language, "Next", "Próxima"), palette) { runCatching { item.controller.transportControls.skipToNext() } }
        }
    }
}

private fun openMediaApp(context: Context, item: NowPlaying?) {
    if (item == null) return
    runCatching {
        val activity = item.controller.sessionActivity
        if (activity != null) activity.send()
        else context.packageManager.getLaunchIntentForPackage(item.packageName)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}

@Composable
private fun MediaControlButton(symbol: String, label: String, palette: ThemePalette, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.height(42.dp).clip(RoundedCornerShape(12.dp))
            .background(if (focused) palette.focusFill else Color.Transparent)
            .border(if (focused) 1.5.dp else 0.dp, if (focused) palette.highlight else Color.Transparent, RoundedCornerShape(12.dp))
            .registerDpadAction(onClick, label).onFocusChanged { focused = it.isFocused }.focusable().clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) { Text(symbol, color = if (focused) palette.highlight else palette.text, fontSize = 17.sp) }
}
