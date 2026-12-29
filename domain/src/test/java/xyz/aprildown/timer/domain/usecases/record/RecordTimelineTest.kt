package xyz.aprildown.timer.domain.usecases.record

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import xyz.aprildown.timer.domain.repositories.TimerStampRepository
import java.time.Instant
import java.util.TimeZone

class RecordTimelineTest {

    private val originalZone = TimeZone.getDefault()
    private val repository: TimerStampRepository = mock()
    private val timerIds = listOf(1)

    @Before
    fun setTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
    }

    @After
    fun restoreTimeZone() {
        TimeZone.setDefault(originalZone)
    }

    private fun millis(instant: String) = Instant.parse(instant).toEpochMilli()

    @Test
    fun `daily buckets still start at midnight after a short day`() = runTest {
        val records = GetRecords(StandardTestDispatcher(testScheduler), repository)
        whenever(repository.getRaw(any(), any(), any())).thenReturn(emptyList())
        val sunday = millis("2024-03-10T05:00:00Z")
        val monday = millis("2024-03-11T04:00:00Z")
        val tuesday = millis("2024-03-12T04:00:00Z")

        val result = records.produceTimelineResult(GetRecords.Params(timerIds, sunday, monday))

        assertEquals(GetRecords.TimelineResult.MODE_DAYS, result.mode)
        assertEquals(listOf(sunday, monday), result.events.map { it.timePoint })
        verify(repository).getRaw(timerIds, sunday, monday - 1)
        verify(repository).getRaw(timerIds, monday, tuesday - 1)
    }

    @Test
    fun `a single long day has separate entries for both occurrences of one AM`() = runTest {
        val records = GetRecords(StandardTestDispatcher(testScheduler), repository)
        whenever(repository.getRaw(any(), any(), any())).thenReturn(emptyList())
        val midnight = millis("2024-11-03T04:00:00Z")
        val firstOne = millis("2024-11-03T05:00:00Z")
        val secondOne = millis("2024-11-03T06:00:00Z")
        val two = millis("2024-11-03T07:00:00Z")

        val result = records.produceTimelineResult(GetRecords.Params(timerIds, midnight, midnight))

        assertEquals(GetRecords.TimelineResult.MODE_ONE_DAY, result.mode)
        assertEquals(25, result.events.size)
        assertEquals(firstOne, result.events[1].timePoint)
        assertEquals(secondOne, result.events[2].timePoint)
        verify(repository).getRaw(timerIds, firstOne, secondOne - 1)
        verify(repository).getRaw(timerIds, secondOne, two - 1)
    }
}
