package tv.calmglass.launcher

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

internal enum class ResourceWidgetType(val id: String, val english: String, val portuguese: String) {
    CPU("cpu", "CPU", "CPU"),
    MEMORY("memory", "Memory", "Memória"),
    STORAGE("storage", "Storage", "Armazenamento");

    companion object {
        fun fromId(id: String): ResourceWidgetType? = entries.firstOrNull { it.id == id }
    }
}

private data class ResourceSample(
    val cpuPercent: Int,
    val memoryUsed: Long,
    val memoryTotal: Long,
    val storageUsed: Long,
    val storageTotal: Long
)

private data class CpuCounters(val total: Long, val idle: Long)

private fun readCpuCounters(): CpuCounters? = runCatching {
    val values = File("/proc/stat").useLines { lines ->
        lines.first().trim().split(Regex("\\s+")).drop(1).map(String::toLong)
    }
    CpuCounters(total = values.sum(), idle = (values.getOrNull(3) ?: 0L) + (values.getOrNull(4) ?: 0L))
}.getOrNull()

private fun readResourceSample(context: Context, previousCpu: CpuCounters?): Pair<ResourceSample, CpuCounters?> {
    val cpu = readCpuCounters()
    val cpuPercent = if (cpu != null && previousCpu != null) {
        val elapsed = cpu.total - previousCpu.total
        val busy = elapsed - (cpu.idle - previousCpu.idle)
        if (elapsed > 0) (busy * 100L / elapsed).toInt().coerceIn(0, 100) else 0
    } else 0

    val memoryInfo = ActivityManager.MemoryInfo()
    (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.getMemoryInfo(memoryInfo)
    val memoryTotal = memoryInfo.totalMem.coerceAtLeast(0L)
    val memoryUsed = (memoryTotal - memoryInfo.availMem).coerceIn(0L, memoryTotal)

    val dataStats = StatFs(Environment.getDataDirectory().absolutePath)
    val storageTotal = dataStats.totalBytes.coerceAtLeast(0L)
    val storageAvailable = dataStats.availableBytes.coerceIn(0L, storageTotal)
    return ResourceSample(cpuPercent, memoryUsed, memoryTotal, storageTotal - storageAvailable, storageTotal) to cpu
}

private fun formatBytes(bytes: Long): String {
    val gib = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f GB", gib)
}

@Composable
internal fun HomeResourceWidgets(
    types: List<ResourceWidgetType>,
    language: String,
    modifier: Modifier = Modifier,
    surface: Color,
    line: Color,
    text: Color,
    muted: Color,
    highlight: Color
) {
    if (types.isEmpty()) return
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var sample by remember { mutableStateOf<ResourceSample?>(null) }
    LaunchedEffect(types) {
        var previousCpu: CpuCounters? = null
        while (true) {
            val result = withContext(Dispatchers.IO) { readResourceSample(context, previousCpu) }
            sample = result.first
            previousCpu = result.second
            delay(3_000)
        }
    }

    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        types.forEach { type ->
            val data = sample
            val value: String
            val detail: String
            when (type) {
                ResourceWidgetType.CPU -> {
                    value = data?.let { "${it.cpuPercent}%" } ?: "—"
                    detail = if (language == "pt") "uso do processador" else "processor load"
                }
                ResourceWidgetType.MEMORY -> {
                    value = data?.let { "${it.memoryUsed * 100L / it.memoryTotal.coerceAtLeast(1L)}%" } ?: "—"
                    detail = data?.let { "${formatBytes(it.memoryUsed)} / ${formatBytes(it.memoryTotal)}" }
                        ?: if (language == "pt") "memória em uso" else "memory in use"
                }
                ResourceWidgetType.STORAGE -> {
                    value = data?.let { "${it.storageUsed * 100L / it.storageTotal.coerceAtLeast(1L)}%" } ?: "—"
                    detail = data?.let { "${formatBytes(it.storageUsed)} / ${formatBytes(it.storageTotal)}" }
                        ?: if (language == "pt") "armazenamento usado" else "storage used"
                }
            }
            Column(
                Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(18.dp))
                    .background(surface).border(1.dp, line, RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(if (language == "pt") type.portuguese else type.english, color = muted, fontSize = 12.sp)
                Spacer(Modifier.height(1.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(value, color = highlight, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(detail, color = text, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}
