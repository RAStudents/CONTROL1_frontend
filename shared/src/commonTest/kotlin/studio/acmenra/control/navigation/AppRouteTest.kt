package studio.acmenra.control.navigation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppRouteTest {
    @Test
    fun loginRouteHasExpectedSerialName() {
        assertEquals("login", LoginRoute.serializer().descriptor.serialName)
    }

    @Test
    fun eventsRouteHasExpectedSerialName() {
        assertEquals("events", EventsRoute.serializer().descriptor.serialName)
    }

    @Test
    fun companiesDashboardRouteHasExpectedSerialName() {
        assertEquals("companies_dashboard", CompaniesDashboardRoute.serializer().descriptor.serialName)
    }

    @Test
    fun testLoginRouteSerializationRoundTrip() {
        val json = Json.encodeToString(LoginRoute)
        assertEquals("{}", json)
        val decoded = Json.decodeFromString<LoginRoute>(json)
        assertEquals(LoginRoute, decoded)
    }

    @Test
    fun testEventsRouteSerializationRoundTripDefault() {
        val json = Json.encodeToString(EventsRoute())
        assertEquals("{}", json)
        val decoded = Json.decodeFromString<EventsRoute>(json)
        assertEquals(EventsRoute(), decoded)
        assertEquals(null, decoded.companyId)
    }

    @Test
    fun testEventsRouteSerializationRoundTripWithCompanyId() {
        val json = Json.encodeToString(EventsRoute(companyId = "company-123"))
        assertEquals("{\"companyId\":\"company-123\"}", json)
        val decoded = Json.decodeFromString<EventsRoute>(json)
        assertEquals("company-123", decoded.companyId)
    }

    @Test
    fun testEventsRouteSerializationRoundTripWithQueryHash() {
        val route = EventsRoute(companyId = "company-123", queryHash = "#events?companyId=company-123")
        val json = Json.encodeToString(route)
        val decoded = Json.decodeFromString<EventsRoute>(json)
        assertEquals(route, decoded)
        assertEquals("#events?companyId=company-123", decoded.queryHash)
    }

    @Test
    fun testCompaniesDashboardRouteSerializationRoundTrip() {
        val json = Json.encodeToString(CompaniesDashboardRoute)
        assertEquals("{}", json)
        val decoded = Json.decodeFromString<CompaniesDashboardRoute>(json)
        assertEquals(CompaniesDashboardRoute, decoded)
    }

    @Test
    fun devicesRouteHasExpectedSerialNameAndRoundTrip() {
        assertEquals("devices", DevicesRoute.serializer().descriptor.serialName)
        val route = DevicesRoute(companyId = "company-123", healthFilter = "ERROR")
        val json = Json.encodeToString(route)
        val decoded = Json.decodeFromString<DevicesRoute>(json)
        assertEquals(route, decoded)
    }

    @Test
    fun devicesQueryRouteCodecParsesAndEncodesHashes() {
        assertEquals(
            "comp-1" to "ERROR",
            DevicesQueryRouteCodec.decodeHash("#devices?companyId=comp-1&healthFilter=ERROR"),
        )
        assertEquals(
            "comp-2" to null,
            DevicesQueryRouteCodec.decodeHash("#devices/comp-2"),
        )
        assertEquals(
            "#devices?companyId=comp-1&healthFilter=ERROR",
            DevicesQueryRouteCodec.encodeHash("comp-1", "ERROR"),
        )
    }

    @Test
    fun usersRoutesAndCodecRoundTripAndEncodeDecode() {
        assertEquals("company_users", CompanyUsersRoute.serializer().descriptor.serialName)
        assertEquals("global_users", GlobalUsersRoute.serializer().descriptor.serialName)

        val companyUsers = CompanyUsersRoute(companyId = "comp-1", userId = "usr-9")
        assertEquals(
            companyUsers,
            Json.decodeFromString<CompanyUsersRoute>(Json.encodeToString(companyUsers)),
        )

        val globalUsers = GlobalUsersRoute(userId = "usr-42")
        assertEquals(
            globalUsers,
            Json.decodeFromString<GlobalUsersRoute>(Json.encodeToString(globalUsers)),
        )

        assertEquals(
            "comp-1" to "usr-9",
            UsersQueryRouteCodec.decodeCompanyUsersHash("#company-users?companyId=comp-1&userId=usr-9"),
        )
        assertEquals(
            "comp-2" to null,
            UsersQueryRouteCodec.decodeCompanyUsersHash("#company_users/comp-2"),
        )
        assertEquals(
            "#company-users?companyId=comp-1&userId=usr-9",
            UsersQueryRouteCodec.encodeCompanyUsersHash("comp-1", "usr-9"),
        )

        assertEquals(
            "usr-42",
            UsersQueryRouteCodec.decodeGlobalUsersHash("#global-users?userId=usr-42"),
        )
        assertEquals(
            "#global-users?userId=usr-42",
            UsersQueryRouteCodec.encodeGlobalUsersHash("usr-42"),
        )
        assertEquals(
            "#global-users",
            UsersQueryRouteCodec.encodeGlobalUsersHash(null),
        )
    }

    @Test
    fun companyEntryAndDashboardHashesResolveProperly() {
        assertEquals("company_entry", CompanyEntryRoute.serializer().descriptor.serialName)
        val entry = CompanyEntryRoute(companyId = "comp-7")
        assertEquals(
            entry,
            Json.decodeFromString<CompanyEntryRoute>(Json.encodeToString(entry)),
        )

        assertTrue(isCompaniesDashboardHash("#companies"))
        assertTrue(isCompaniesDashboardHash("companies"))
        assertTrue(isCompaniesDashboardHash("#companies-dashboard"))
        assertTrue(isCompaniesDashboardHash("#companies_dashboard"))
        assertFalse(isCompaniesDashboardHash("#company-users?companyId=c1"))
        assertFalse(isCompaniesDashboardHash(null))

        assertEquals(CompaniesDashboardRoute, resolveAuthenticatedRouteFromHash("#companies"))
        assertEquals(CompaniesDashboardRoute, resolveAuthenticatedRouteFromHash("#companies-dashboard"))
        assertEquals(CompaniesDashboardRoute, resolveAuthenticatedRouteFromHash("#companies_dashboard"))
        assertEquals(CompanyEntryRoute(), resolveAuthenticatedRouteFromHash(null))
        assertEquals(CompanyEntryRoute(), resolveAuthenticatedRouteFromHash("#login"))
    }
}
