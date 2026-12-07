package tv.calmglass.launcher

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay

private data class NetworkStatus(val ethernet: Boolean, val wifiName: String?, val wifiConnected: Boolean)

private fun permissionsForQuickActions(context: Context): List<String> = buildList {
    if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
        add(Manifest.permission.NEARBY_WIFI_DEVICES)
    } else if (Build.VERSION.SDK_INT < 33 && Build.VERSION.SDK_INT >= 29 &&
        (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)) {
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        add(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    if (Build.VERSION.SDK_INT >= 31 && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
        add(Manifest.permission.BLUETOOTH_CONNECT)
    }
}

@Suppress("DEPRECATION")
private fun networkStatus(context: Context): NetworkStatus {
    val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val active = connectivity?.activeNetwork
    val capabilities = active?.let { connectivity.getNetworkCapabilities(it) }
    val ethernet = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
    val wifiConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    val hasWifiPermission = if (Build.VERSION.SDK_INT >= 33) {
        context.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
    } else if (Build.VERSION.SDK_INT >= 29) {
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    } else true
    val rawSsid = if (wifiConnected && hasWifiPermission) runCatching {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        wifi?.connectionInfo?.ssid
    }.getOrNull() else null
    val name = rawSsid?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
        ?.removePrefix("\"")?.removeSuffix("\"")
    return NetworkStatus(ethernet, name, wifiConnected)
}

@Composable
internal fun HomeQuickActionsButton(
    open: Boolean,
    clock: String,
    language: String,
    palette: ThemePalette,
    focusRequester: FocusRequester,
    onToggle: () -> Unit,
    onClose: () -> Unit,
    onAskPermissions: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("launcher", Context.MODE_PRIVATE) }
    val activity = context as? MainActivity
    var refresh by remember { mutableIntStateOf(0) }
    var hasFocus by remember { mutableStateOf(false) }
    var network by remember { mutableStateOf(NetworkStatus(false, null, false)) }
    var latestBluetoothName by remember { mutableStateOf(prefs.getString("bt_last_device", null)) }
    val wifiRowFocusRequester = remember { FocusRequester() }
    var hadOpenMenu by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refresh++
        onAskPermissions()
    }

    BackHandler(enabled = open, onBack = onClose)

    LaunchedEffect(open) {
        if (open) {
            hadOpenMenu = true
            withFrameNanos { }
            withFrameNanos { }
            runCatching { wifiRowFocusRequester.requestFocus() }
        } else if (hadOpenMenu) {
            hadOpenMenu = false
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }

    DisposableEffect(context, refresh) {
        val canReadBluetooth = Build.VERSION.SDK_INT < 31 ||
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (!canReadBluetooth) return@DisposableEffect onDispose { }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == BluetoothDevice.ACTION_ACL_CONNECTED) {
                    if (Build.VERSION.SDK_INT >= 31 &&
                        (ctx == null || ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)) return
                    val device = runCatching {
                        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        else @Suppress("DEPRECATION") (intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice)
                    }.getOrNull()
                    val name = runCatching { device?.name }.getOrNull()?.takeIf { it.isNotBlank() }
                    if (name != null) {
                        latestBluetoothName = name
                        prefs.edit().putString("bt_last_device", name).apply()
                    }
                }
            }
        }
        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        else @Suppress("DEPRECATION") context.registerReceiver(receiver, filter)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    LaunchedEffect(open, refresh) {
        while (open) {
            network = networkStatus(context)
            delay(2_000)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 30.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(clock, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Box(
                Modifier.size(58.dp).graphicsLayer { scaleX = if (hasFocus) 1.08f else 1f; scaleY = if (hasFocus) 1.08f else 1f }
                    .clip(RoundedCornerShape(19.dp)).background(if (hasFocus) palette.focusFill else palette.glass)
                    .border(if (hasFocus) 2.dp else 1.dp, if (hasFocus) palette.highlight else palette.line, RoundedCornerShape(19.dp))
                    .semantics { contentDescription = tr(language, "Quick actions", "Ações rápidas") }
                    .focusRequester(focusRequester)
                    .registerDpadAction(onToggle, "quick actions")
                    .onFocusChanged { hasFocus = it.isFocused }
                    .focusable()
                    .combinedClickable(onClick = onToggle, onLongClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Text("☷", color = if (hasFocus) palette.highlight else palette.text, fontSize = 26.sp)
            }
        }

        if (open) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(with(androidx.compose.ui.platform.LocalDensity.current) { (-30).dp.roundToPx() }, with(androidx.compose.ui.platform.LocalDensity.current) { 94.dp.roundToPx() }),
                onDismissRequest = onClose,
                properties = PopupProperties(focusable = true)
            ) {
                Column(
                    Modifier.width(350.dp).clip(RoundedCornerShape(24.dp)).background(palette.glass)
                        .border(1.dp, palette.line, RoundedCornerShape(24.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(tr(language, "Quick actions", "Ações rápidas"), color = palette.text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 8.dp, bottom = 2.dp))
                    QuickActionRow(
                        icon = if (network.ethernet) "▰" else "⌁",
                        title = if (network.ethernet) tr(language, "Ethernet", "Ethernet") else "Wi-Fi",
                        subtitle = when {
                            network.ethernet -> "Connected"
                            network.wifiConnected -> network.wifiName ?: tr(language, "Connected · network name unavailable", "Conectado · nome da rede indisponível")
                            else -> tr(language, "Not connected", "Desconectado")
                        },
                        language = language,
                        palette = palette,
                        focusRequester = wifiRowFocusRequester,
                        onClick = {
                            val panel = if (Build.VERSION.SDK_INT >= 29) Intent("android.settings.panel.action.WIFI") else Intent(Settings.ACTION_WIFI_SETTINGS)
                            runCatching { context.startActivity(panel.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        },
                        onLongClick = { openSettings(context, Settings.ACTION_WIFI_SETTINGS) }
                    )
                    QuickActionRow(
                        icon = "ᛒ",
                        title = "Bluetooth",
                        subtitle = latestBluetoothName ?: tr(language, "No recently connected device", "Nenhum dispositivo conectado recentemente"),
                        language = language,
                        palette = palette,
                        onClick = {
                            val enabled = runCatching {
                                val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                                manager?.adapter?.isEnabled == true
                            }.getOrDefault(false)
                            if (!enabled) {
                                runCatching { context.startActivity(Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    .onFailure { openSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
                            } else openSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS)
                        },
                        onLongClick = { openSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
                    )
                    val missing = remember(refresh) { permissionsForQuickActions(context) }
                    if (missing.isNotEmpty()) {
                        Text(
                            tr(language, "Allow nearby-device access to show the Wi-Fi name and latest Bluetooth device.", "Permita acesso a dispositivos próximos para mostrar o nome do Wi-Fi e o último Bluetooth."),
                            color = palette.muted, fontSize = 12.sp, lineHeight = 16.sp,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.iconPlate)
                                .combinedClickable(onClick = { permissionLauncher.launch(missing.toTypedArray()) }, onLongClick = {})
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun openSettings(context: Context, action: String) {
    runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun QuickActionRow(
    icon: String,
    title: String,
    subtitle: String,
    language: String,
    palette: ThemePalette,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val description = "$title, $subtitle"
    val focusModifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
    Row(
        Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(17.dp))
            .background(if (focused) palette.focusFill else palette.iconPlate)
            .border(if (focused) 2.dp else 1.dp, if (focused) palette.highlight else palette.line, RoundedCornerShape(17.dp))
            .then(focusModifier).registerDpadAction(onClick, description, longAction = { onLongClick(); true })
            .onFocusChanged { focused = it.isFocused }.focusable()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(icon, color = if (focused) palette.highlight else palette.text, fontSize = 23.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.size(30.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = palette.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(tr(language, "Hold · Settings", "Segure · Ajustes"), color = palette.muted, fontSize = 10.sp)
    }
}
