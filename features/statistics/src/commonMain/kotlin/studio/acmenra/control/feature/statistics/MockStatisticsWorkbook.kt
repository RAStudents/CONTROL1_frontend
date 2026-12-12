package studio.acmenra.control.feature.statistics

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.writeIntLe
import kotlinx.io.writeShortLe

private const val SHEET_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
private const val OFFICE_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
private const val PACKAGE_REL = "http://schemas.openxmlformats.org/package/2006/relationships"
private const val DRAWING = "http://schemas.openxmlformats.org/drawingml/2006"
private const val CONTENT = "application/vnd.openxmlformats-officedocument"

internal fun makeMockWorkbook(data: MockSnapshot): ByteArray {
    val (query, snapshot, primary, comparison) = data
    val summary =
        mutableListOf<List<Any?>>(
            listOf("Демонстрационная статистика", "Основной период", "Сравнение"),
            listOf("Начало", query.primary.period.from, query.comparison.period.from),
            listOf("Конец", query.primary.period.through, query.comparison.period.through),
        )

    fun filter(
        label: String,
        values: (StatisticsSelection) -> Set<String>,
    ) {
        summary +=
            listOf(
                label,
                values(query.primary).sorted().joinToString(", "),
                values(query.comparison).sorted().joinToString(", "),
            )
    }
    filter("Компании", StatisticsSelection::companies)
    filter("Места", StatisticsSelection::places)
    filter("Камеры", StatisticsSelection::cameras)
    filter("Типы", StatisticsSelection::types)
    summary += listOf("Всего событий", snapshot.primary.total, snapshot.comparison.total)
    summary += listOf("Охват", snapshot.primary.coverage.friendlyLabel(), snapshot.comparison.coverage.friendlyLabel())
    summary += listOf("Просмотрено", snapshot.primary.reviewed, snapshot.comparison.reviewed)
    summary += listOf("Ожидает просмотра", snapshot.primary.pending, snapshot.comparison.pending)
    summary += listOf("Сопоставимых дней", snapshot.comparableDays)
    summary +=
        listOf("Событий за сопоставимые дни", snapshot.primary.comparableTotal, snapshot.comparison.comparableTotal)
    snapshot.comparableDelta(query)?.let { (delta, percent) ->
        summary += listOf("Изменение, событий", delta)
        if (percent != null) summary += listOf("Изменение, %", percent)
    }
    if (query.primary.types.isEmpty() && query.comparison.types.isEmpty()) {
        summary += listOf("Безопасность, баллы", snapshot.primary.safety?.points, snapshot.comparison.safety?.points)
        summary += listOf("Качество, баллы", snapshot.primary.quality?.points, snapshot.comparison.quality?.points)
    }

    val primaryHourly = query.primary.period.days == 1
    val comparisonHourly = query.comparison.period.days == 1
    val first = "Основной период" to if (primaryHourly) snapshot.primary.hourly else snapshot.primary.daily
    val second = "Сравнение" to if (comparisonHourly) snapshot.comparison.hourly else snapshot.comparison.daily
    val trends =
        if (primaryHourly == comparisonHourly) {
            listOf(trendSheet("Динамика", primaryHourly, listOf(first, second)))
        } else {
            listOf(
                trendSheet("Динамика", primaryHourly, listOf(first)),
                trendSheet("Динамика сравнения", comparisonHourly, listOf(second)),
            )
        }

    val breakdown =
        buildList {
            add(listOf("Тип события", "Основной период", "Сравнение"))
            val firstTypes =
                snapshot.primary.breakdown[StatisticsGroup.TYPES]
                    .orEmpty()
                    .associateBy { it.id }
            val secondTypes =
                snapshot.comparison.breakdown[StatisticsGroup.TYPES]
                    .orEmpty()
                    .associateBy { it.id }
            for (id in firstTypes.keys + secondTypes.keys) {
                add(
                    listOf(
                        firstTypes[id]?.title ?: secondTypes[id]?.title,
                        firstTypes[id]?.count,
                        secondTypes[id]?.count,
                    ),
                )
            }
        }
    val chartRows = breakdown.size
    val allBreakdowns =
        buildList {
            addAll(breakdown)
            add(emptyList())
            add(listOf("Выборка", "Разрез", "Наименование", "Место или компания", "События", "Код"))
            for ((side, totals) in listOf("Основной период" to snapshot.primary, "Сравнение" to snapshot.comparison)) {
                for ((group, rows) in totals.breakdown) {
                    val label =
                        when (group) {
                            StatisticsGroup.TYPES -> "Типы"
                            StatisticsGroup.PLACES -> "Места"
                            StatisticsGroup.COMBINATIONS -> "Тип и место"
                        }
                    rows.forEach { add(listOf(side, label, it.title, it.note, it.count, it.codes.joinToString(", "))) }
                }
            }
        }

    val events =
        buildList {
            add(
                listOf(
                    "Выборка",
                    "Компания",
                    "ID",
                    "Дата и время",
                    "Место",
                    "Камера",
                    "Тип",
                    "Просмотрено",
                    "Ошибочно",
                ),
            )
            for ((side, selection) in listOf("Основной период" to primary, "Сравнение" to comparison)) {
                selection.events.forEach {
                    val event = it.event
                    add(
                        listOf(
                            side,
                            event.companyId,
                            event.id,
                            event.occurred,
                            it.place.label,
                            it.camera.label,
                            it.type.name,
                            if (it.reviewed) "Да" else "Нет",
                            if (it.erroneous) "Да" else "Нет",
                        ),
                    )
                }
            }
        }

    return workbook(
        listOf(WorkbookSheet("Сводка", summary)) + trends +
            listOf(
                WorkbookSheet(
                    "Разбивка",
                    allBreakdowns,
                    if (chartRows >
                        1
                    ) {
                        Chart("По типам", line = false, chartRows)
                    } else {
                        null
                    },
                ),
                WorkbookSheet("События", events),
            ),
    )
}

