package safe.kernel.flash.ui.screens.toolbox

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Collections
import java.util.Locale

/** 解包输出目录（「解包记录」页面也读取这里） */
internal const val PAYLOAD_OUTPUT_DIR = "/sdcard/ReKernelFlasher/img"

/** 解包日志保存根目录：<root>/<MM>/<DD>-extarct.log */
private const val PAYLOAD_LOG_ROOT = "/sdcard/Downloads/rkf-log"

/** payload-dumper-go -m 输出的两种机器可读格式：列表 `name:sizeKB`、进度 `name:percent` */
private val MACHINE_LINE_RE = Regex("""^([^:\s]+):(\d+)$""")

/** 给 shell 参数加单引号，避免路径中的空格/特殊字符被拆开 */
internal fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

/** 通过 SAF 查询文件的显示名（部分 provider 的 lastPathSegment 不是文件名） */
internal fun queryDisplayName(context: Context, uri: Uri): String? {
    val queried = try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
    return queried ?: uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
}

/** 是否是允许解包的文件（payload.bin 或包含 payload.bin 的 OTA zip） */
internal fun isSupportedPayloadFile(context: Context, uri: Uri): Boolean {
    val name = queryDisplayName(context, uri).orEmpty()
    if (name.endsWith(".bin", ignoreCase = true) || name.endsWith(".zip", ignoreCase = true)) return true
    // 某些 provider 拿不到扩展名，退而看 MIME
    val mime = try { context.contentResolver.getType(uri) } catch (_: Exception) { null }
    return mime == "application/zip" || mime == "application/x-zip-compressed"
}

class PayloadDumperViewModel : ViewModel() {

    data class PartitionInfo(val name: String, val size: String)

