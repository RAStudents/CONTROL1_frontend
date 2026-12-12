@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package studio.acmenra.control.feature.statistics

import androidx.compose.runtime.Composable
import io.ktor.util.toJsArray
import kotlinx.coroutines.await

@JsFun(
    """(name, mime, bytes) => {
        let href, link;
        try {
            href = URL.createObjectURL(new Blob([bytes], {type: mime}));
            link = document.createElement('a');
            link.href = href;
            link.download = name;
            document.body.appendChild(link);
            link.click();
            return true;
        } catch (e) {
            return false;
        } finally {
            if (link) link.remove();
            if (href) setTimeout(() => URL.revokeObjectURL(href), 1500);
        }
    }""",
)
private external fun saveWorkbook(
    name: String,
    mime: String,
    bytes: JsAny,
): Boolean

@JsFun("(value) => navigator.clipboard.writeText(value)")
private external fun copyEventId(value: String): kotlin.js.Promise<JsAny?>

@Composable
internal actual fun rememberWorkbookSaver(): suspend (String, ByteArray) -> Boolean =
    { name, bytes -> saveWorkbook(name, XLSX_MIME, bytes.toJsArray()) }

@Composable
internal actual fun rememberEventIdCopier(): suspend (String) -> Unit =
    { id ->
        copyEventId(id).await()
    }
