package studio.acmenra.control.feature.events.presentation.platform

import org.koin.core.module.Module
import studio.acmenra.control.feature.events.data.datasource.ExportPayload
import studio.acmenra.control.feature.events.data.datasource.ExportPayloadRegistry
import studio.acmenra.control.feature.events.domain.model.EventsExportDownload

interface ExportFileSaver {
    suspend fun saveExportFile(download: EventsExportDownload): Boolean
}

expect val exportFileSaverModule: Module

@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
suspend fun ExportFileSaver.saveBytes(
    name: String,
    mime: String,
    bytes: ByteArray,
): Boolean {
    val handle =
        kotlin.uuid.Uuid
            .random()
            .toString()
    ExportPayloadRegistry.register(handle, ExportPayload(bytes, mime))
    return try {
        saveExportFile(EventsExportDownload(name, bytes.size.toLong(), handle))
    } finally {
        ExportPayloadRegistry.remove(handle)
    }
}
