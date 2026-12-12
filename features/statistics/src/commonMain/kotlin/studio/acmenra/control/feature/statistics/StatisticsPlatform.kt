package studio.acmenra.control.feature.statistics

import androidx.compose.runtime.Composable

internal const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

@Composable
internal expect fun rememberWorkbookSaver(): suspend (String, ByteArray) -> Boolean

@Composable
internal expect fun rememberEventIdCopier(): suspend (String) -> Unit
