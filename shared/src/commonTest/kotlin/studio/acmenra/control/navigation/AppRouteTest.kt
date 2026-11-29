package studio.acmenra.control.navigation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