private fun trendSheet(
    name: String,
    hourly: Boolean,
    series: List<Pair<String, List<StatisticsPoint>>>,
): WorkbookSheet {
    val names = series.map { it.first }
    val hours = if (hourly) series.map { it.second.hourlyIndex() } else emptyList()
    val hourKeys = hours.flatMap { it.keys }.toSet()
    val axis = if (hourly) hourlyAxis(hourKeys) else emptyList()
    val hasCounts = series.any { (_, points) -> points.any { it.count != null } }
    val steps = if (hourly) axis.size else series.maxOf { it.second.size }
    val rows =
        buildList {
            add(listOf(if (hourly) "Местный час" else "День периода") + names + names.map { "Дата и время · $it" })
            repeat(steps) { index ->
                val hour = axis.getOrNull(index)
                val points =
                    if (hour == null) series.map { it.second.getOrNull(index) } else hours.map { it[hour] }
                val label = hour?.label(StatisticsHour(hour.hour, 2) in hourKeys) ?: (index + 1)
                add(listOf(label) + points.map { it?.count } + points.map { it?.label })
            }
        }
    val chart = if (hasCounts) Chart(name, line = true, rows.size, seriesCount = series.size) else null
    return WorkbookSheet(name, rows, chart)
}

private fun Coverage.friendlyLabel() =
    when (this) {
        Coverage.COMPLETE -> "Полное наблюдение"
        Coverage.PARTIAL -> "Неполное наблюдение"
        Coverage.NOT_OBSERVED -> "Нет данных"
        Coverage.NO_MATCHES -> "Нет событий по фильтрам"
    }

private data class WorkbookSheet(
    val name: String,
    val rows: List<List<Any?>>,
    val chart: Chart? = null,
)

private data class Chart(
    val title: String,
    val line: Boolean,
    val lastRow: Int,
    val seriesCount: Int = 2,
)

