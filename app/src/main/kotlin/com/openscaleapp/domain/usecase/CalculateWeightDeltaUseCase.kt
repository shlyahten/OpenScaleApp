package com.openscaleapp.domain.usecase

import com.openscaleapp.domain.model.WeighInRecord
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Computes weight delta (in kg) between a record and the chronologically preceding record.
 */
object CalculateWeightDeltaUseCase {
    operator fun invoke(record: WeighInRecord, allRecordsDescending: List<WeighInRecord>): Float? {
        val previous = allRecordsDescending
            .filter { it.id != record.id && it.timestampMs < record.timestampMs }
            .maxByOrNull { it.timestampMs }
            ?: return null
        val diff = (record.weightKg - previous.weightKg).toDouble()
        return BigDecimal(diff).setScale(2, RoundingMode.HALF_UP).toFloat()
    }

    fun calculateDeltaMap(recordsDescending: List<WeighInRecord>): Map<String, Float> {
        val sortedDesc = recordsDescending.sortedByDescending { it.timestampMs }
        val result = mutableMapOf<String, Float>()
        for (i in 0 until sortedDesc.lastIndex) {
            val current = sortedDesc[i]
            val previous = sortedDesc[i + 1]
            val diff = (current.weightKg - previous.weightKg).toDouble()
            result[current.id] = BigDecimal(diff).setScale(2, RoundingMode.HALF_UP).toFloat()
        }
        return result
    }
}
