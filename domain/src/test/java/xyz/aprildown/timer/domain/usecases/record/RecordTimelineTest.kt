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
}
