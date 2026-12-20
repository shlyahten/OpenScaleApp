package com.openscaleapp.domain.model

import androidx.compose.runtime.Immutable
import java.util.UUID

@Immutable
data class WeighInRecord(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val weightKg: Float,
    val displayWeight: Float = weightKg,
    val unit: WeightUnit = WeightUnit.KG,
    val impedanceOhm: Float = 0f,
    val deviceType: DeviceType = DeviceType.BODY_FAT_SCALE,
    val macAddress: String = "",
    val bodyComposition: BodyComposition
) {
    fun toScaleMeasurement(): ScaleMeasurement {
        return ScaleMeasurement(
            weightKg = weightKg,
            displayWeight = displayWeight,
            impedanceOhm = impedanceOhm,
            isStabilized = true,
            unit = unit,
            deviceType = deviceType,
            sequenceIndex = 0,
            productId = 0,
            macAddress = macAddress,
            timestampMs = timestampMs
        )
    }
}
