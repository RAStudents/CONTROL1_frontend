package studio.acmenra.control.feature.companies.domain.model

import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.ui.time.CalendarDateCodec
import kotlin.time.Instant

enum class CompanyPriorityLevel(
    val rank: Int,
) {
    CRITICAL(0),
    EXPIRED(1),
    WARNING(2),
    UNKNOWN(3),
    EXPIRING_SOON(4),
    NORMAL(5),
    INACTIVE(6),
}

enum class CompanyDashboardStatusFilter {
    ALL,
    CRITICAL,
    WARNING,
    EXPIRING_SOON,
    EXPIRED,
    INACTIVE,
}

data class CompanyCardDisplayState(
    val item: CompanyDashboardItem,
    val priority: CompanyPriorityLevel,
    val isDateExpired: Boolean,
    val isBillingExpired: Boolean,
    val hasBillingAlert: Boolean,
    val isManuallyFrozenNonBilling: Boolean,
    val daysRemaining: Int?,
    val isExpiringSoon: Boolean,
) {
    fun matches(filter: CompanyDashboardStatusFilter): Boolean =
        when (filter) {
            CompanyDashboardStatusFilter.ALL -> true
            CompanyDashboardStatusFilter.CRITICAL -> item.devicesSummary.errorCount > 0
            CompanyDashboardStatusFilter.WARNING ->
                item.devicesSummary.warningCount > 0 || item.devicesSummary.unknownCount > 0
            CompanyDashboardStatusFilter.EXPIRING_SOON -> isExpiringSoon
            CompanyDashboardStatusFilter.EXPIRED -> hasBillingAlert
            CompanyDashboardStatusFilter.INACTIVE -> isManuallyFrozenNonBilling
        }
}

object CompaniesDashboardEngine {
    const val EXPIRING_SOON_DAYS_EXCLUSIVE = 7

    fun evaluate(
        item: CompanyDashboardItem,
        serverTime: Instant,
    ): CompanyCardDisplayState {
        val today = CalendarDateCodec.todayIn(item.businessTimezone, serverTime)
        val isDateExpired = item.expiresAt != null && item.expiresAt < today
        val isBillingExpired = item.isBillingExpired || isDateExpired
        val hasBillingAlert =
            isBillingExpired ||
                (item.status == CompanyStatus.RESTRICTED && item.restriction?.type == RestrictionType.BILLING_DEBT)
        val isManuallyFrozenNonBilling = item.status == CompanyStatus.RESTRICTED && !hasBillingAlert
        val daysRemaining = item.expiresAt?.let { CalendarDateCodec.daysUntil(today, it) }
        val isExpiringSoon = daysRemaining != null && daysRemaining in 0 until EXPIRING_SOON_DAYS_EXCLUSIVE

        val priority =
            when {
                item.devicesSummary.errorCount > 0 -> CompanyPriorityLevel.CRITICAL
                hasBillingAlert -> CompanyPriorityLevel.EXPIRED
                item.devicesSummary.warningCount > 0 -> CompanyPriorityLevel.WARNING
                item.devicesSummary.unknownCount > 0 -> CompanyPriorityLevel.UNKNOWN
                isExpiringSoon -> CompanyPriorityLevel.EXPIRING_SOON
                item.status != CompanyStatus.RESTRICTED -> CompanyPriorityLevel.NORMAL
                else -> CompanyPriorityLevel.INACTIVE
            }

        return CompanyCardDisplayState(
            item = item,
            priority = priority,
            isDateExpired = isDateExpired,
            isBillingExpired = isBillingExpired,
            hasBillingAlert = hasBillingAlert,
            isManuallyFrozenNonBilling = isManuallyFrozenNonBilling,
            daysRemaining = daysRemaining,
            isExpiringSoon = isExpiringSoon,
        )
    }

    fun filterAndSort(
        snapshot: CompaniesDashboardSnapshot,
        query: String,
        filter: CompanyDashboardStatusFilter,
    ): List<CompanyCardDisplayState> {
        val trimmedQuery = query.trim()
        return snapshot.companies
            .asSequence()
            .filter { trimmedQuery.isEmpty() || it.name.contains(trimmedQuery, ignoreCase = true) }
            .map { evaluate(it, snapshot.serverTime) }
            .filter { it.matches(filter) }
            .sortedWith(cardComparator)
            .toList()
    }

    private val cardComparator: Comparator<CompanyCardDisplayState> =
        Comparator { a, b ->
            if (a.priority.rank != b.priority.rank) {
                return@Comparator a.priority.rank - b.priority.rank
            }
            val issueComparison = compareWithinPriority(a, b)
            if (issueComparison != 0) {
                return@Comparator issueComparison
            }
            val aExpiry = a.item.expiresAt?.let(CalendarDateCodec::toUtcEpochMillis) ?: Long.MAX_VALUE
            val bExpiry = b.item.expiresAt?.let(CalendarDateCodec::toUtcEpochMillis) ?: Long.MAX_VALUE
            if (aExpiry != bExpiry) {
                return@Comparator aExpiry.compareTo(bExpiry)
            }
            val aName = a.item.name.lowercase()
            val bName = b.item.name.lowercase()
            val nameCmp = aName.compareTo(bName)
            if (nameCmp != 0) nameCmp else a.item.id.compareTo(b.item.id)
        }

    private fun compareWithinPriority(
        a: CompanyCardDisplayState,
        b: CompanyCardDisplayState,
    ): Int =
        when (a.priority) {
            CompanyPriorityLevel.CRITICAL ->
                compareValuesByDescendingPair(
                    a.item.devicesSummary.errorCount,
                    b.item.devicesSummary.errorCount,
                    a.item.devicesSummary.warningCount,
                    b.item.devicesSummary.warningCount,
                    a.item.devicesSummary.unknownCount,
                    b.item.devicesSummary.unknownCount,
                )

            CompanyPriorityLevel.WARNING ->
                compareValuesByDescendingPair(
                    a.item.devicesSummary.warningCount,
                    b.item.devicesSummary.warningCount,
                    a.item.devicesSummary.unknownCount,
                    b.item.devicesSummary.unknownCount,
                    0,
                    0,
                )

            CompanyPriorityLevel.UNKNOWN -> {
                val aUnknown = a.item.devicesSummary.unknownCount
                val bUnknown = b.item.devicesSummary.unknownCount
                bUnknown.compareTo(aUnknown)
            }

            CompanyPriorityLevel.EXPIRING_SOON ->
                (a.daysRemaining ?: Int.MAX_VALUE).compareTo(b.daysRemaining ?: Int.MAX_VALUE)

            CompanyPriorityLevel.EXPIRED,
            CompanyPriorityLevel.NORMAL,
            CompanyPriorityLevel.INACTIVE,
            -> 0
        }

    private fun compareValuesByDescendingPair(
        a1: Int,
        b1: Int,
        a2: Int,
        b2: Int,
        a3: Int,
        b3: Int,
    ): Int {
        if (b1 != a1) return b1.compareTo(a1)
        if (b2 != a2) return b2.compareTo(a2)
        return b3.compareTo(a3)
    }
}
