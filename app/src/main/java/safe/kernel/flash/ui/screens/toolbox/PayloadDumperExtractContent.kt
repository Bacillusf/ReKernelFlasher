package safe.kernel.flash.ui.screens.toolbox

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.serialization.ExperimentalSerializationApi
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSerializationApi::class)
@Composable
fun ColumnScope.PayloadDumperExtractContent(
    navController: NavController
) {
    val context = LocalContext.current
    val viewModel: PayloadDumperViewModel = viewModel(viewModelStoreOwner = context as ComponentActivity)
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        if (!viewModel.isExtracting && !viewModel.extractComplete) {
            viewModel.startExtraction(context)
        }
    }

    // 完成/失败时给一次系统提示
    LaunchedEffect(viewModel.extractComplete, viewModel.extractSuccess) {
        if (viewModel.extractComplete) {
            val ok = viewModel.extractSuccess == true
            Toast.makeText(
                context,
                if (ok) "解包完成" else "解包失败",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // 日志追加时自动滚到底部
    LaunchedEffect(viewModel.extractOutput.size) {
        if (viewModel.extractOutput.isNotEmpty()) {
            listState.animateScrollToItem(viewModel.extractOutput.lastIndex)
        }
    }

    Spacer(Modifier.height(8.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Text(
            "本次解包: ${viewModel.selectedNames}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // 当前解包进度（当前分区的百分比）
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "当前解包进度",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${viewModel.currentPercent}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { viewModel.currentPercent / 100f },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = viewModel.currentPartition.ifEmpty { "-" },
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(Modifier.height(10.dp))

        // 总进度（已完成/总数）
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "总进度",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${viewModel.completedCount}/${viewModel.totalCount}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = {
                if (viewModel.totalCount > 0) {
                    viewModel.completedCount.toFloat() / viewModel.totalCount.toFloat()
                } else 0f
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        // 日志区
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 320.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (viewModel.extractOutput.isEmpty()) {
                    item {
                        Text(
                            text = if (viewModel.isExtracting) "等待输出..." else "暂无日志",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(viewModel.extractOutput) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 状态提示
        when {
            viewModel.isExtracting -> Text(
                text = "正在解包...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            viewModel.extractComplete && viewModel.extractSuccess == true -> Text(
                text = "解包完成",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            viewModel.extractComplete -> Text(
                text = "解包失败",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                enabled = viewModel.extractOutput.isNotEmpty(),
                onClick = {
                    viewModel.saveLog { path ->
                        val msg = if (path != null) "日志已保存: $path" else "保存日志失败"
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                }
            ) {
                Text("保存日志", style = MaterialTheme.typography.titleSmall)
            }

            FilledTonalButton(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                enabled = viewModel.extractComplete,
                onClick = { openOutputDirectory(context, viewModel.outputDir) }
            ) {
                Text("打开目录", style = MaterialTheme.typography.titleSmall)
            }
        }

        if (viewModel.extractComplete) {
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                onClick = {
                    navController.navigate("main") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(Modifier.padding(4.dp))
                Text("返回", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** 拉起系统文件管理器并定位到指定目录（/sdcard/... 或 /storage/emulated/0/...） */
private fun openOutputDirectory(context: Context, path: String) {
    val relative = path
        .removePrefix("/storage/emulated/0/")
        .removePrefix("/sdcard/")
        .trimStart('/')
    val dirUri = DocumentsContract.buildDocumentUri(
        "com.android.externalstorage.documents",
        "primary:$relative"
    )

    // 首选：DocumentsUI 直接打开目录
    val viewDir = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(dirUri, DocumentsContract.Document.MIME_TYPE_DIR)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(viewDir)
        return
    } catch (_: ActivityNotFoundException) {
    } catch (_: Exception) {
    }

    // 次选：部分文件管理器支持的 folder 类型
    val folderIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(Uri.fromFile(File(path)), "resource/folder")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(folderIntent)
        return
    } catch (_: ActivityNotFoundException) {
    } catch (_: Exception) {
    }

    // 兜底：打开系统文件选择器并定位到该目录
    val openDoc = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
        putExtra(DocumentsContract.EXTRA_INITIAL_URI, dirUri)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(openDoc)
        return
    } catch (_: ActivityNotFoundException) {
    } catch (_: Exception) {
    }

    Toast.makeText(context, "无法打开目录: $path", Toast.LENGTH_LONG).show()
}
