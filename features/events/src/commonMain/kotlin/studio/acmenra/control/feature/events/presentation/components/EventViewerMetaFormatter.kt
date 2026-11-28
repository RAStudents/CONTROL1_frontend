package studio.acmenra.control.feature.events.presentation.components

import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.month_10_short
import studio.acmenra.control.core.ui.generated.resources.month_11_short
import studio.acmenra.control.core.ui.generated.resources.month_12_short
import studio.acmenra.control.core.ui.generated.resources.month_1_short
import studio.acmenra.control.core.ui.generated.resources.month_2_short
import studio.acmenra.control.core.ui.generated.resources.month_3_short
import studio.acmenra.control.core.ui.generated.resources.month_4_short
import studio.acmenra.control.core.ui.generated.resources.month_5_short
import studio.acmenra.control.core.ui.generated.resources.month_6_short
import studio.acmenra.control.core.ui.generated.resources.month_7_short
import studio.acmenra.control.core.ui.generated.resources.month_8_short
import studio.acmenra.control.core.ui.generated.resources.month_9_short
import studio.acmenra.control.feature.events.presentation.util.EventDateDisplayFormatter
import kotlin.time.Instant

object EventViewerMetaFormatter {
    fun monthShortStringResource(monthNumber: Int): StringResource =
        when (monthNumber) {
            1 -> Res.string.month_1_short
            2 -> Res.string.month_2_short
            3 -> Res.string.month_3_short
            4 -> Res.string.month_4_short
            5 -> Res.string.month_5_short
            6 -> Res.string.month_6_short
            7 -> Res.string.month_7_short
            8 -> Res.string.month_8_short
            9 -> Res.string.month_9_short
            10 -> Res.string.month_10_short
            11 -> Res.string.month_11_short
            12 -> Res.string.month_12_short
            else -> throw IllegalArgumentException("Invalid month number: $monthNumber")
        }

    fun defaultRussianShortMonthName(monthNumber: Int): String =
        when (monthNumber) {
            1 -> "янв."
            2 -> "февр."
            3 -> "мар."
            4 -> "апр."
            5 -> "мая"
            6 -> "июн."
            7 -> "июл."
            8 -> "авг."
            9 -> "сент."
            10 -> "окт."
            11 -> "нояб."
            12 -> "дек."
            else -> ""
        }

    fun formatViewerMetadata(
        occurredAt: Instant,
        businessTimeZone: TimeZone?,
        locationName: String?,
        deviceName: String?,
        monthShortNameProvider: (monthNumber: Int) -> String = ::defaultRussianShortMonthName,
        fallbackTimeZone: TimeZone? = null,
    ): String {
        val effectiveTz =
            EventDateDisplayFormatter.resolveEffectiveTimeZone(
                businessTimeZone = businessTimeZone,
                fallbackTimeZone = fallbackTimeZone,
            )
        val local = occurredAt.toLocalDateTime(effectiveTz)
        val day = local.day
        val monthShort = monthShortNameProvider(local.month.number)
        val year = local.year
        val hour = local.hour.toString().padStart(2, '0')
        val minute = local.minute.toString().padStart(2, '0')
        val mskOffset = EventDateDisplayFormatter.formatMskOffset(occurredAt, effectiveTz)

        val datePart = "$day $monthShort $year, $hour:$minute ($mskOffset)"

        val fragments =
            buildList {
                val loc = locationName?.trim()?.takeIf { it.isNotEmpty() }
                if (loc != null) add(loc)
                val dev = deviceName?.trim()?.takeIf { it.isNotEmpty() }
                if (dev != null) add(dev)
                add(datePart)
            }

        return fragments.joinToString(" • ")
    }
}