private fun workbook(sheets: List<WorkbookSheet>): ByteArray {
    val files = linkedMapOf<String, String>()
    val overrides = mutableListOf<Pair<String, String>>()

    fun part(
        path: String,
        type: String,
        xml: String,
    ) {
        overrides += path to type
        files[path] = xml
    }
    files["_rels/.rels"] = relationships("officeDocument" to "xl/workbook.xml")
    files["xl/_rels/workbook.xml.rels"] =
        relationships(*sheets.indices.map { "worksheet" to "worksheets/sheet${it + 1}.xml" }.toTypedArray())
    val names =
        sheets
            .mapIndexed { index, sheet ->
                """<sheet name="${sheet.name.xml()}" sheetId="${index + 1}" r:id="rId${index + 1}"/>"""
            }.joinToString("")
    part(
        "xl/workbook.xml",
        "spreadsheetml.sheet.main",
        """<workbook xmlns="$SHEET_NS" xmlns:r="$OFFICE_REL"><sheets>$names</sheets></workbook>""",
    )
    sheets.forEachIndexed { index, sheet ->
        val id = index + 1
        part("xl/worksheets/sheet$id.xml", "spreadsheetml.worksheet", sheet.xml())
        if (sheet.chart != null) {
            files["xl/worksheets/_rels/sheet$id.xml.rels"] = relationships("drawing" to "../drawings/drawing$id.xml")
            part("xl/drawings/drawing$id.xml", "drawing", chartDrawing())
            files["xl/drawings/_rels/drawing$id.xml.rels"] = relationships("chart" to "../charts/chart$id.xml")
            part("xl/charts/chart$id.xml", "drawingml.chart", sheet.chart.xml(sheet.name))
        }
    }
    files["[Content_Types].xml"] =
        buildString {
            append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            append(
                """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""",
            )
            append("""<Default Extension="xml" ContentType="application/xml"/>""")
            overrides.forEach { (path, type) ->
                append("""<Override PartName="/$path" ContentType="$CONTENT.$type+xml"/>""")
            }
            append("</Types>")
        }
    return storedZip(files)
}

private fun relationships(vararg relationships: Pair<String, String>) =
    buildString {
        append("""<Relationships xmlns="$PACKAGE_REL">""")
        relationships.forEachIndexed { index, (type, target) ->
            append("""<Relationship Id="rId${index + 1}" Type="$OFFICE_REL/$type" Target="$target"/>""")
        }
        append("</Relationships>")
    }

private fun WorkbookSheet.xml() =
    buildString {
        append("""<worksheet xmlns="$SHEET_NS" xmlns:r="$OFFICE_REL"><sheetData>""")
        rows.forEachIndexed { index, row ->
            val number = index + 1
            append("""<row r="$number">""")
            row.forEachIndexed { col, value ->
                val ref = "${'A' + col}$number"
                when (value) {
                    null -> Unit
                    is Number -> append("""<c r="$ref"><v>$value</v></c>""")
                    else ->
                        append(
                            """<c r="$ref" t="inlineStr"><is><t xml:space="preserve">${value.toString().xml()}</t></is></c>""",
                        )
                }
            }
            append("</row>")
        }
        append("</sheetData>")
        if (chart != null) append("""<drawing r:id="rId1"/>""")
        append("</worksheet>")
    }

private fun chartDrawing() =
    """
    <xdr:wsDr xmlns:xdr="$DRAWING/spreadsheetDrawing" xmlns:a="$DRAWING/main" xmlns:c="$DRAWING/chart" xmlns:r="$OFFICE_REL">
      <xdr:oneCellAnchor>
        <xdr:from><xdr:col>6</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>0</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from>
        <xdr:ext cx="6000000" cy="3200000"/>
        <xdr:graphicFrame macro="">
          <xdr:nvGraphicFramePr><xdr:cNvPr id="1" name="Диаграмма"/><xdr:cNvGraphicFramePr/></xdr:nvGraphicFramePr>
          <xdr:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/></xdr:xfrm>
          <a:graphic><a:graphicData uri="$DRAWING/chart"><c:chart r:id="rId1"/></a:graphicData></a:graphic>
        </xdr:graphicFrame>
        <xdr:clientData/>
      </xdr:oneCellAnchor>
    </xdr:wsDr>
    """.trimIndent()

