package org.umn.utsmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.utsmap.data.dummy.DummyData
import org.umn.utsmap.location.LocationHelper
import org.umn.utsmap.location.UserCoordinates
import org.umn.utsmap.ui.screen.search.SearchFilterState
import org.umn.utsmap.ui.screen.search.filterAndSortKos

class LocationDistanceTest {
    @Test
    fun calculateDistanceMeters_returnsZeroForIdenticalCoordinates() {
        val distance = LocationHelper.calculateDistanceMeters(-7.7638, 110.3777, -7.7638, 110.3777)
        assertEquals(0, distance)
    }

    @Test
    fun calculateDistanceMeters_computesExpectedSlemanDistance() {
        val meters = LocationHelper.calculateDistanceMeters(-7.7638, 110.3777, -7.7729, 110.3842)
        assertTrue(meters in 1100..1400)
    }

    @Test
    fun formatDistanceLabel_formatsMetersAndKilometersCleanly() {
        assertEquals("850 m", LocationHelper.formatDistanceLabel(850))
        assertEquals("1,2 km", LocationHelper.formatDistanceLabel(1200))
    }

    @Test
    fun filterAndSortKos_sortsNearestFirstUsingUserCoordinates() {
        val nearKosMelati = UserCoordinates(latitude = -7.7568, longitude = 110.3750)
        val sorted = filterAndSortKos(
            allKos = DummyData.kosList,
            query = "",
            filter = SearchFilterState(sortByNearest = true),
            userCoordinates = nearKosMelati
        )
        assertEquals(3, sorted.first().id)
        assertEquals(4, sorted.last().id)
    }

    @Test
    fun dummyKos_allHaveDistinctValidCoordinates() {
        val coords = DummyData.kosList.map { it.latitude to it.longitude }
        assertEquals(4, coords.size)
        assertEquals(4, coords.toSet().size)
        coords.forEach { (lat, lng) ->
            assertTrue(lat in -11.0..6.0)
            assertTrue(lng in 95.0..141.0)
        }
    }
}
