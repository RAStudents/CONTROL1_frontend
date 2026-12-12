package studio.acmenra.control.navigation

import studio.acmenra.control.core.access.domain.model.TenantPermission
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class AuditRouteTest {
    @Test
    fun browserHashRestoresCompanyAudit() {
        val companyId = "comp /+&"
        val hash = AuditQueryRouteCodec.encodeHash(companyId)
        assertEquals(companyId, AuditQueryRouteCodec.decodeHash(hash))
        assertEquals(AuditRoute(companyId), resolveAuthenticatedRouteFromHash(hash))
        assertEquals(AuditRoute(null), resolveAuthenticatedRouteFromHash("#audit"))
        assertFalse(AuditQueryRouteCodec.isAuditHash("#auditor"))
        assertNull(AuditQueryRouteCodec.decodeHash("#audit?companyId=null"))
    }

    @Test
    fun auditOnlyOpensByDefaultAndCompanySwitchHonorsPreferenceAndPermission() {
        val audit = TenantPermission.AUDIT_READ
        val events = TenantPermission.EVENTS_READ
        val both = setOf(audit, events)
        assertEquals(AuditRoute("B"), resolveCompanyEntryRoute("B", setOf(audit)))
        assertEquals(AuditRoute("B"), resolveCompanyEntryRoute("B", both, preferAudit = true))
        assertEquals(EventsRoute("B"), resolveCompanyEntryRoute("B", both))
        assertEquals(EventsRoute("B"), resolveCompanyEntryRoute("B", setOf(events), preferAudit = true))
        assertNull(resolveCompanyEntryRoute("B", emptySet(), preferAudit = true))
    }
}