private fun Chart.xml(sheetName: String): String {
    val chartType = if (line) "lineChart" else "barChart"

    fun reference(
        column: Char,
        start: Int,
        end: Int = start,
    ): String {
        val first = "$$column$$start"
        val last = "$$column$$end"
        return "'$sheetName'!$first${if (end == start) "" else ":$last"}"
    }
    return buildString {
        append("""<c:chartSpace xmlns:c="$DRAWING/chart" xmlns:a="$DRAWING/main"><c:chart>""")
        append(
            """<c:title><c:tx><c:rich><a:bodyPr/><a:lstStyle/><a:p><a:r><a:t>${title.xml()}</a:t></a:r></a:p></c:rich></c:tx></c:title>""",
        )
        append("<c:plotArea><c:$chartType>")
        if (!line) append("""<c:barDir val="col"/>""")
        append("""<c:grouping val="${if (line) "standard" else "clustered"}"/>""")
        for (index in 0 until seriesCount) {
            val column = 'B' + index
            append("""<c:ser><c:idx val="$index"/><c:order val="$index"/>""")
            append("<c:tx><c:strRef><c:f>${reference(column, 1)}</c:f></c:strRef></c:tx>")
            append("<c:cat><c:strRef><c:f>${reference('A', 2, lastRow)}</c:f></c:strRef></c:cat>")
            append("<c:val><c:numRef><c:f>${reference(column, 2, lastRow)}</c:f></c:numRef></c:val></c:ser>")
        }
        append("""<c:axId val="1"/><c:axId val="2"/></c:$chartType>""")
        append(axis("catAx", id = 1, cross = 2, position = "b"))
        append(axis("valAx", id = 2, cross = 1, position = "l"))
        append(
            """</c:plotArea><c:legend><c:legendPos val="b"/></c:legend><c:dispBlanksAs val="gap"/></c:chart></c:chartSpace>""",
        )
    }
}

private fun axis(
    type: String,
    id: Int,
    cross: Int,
    position: String,
) = """<c:$type><c:axId val="$id"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:axPos val="$position"/>
       <c:crossAx val="$cross"/><c:crosses val="autoZero"/></c:$type>"""

private fun String.xml() = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

// The mock uses stored ZIP entries so the same workbook can be generated on Android and Wasm.
private fun storedZip(files: Map<String, String>): ByteArray {
    val payload = Buffer()
    val directory = Buffer()
    files.forEach { (path, contents) ->
        val name = path.encodeToByteArray()
        val data = contents.encodeToByteArray()
        val crc = crc32(data)
        val offset = payload.size.toInt()

        fun Buffer.entryFields() {
            writeShortLe(20)
            writeShortLe(0)
            writeShortLe(0)
            writeShortLe(0)
            writeShortLe(33)
            writeIntLe(crc)
            writeIntLe(data.size)
            writeIntLe(data.size)
            writeShortLe(name.size.toShort())
            writeShortLe(0)
        }

        payload.writeIntLe(0x04034b50)
        payload.entryFields()
        payload.write(name)
        payload.write(data)

        directory.writeIntLe(0x02014b50)
        directory.writeShortLe(20)
        directory.entryFields()
        directory.writeShortLe(0)
        directory.writeShortLe(0)
        directory.writeShortLe(0)
        directory.writeIntLe(0)
        directory.writeIntLe(offset)
        directory.write(name)
    }
    val start = payload.size.toInt()
    val size = directory.size.toInt()
    payload.write(directory, directory.size)
    payload.writeIntLe(0x06054b50)
    payload.writeShortLe(0)
    payload.writeShortLe(0)
    repeat(2) { payload.writeShortLe(files.size.toShort()) }
    payload.writeIntLe(size)
    payload.writeIntLe(start)
    payload.writeShortLe(0)
    return payload.readByteArray()
}

private fun crc32(bytes: ByteArray): Int {
    var crc = -1
    for (byte in bytes) {
        crc = crc xor (byte.toInt() and 255)
        repeat(8) {
            crc = (crc ushr 1) xor (if (crc and 1 != 0) 0xedb88320.toInt() else 0)
        }
    }
    return crc.inv()
}
