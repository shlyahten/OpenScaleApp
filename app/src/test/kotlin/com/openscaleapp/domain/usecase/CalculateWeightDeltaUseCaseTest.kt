package com.openscaleapp.domain.usecase

import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.WeighInRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateWeightDeltaUseCaseTest {

    @Test
    fun invoke_singleRecord_returnsNull() {
        val r1 = record(id = "1", ts = 1000L, weightKg = 76.65f)
        assertNull(CalculateWeightDeltaUseCase(r1, listOf(r1)))
    }

    @Test
    fun invoke_multipleRecords_computesDeltaFromChronologicallyPrevious() {
        val newest = record(id = "3", ts = 3000L, weightKg = 76.20f)
        val middle = record(id = "2", ts = 2000L, weightKg = 76.65f)
        val oldest = record(id = "1", ts = 1000L, weightKg = 76.10f)
        val all = listOf(newest, middle, oldest)

        assertEquals(-0.45f, CalculateWeightDeltaUseCase(newest, all)!!, 0.001f)
        assertEquals(0.55f, CalculateWeightDeltaUseCase(middle, all)!!, 0.001f)
        assertNull(CalculateWeightDeltaUseCase(oldest, all))
    }

    @Test
    fun calculateDeltaMap_returnsExpectedDeltas() {
        val newest = record(id = "3", ts = 3000L, weightKg = 75.50f)
        val middle = record(id = "2", ts = 2000L, weightKg = 76.00f)
        val oldest = record(id = "1", ts = 1000L, weightKg = 76.00f)

        val map = CalculateWeightDeltaUseCase.calculateDeltaMap(listOf(oldest, newest, middle))
        assertEquals(-0.50f, map["3"]!!, 0.001f)
        assertEquals(0.00f, map["2"]!!, 0.001f)
        assertTrue(!map.containsKey("1"))
    }

    private fun record(id: String, ts: Long, weightKg: Float) = WeighInRecord(
        id = id,
        timestampMs = ts,
        weightKg = weightKg,
        bodyComposition = BodyComposition(bmi = 24.0f)
    )
}
