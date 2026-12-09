package studio.acmenra.control.feature.devices.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DevicesListFilterAndSortTest {
    private val locAlpha = DeviceLocation(id = "loc_a", name = "Ангар А")
    private val locBeta = DeviceLocation(id = "loc_b", name = "Склад Б")
    private val locGamma = DeviceLocation(id = "loc_c", name = "Цех В")
    private val locEmpty = DeviceLocation(id = "loc_e", name = "Пустое место")

    @Test
    fun `sorts locations by error then warning then unknown then alphabetical and sorts devices inside`() {
        val locDelta = DeviceLocation(id = "loc_d", name = "Участок Д")
        val overview =
            DevicesOverview(
                locations = listOf(locAlpha, locEmpty, locGamma, locBeta, locDelta),
                devices =
                    listOf(
                        DeviceItem("d1", locAlpha.id, "ext1", "Камера А", DeviceStatus.ONLINE_OK),
                        DeviceItem("d2", locBeta.id, "ext2", "Камера Б1", DeviceStatus.ONLINE_OK),
                        DeviceItem("d3", locBeta.id, "ext3", "Камера Б2", DeviceStatus.UNKNOWN),
                        DeviceItem("d4", locGamma.id, "ext4", "Камера В2", DeviceStatus.ONLINE_OK),
                        DeviceItem("d5", locGamma.id, "ext5", "Камера В1", DeviceStatus.ERROR),
                        DeviceItem("d6", locGamma.id, "ext6", "Камера В0", DeviceStatus.UNKNOWN),
                        DeviceItem("d7", locGamma.id, "ext7", "Камера В3", DeviceStatus.WARNING),
                        DeviceItem("d8", locDelta.id, "ext8", "Камера Д1", DeviceStatus.WARNING),
                    ),
            )

        val result = DevicesListFilterAndSort.filterAndSort(overview, "")

        assertEquals(
            listOf(locGamma.id, locDelta.id, locBeta.id, locAlpha.id, locEmpty.id),
            result.map { it.location.id },
        )
        assertEquals(
            listOf("d5", "d7", "d6", "d4"),
            result.first().devices.map { it.id },
        )
    }

    @Test
    fun `empty query keeps empty locations`() {
        val overview = DevicesOverview(locations = listOf(locEmpty), devices = emptyList())
        val result = DevicesListFilterAndSort.filterAndSort(overview, "   ")
        assertEquals(1, result.size)
        assertEquals(locEmpty.id, result.first().location.id)
    }

    @Test
    fun `matching location name keeps all its devices even if some device also matches`() {
        val locWarehouse = DeviceLocation(id = "loc_w1", name = "Склад 1")
        val cam1 = DeviceItem("d1", locWarehouse.id, "uuid-1", "Склад 1 — Вход", DeviceStatus.ONLINE_OK)
        val cam2 = DeviceItem("d2", locWarehouse.id, "uuid-2", "Ворота", DeviceStatus.ONLINE_OK)
        val overview = DevicesOverview(locations = listOf(locWarehouse, locEmpty), devices = listOf(cam1, cam2))

        val result = DevicesListFilterAndSort.filterAndSort(overview, "склад 1")

        assertEquals(1, result.size)
        assertEquals(listOf("d2", "d1"), result.first().devices.map { it.id })
    }

    @Test
    fun `matching only device name or composite id hides non-matching devices and empty locations`() {
        val cam1 = DeviceItem("d1", locAlpha.id, "abc-123", "Вход", DeviceStatus.ONLINE_OK)
        val cam2 = DeviceItem("d2", locAlpha.id, "def-456", "Выход", DeviceStatus.ONLINE_OK)
        val overview = DevicesOverview(locations = listOf(locAlpha, locEmpty), devices = listOf(cam1, cam2))

        val byComposite = DevicesListFilterAndSort.filterAndSort(overview, "LOC_A:DEF-456")
        assertEquals(1, byComposite.size)
        assertEquals(listOf("d2"), byComposite.first().devices.map { it.id })
    }
}
