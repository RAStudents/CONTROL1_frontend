package studio.acmenra.control.feature.devices.domain.model

data class LocationWithDevices(
    val location: DeviceLocation,
    val devices: List<DeviceItem>,
    val totalDeviceCount: Int,
)

object DevicesListFilterAndSort {
    private val DEVICE_COMPARATOR: Comparator<DeviceItem> =
        compareBy<DeviceItem>(
            { it.status.priority },
            { it.name.lowercase() },
            { it.id },
        )

    fun filterAndSort(
        overview: DevicesOverview,
        query: String,
    ): List<LocationWithDevices> {
        val trimmedQuery = query.trim()
        val devicesByLocation = overview.devices.groupBy { it.locationId }

        return overview.locations
            .mapNotNull { location ->
                val allLocationDevices = devicesByLocation[location.id].orEmpty().sortedWith(DEVICE_COMPARATOR)
                val filteredDevices =
                    if (trimmedQuery.isEmpty()) {
                        allLocationDevices
                    } else if (location.name.contains(trimmedQuery, ignoreCase = true)) {
                        allLocationDevices
                    } else {
                        val matching =
                            allLocationDevices.filter { device ->
                                device.name.contains(trimmedQuery, ignoreCase = true) ||
                                    device.compositeId.contains(trimmedQuery, ignoreCase = true)
                            }
                        if (matching.isEmpty()) return@mapNotNull null
                        matching
                    }

                val priority = locationPriority(allLocationDevices)
                val item =
                    LocationWithDevices(
                        location = location,
                        devices = filteredDevices,
                        totalDeviceCount = allLocationDevices.size,
                    )
                priority to item
            }.sortedWith(
                compareBy<Pair<Int, LocationWithDevices>>(
                    { it.first },
                    {
                        it.second.location.name
                            .lowercase()
                    },
                    { it.second.location.id },
                ),
            ).map { it.second }
    }

    private fun locationPriority(devices: List<DeviceItem>): Int =
        when {
            devices.any { it.status == DeviceStatus.ERROR } -> 0
            devices.any { it.status == DeviceStatus.WARNING } -> 1
            devices.any { it.status == DeviceStatus.UNKNOWN } -> 2
            else -> 3
        }
}
