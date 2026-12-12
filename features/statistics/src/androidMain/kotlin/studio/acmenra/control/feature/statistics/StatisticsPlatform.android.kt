package studio.acmenra.control.feature.statistics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import studio.acmenra.control.feature.events.presentation.platform.AndroidExportFileSaver
import studio.acmenra.control.feature.events.presentation.platform.saveBytes

@Composable
internal actual fun rememberWorkbookSaver(): suspend (String, ByteArray) -> Boolean {
    val context = LocalContext.current
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        return rememberDocumentWorkbookSaver(context.contentResolver)
    }
    val saver = remember(context) { AndroidExportFileSaver(context) }
    return { name, bytes -> saver.saveBytes(name, XLSX_MIME, bytes) }
}

@Composable
private fun rememberDocumentWorkbookSaver(resolver: ContentResolver): suspend (String, ByteArray) -> Boolean {
    var pending by remember { mutableStateOf<CompletableDeferred<Uri?>?>(null) }
    val contract = remember { ActivityResultContracts.CreateDocument(XLSX_MIME) }
    val launcher =
        rememberLauncherForActivityResult(contract) { uri ->
            pending?.complete(uri)
            pending = null
        }
    return save@{ name, bytes ->
        if (pending != null) return@save false
        val result = CompletableDeferred<Uri?>()
        pending = result
        try {
            launcher.launch(name)
        } catch (_: Exception) {
            pending = null
            return@save false
        }
        val uri =
            try {
                result.await()
            } catch (error: CancellationException) {
                result.cancel()
                throw error
            }
        uri == null || writeWorkbook(resolver, uri, bytes)
    }
}

private suspend fun writeWorkbook(
    resolver: ContentResolver,
    uri: Uri,
    bytes: ByteArray,
): Boolean {
    try {
        return withContext(Dispatchers.IO) {
            val output = checkNotNull(resolver.openOutputStream(uri))
            val chunkSize = 64 * 1024
            output.use { stream ->
                for (offset in bytes.indices step chunkSize) {
                    ensureActive()
                    stream.write(bytes, offset, minOf(chunkSize, bytes.size - offset))
                }
            }
            true
        }
    } catch (error: Exception) {
        withContext(Dispatchers.IO + NonCancellable) {
            runCatching { DocumentsContract.deleteDocument(resolver, uri) }
        }
        if (error is CancellationException) throw error
        return false
    }
}

@Composable
internal actual fun rememberEventIdCopier(): suspend (String) -> Unit {
    val context = LocalContext.current
    return { id ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("ID", id))
    }
}