    var payloadPath by mutableStateOf("")
    var payloadFilename by mutableStateOf("")
    var partitions = mutableStateListOf<PartitionInfo>()
    var selectedPartitions = mutableStateMapOf<String, Boolean>()
    var searchQuery by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    var isExtracting by mutableStateOf(false)
    var extractComplete by mutableStateOf(false)
    /** null = 进行中，true = 全部成功，false = 失败 */
    var extractSuccess by mutableStateOf<Boolean?>(null)
    var extractOutput = mutableStateListOf<String>()
    var extractError by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)

    // 解包进度：当前分区百分比 + 总进度（已完成分区数 / 已选分区总数）
    var currentPartition by mutableStateOf("")
    var currentPercent by mutableStateOf(0)
    var totalCount by mutableStateOf(0)
    var completedCount by mutableStateOf(0)

    private val partitionPercent = mutableMapOf<String, Int>()
    private val donePartitions = mutableSetOf<String>()

    val outputDir: String
        get() = PAYLOAD_OUTPUT_DIR

    val filteredPartitions: List<PartitionInfo>
        get() = if (searchQuery.isBlank()) partitions.toList()
        else partitions.filter { it.name.contains(searchQuery, ignoreCase = true) }

    val hasSelection: Boolean
        get() = selectedPartitions.values.any { it }

    val selectedNames: String
        get() = selectedPartitions.filter { it.value }.keys.joinToString(", ")

    fun loadPayload(context: Context, uri: Uri) {
        isLoading = true
        partitions.clear()
        selectedPartitions.clear()
        searchQuery = ""
        resetExtractState()
        error = null
        payloadPath = ""
        payloadFilename = ""

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val displayName = queryDisplayName(context, uri)
                val resolvedPath = resolvePath(context, uri)
                val path: String
                if (resolvedPath != null) {
                    path = resolvedPath
                } else {
                    // 无法直接拿到路径（例如 Downloads provider）：复制到应用私有目录再解析
                    val tmpExt = if (displayName?.endsWith(".zip", ignoreCase = true) == true) "zip" else "bin"
                    val tmpFile = File(context.filesDir, "payload_tmp.$tmpExt")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("无法读取所选文件")
                    path = tmpFile.absolutePath
                }
                val displayFilename = displayName ?: File(path).name

                val dumper = File(context.filesDir, "payload-dumper-go")
                // -m -l：每行输出 `分区名:大小(KB)`，zip / payload.bin 按内容自动识别
                val cmd = "${shellQuote(dumper.absolutePath)} -m -l ${shellQuote(path)}"
                val result = Shell.cmd(cmd).exec()

                withContext(Dispatchers.Main) {
                    payloadPath = path
                    payloadFilename = displayFilename
                    if (!result.isSuccess) {
                        val errText = result.err.joinToString("\n").trim().ifEmpty { "退出码 ${result.code}" }
                        isLoading = false
                        error = "解析失败: $errText"
                        return@withContext
                    }

                    parsePartitions(result.out).forEach { info ->
                        partitions.add(info)
                        selectedPartitions[info.name] = false
                    }

                    if (partitions.isEmpty()) {
                        error = "未找到任何分区"
                    }
                    isLoading = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoading = false
                    error = "解析失败: ${e.message}"
                }
            }
        }
    }

    /** 解析 `-m -l` 输出；顺带兼容旧版人类可读的 `name (8.4 MB)` 格式 */
    private fun parsePartitions(lines: List<String>): List<PartitionInfo> {
        val machine = mutableListOf<PartitionInfo>()
        val humanText = StringBuilder()
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val match = MACHINE_LINE_RE.matchEntire(line)
            if (match != null) {
                val name = match.groupValues[1].trim()
                val kb = match.groupValues[2].toLongOrNull() ?: 0L
                machine.add(PartitionInfo(name, formatSize(kb)))
            } else {
                humanText.append(line).append('\n')
            }
        }
        if (machine.isNotEmpty()) return machine

        val human = Regex("""([A-Za-z0-9_.\-]+)\s*\(([^)]+)\)""")
        return human.findAll(humanText.toString()).map { m ->
            val size = m.groupValues[2].substringBefore(',').trim()
            PartitionInfo(m.groupValues[1], size)
        }.toList()
    }

    private fun formatSize(kb: Long): String {
        val mb = kb / 1024.0
        return when {
            mb >= 1024.0 -> String.format(Locale.US, "%.2f GB", mb / 1024.0)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> "$kb KB"
        }
    }

    fun togglePartition(name: String) {
        selectedPartitions[name] = !(selectedPartitions[name] ?: false)
    }

    fun selectAll() {
        filteredPartitions.forEach { selectedPartitions[it.name] = true }
    }

    fun deselectAll() {
        selectedPartitions.keys.forEach { selectedPartitions[it] = false }
    }

    fun clearImgFolder() {
        viewModelScope.launch(Dispatchers.IO) {
            clearImgFolderSync()
        }
    }

    fun startExtraction(context: Context) {
        if (isExtracting) return
        val selected = selectedPartitions.filter { it.value }.keys.toList()
        if (selected.isEmpty()) return

        isExtracting = true
        extractComplete = false
        extractSuccess = null
        extractError = null
        extractOutput.clear()
        currentPartition = ""
        currentPercent = 0
        totalCount = selected.size
        completedCount = 0
        partitionPercent.clear()
        donePartitions.clear()

        val dumper = File(context.filesDir, "payload-dumper-go")
        val partsArg = selected.joinToString(",")
        // -m：stdout 每行输出 `分区名:百分比`，用于实时进度；stderr 留给错误信息
        val cmd = "${shellQuote(dumper.absolutePath)} -m -p ${shellQuote(partsArg)} " +
            "-o ${shellQuote(PAYLOAD_OUTPUT_DIR)} ${shellQuote(payloadPath)}"

        viewModelScope.launch(Dispatchers.IO) {
            try {
                clearImgFolderSync()

                val process = ProcessBuilder("su", "-c", cmd)
                    .redirectErrorStream(false)
                    .start()

                val errLines = Collections.synchronizedList(mutableListOf<String>())
                val errReader = Thread {
                    try {
                        process.errorStream.bufferedReader().useLines { lines ->
                            lines.forEach { errLines.add(it) }
                        }
                    } catch (_: Exception) {
                    }
                }.apply {
                    isDaemon = true
                    start()
                }

                val selectedSet = selected.toSet()
                process.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line -> handleProgressLine(line, selectedSet) }
                }
                val exitCode = process.waitFor()
                errReader.join(2000)

                withContext(Dispatchers.Main) {
                    finishExtraction(exitCode, errLines.toList(), selected)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    val reason = e.message ?: e.javaClass.simpleName
                    failExtraction(reason)
                }
            }
        }
    }

    private suspend fun handleProgressLine(raw: String, selected: Set<String>) {
        val line = raw.trim()
        val match = MACHINE_LINE_RE.matchEntire(line) ?: return
        val name = match.groupValues[1].trim()
        val percent = match.groupValues[2].toIntOrNull()?.coerceIn(0, 100) ?: return
        if (selected.isNotEmpty() && name !in selected) return

        withContext(Dispatchers.Main) {
            val last = partitionPercent[name] ?: -1
            if (percent <= last) return@withContext
            partitionPercent[name] = percent
            currentPartition = name
            currentPercent = percent
            if (percent >= 100 && donePartitions.add(name)) {
                completedCount = donePartitions.size
                extractOutput.add("$name extarct ...OK")
            }
        }
    }

    private fun finishExtraction(exitCode: Int, errLines: List<String>, selected: List<String>) {
        val allOk = exitCode == 0 && donePartitions.containsAll(selected)
        if (allOk) {
            isExtracting = false
            extractComplete = true
            extractSuccess = true
            currentPercent = 100
            completedCount = selected.size
            extractOutput.add("解包完成")
            return
        }

        val detail = errLines.joinToString("\n").trim()
        val reason = when {
            detail.isNotEmpty() -> detail
            exitCode != 0 -> "退出码 $exitCode"
            else -> "仅完成 ${donePartitions.size}/${selected.size} 个分区"
        }
        failExtraction(reason)
    }

    private fun failExtraction(reason: String) {
        isExtracting = false
        extractComplete = true
        extractSuccess = false
        extractError = reason
        extractOutput.add("Extarct Failed: $reason")
    }

    /** 重置解包相关状态（重新选择 payload 时调用） */
    private fun resetExtractState() {
        isExtracting = false
        extractComplete = false
        extractSuccess = null
        extractError = null
        extractOutput.clear()
        currentPartition = ""
        currentPercent = 0
        totalCount = 0
        completedCount = 0
        partitionPercent.clear()
        donePartitions.clear()
    }

    /**
     * 保存日志到 /sdcard/Downloads/rkf-log/<MM>/<DD>-extarct.log
     * 回调参数为保存成功后的文件绝对路径，失败为 null。
     */
    fun saveLog(onSaved: (String?) -> Unit) {
        val content = extractOutput.joinToString("\n") + "\n"
        viewModelScope.launch(Dispatchers.IO) {
            val now = Calendar.getInstance()
            val mm = String.format(Locale.US, "%02d", now.get(Calendar.MONTH) + 1)
            val dd = String.format(Locale.US, "%02d", now.get(Calendar.DAY_OF_MONTH))
            val dir = File(PAYLOAD_LOG_ROOT, mm)
            val file = File(dir, "$dd-extarct.log")

            var saved = false
            try {
                if (!dir.exists()) dir.mkdirs()
                file.writeText(content, Charsets.UTF_8)
                saved = file.exists()
            } catch (_: Exception) {
            }

            if (!saved) {
                // 没有存储权限时退回 root 写入
                try {
                    val p = ProcessBuilder(
                        "su", "-c",
                        "mkdir -p ${shellQuote(dir.absolutePath)} && cat > ${shellQuote(file.absolutePath)}"
                    ).start()
                    p.outputStream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                    saved = p.waitFor() == 0
                    if (saved) {
                        ProcessBuilder("su", "-c", "chmod 644 ${shellQuote(file.absolutePath)}").start().waitFor()
                    }
                } catch (_: Exception) {
                }
            }

            withContext(Dispatchers.Main) {
                onSaved(if (saved) file.absolutePath else null)
            }
        }
    }

    private fun clearImgFolderSync() {
        try {
            Shell.cmd(
                "mkdir -p ${shellQuote(PAYLOAD_OUTPUT_DIR)} && rm -f ${shellQuote(PAYLOAD_OUTPUT_DIR)}/*"
            ).exec()
        } catch (_: Exception) {
        }
    }

    private fun resolvePath(context: Context, uri: Uri): String? {
        return when {
            uri.scheme == "file" -> uri.path
            uri.toString().contains("com.android.externalstorage.documents") -> {
                val docId = uri.lastPathSegment ?: return null
                val colonIdx = docId.indexOf(':')
                if (colonIdx >= 0) {
                    val root = docId.substring(0, colonIdx)
                    val subPath = docId.substring(colonIdx + 1)
                    when {
                        root == "primary" -> "/storage/emulated/0/$subPath"
                        root.isEmpty() -> if (subPath.startsWith("/")) subPath else null
                        else -> "/storage/$root/$subPath"
                    }
                } else null
            }
            else -> {
                if (uri.lastPathSegment?.startsWith("/") == true) {
                    uri.lastPathSegment
                } else try {
                    context.contentResolver.query(uri, arrayOf("_data"), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex("_data")
                            if (idx != -1) cursor.getString(idx) else null
                        } else null
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
}
