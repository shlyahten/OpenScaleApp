package com.openscaleapp.data.local

import com.openscaleapp.domain.model.BmiCategory
import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.MetricStatus
import com.openscaleapp.domain.model.WeighInRecord
import com.openscaleapp.domain.model.WeightUnit
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BodyCompositionDto(
    val bmi: Float = 0f,
    val bmiCategory: String = BmiCategory.NORMAL.name,
    val bmiStatus: String = MetricStatus.HEALTHY.name,
    val bodyFatRate: Float? = null,
    val bodyFatStatus: String? = null,
    val fatMassKg: Float? = null,
    val fatMassStatus: String? = null,
    val skeletalMuscleRate: Float? = null,
    val skeletalMuscleKg: Float? = null,
    val skeletalMuscleStatus: String? = null,
    val muscleRate: Float? = null,
    val muscleMassKg: Float? = null,
    val muscleStatus: String? = null,
    val waterRate: Float? = null,
    val waterMassKg: Float? = null,
    val waterStatus: String? = null,
    val visceralFat: Float? = null,
    val visceralFatStatus: String? = null,
    val boneMassKg: Float? = null,
    val boneMassStatus: String? = null,
    val bmrKcal: Float? = null,
    val bmrStatus: String? = null,
    val proteinRate: Float? = null,
    val proteinStatus: String? = null,
    val obesityDegree: Float? = null,
    val obesityDegreeStatus: String? = null,
    val bodyAge: Int? = null,
    val leanMassKg: Float? = null
)

@Serializable
data class WeighInRecordDto(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = 0L,
    val weightKg: Float = 0f,
    val displayWeight: Float = weightKg,
    val unit: String = WeightUnit.KG.name,
    val impedanceOhm: Float = 0f,
    val deviceType: String = DeviceType.BODY_FAT_SCALE.name,
    val macAddress: String = "",
    val bodyComposition: BodyCompositionDto = BodyCompositionDto()
)

fun BodyComposition.toDto(): BodyCompositionDto = BodyCompositionDto(
    bmi = bmi,
    bmiCategory = bmiCategory.name,
    bmiStatus = bmiStatus.name,
    bodyFatRate = bodyFatRate,
    bodyFatStatus = bodyFatStatus?.name,
    fatMassKg = fatMassKg,
    fatMassStatus = fatMassStatus?.name,
    skeletalMuscleRate = skeletalMuscleRate,
    skeletalMuscleKg = skeletalMuscleKg,
    skeletalMuscleStatus = skeletalMuscleStatus?.name,
    muscleRate = muscleRate,
    muscleMassKg = muscleMassKg,
    muscleStatus = muscleStatus?.name,
    waterRate = waterRate,
    waterMassKg = waterMassKg,
    waterStatus = waterStatus?.name,
    visceralFat = visceralFat,
    visceralFatStatus = visceralFatStatus?.name,
    boneMassKg = boneMassKg,
    boneMassStatus = boneMassStatus?.name,
    bmrKcal = bmrKcal,
    bmrStatus = bmrStatus?.name,
    proteinRate = proteinRate,
    proteinStatus = proteinStatus?.name,
    obesityDegree = obesityDegree,
    obesityDegreeStatus = obesityDegreeStatus?.name,
    bodyAge = bodyAge,
    leanMassKg = leanMassKg
)

fun BodyCompositionDto.toDomain(): BodyComposition = BodyComposition(
    bmi = bmi,
    bmiCategory = safeEnumValueOf(bmiCategory, BmiCategory.NORMAL),
    bmiStatus = safeEnumValueOf(bmiStatus, MetricStatus.HEALTHY),
    bodyFatRate = bodyFatRate,
    bodyFatStatus = bodyFatStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    fatMassKg = fatMassKg,
    fatMassStatus = fatMassStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    skeletalMuscleRate = skeletalMuscleRate,
    skeletalMuscleKg = skeletalMuscleKg,
    skeletalMuscleStatus = skeletalMuscleStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    muscleRate = muscleRate,
    muscleMassKg = muscleMassKg,
    muscleStatus = muscleStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    waterRate = waterRate,
    waterMassKg = waterMassKg,
    waterStatus = waterStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    visceralFat = visceralFat,
    visceralFatStatus = visceralFatStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    boneMassKg = boneMassKg,
    boneMassStatus = boneMassStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    bmrKcal = bmrKcal,
    bmrStatus = bmrStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    proteinRate = proteinRate,
    proteinStatus = proteinStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    obesityDegree = obesityDegree,
    obesityDegreeStatus = obesityDegreeStatus?.let { safeEnumValueOfOrNull<MetricStatus>(it) },
    bodyAge = bodyAge,
    leanMassKg = leanMassKg
)

fun WeighInRecord.toDto(): WeighInRecordDto = WeighInRecordDto(
    id = id,
    timestampMs = timestampMs,
    weightKg = weightKg,
    displayWeight = displayWeight,
    unit = unit.name,
    impedanceOhm = impedanceOhm,
    deviceType = deviceType.name,
    macAddress = macAddress,
    bodyComposition = bodyComposition.toDto()
)

fun WeighInRecordDto.toDomain(): WeighInRecord = WeighInRecord(
    id = id,
    timestampMs = timestampMs,
    weightKg = weightKg,
    displayWeight = displayWeight,
    unit = safeEnumValueOf(unit, WeightUnit.KG),
    impedanceOhm = impedanceOhm,
    deviceType = safeEnumValueOf(deviceType, DeviceType.BODY_FAT_SCALE),
    macAddress = macAddress,
    bodyComposition = bodyComposition.toDomain()
)

private inline fun <reified T : Enum<T>> safeEnumValueOf(name: String, fallback: T): T =
    runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)

private inline fun <reified T : Enum<T>> safeEnumValueOfOrNull(name: String): T? =
    runCatching { enumValueOf<T>(name) }.getOrNull()

object WeighInRecordJsonSerializer {
    val defaultJson: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    fun encodeList(records: List<WeighInRecord>, json: Json = defaultJson): String {
        return json.encodeToString(records.map { it.toDto() })
    }

    fun decodeList(rawJson: String, json: Json = defaultJson): List<WeighInRecord> {
        return json.decodeFromString<List<WeighInRecordDto>>(rawJson)
            .map { it.toDomain() }
            .sortedByDescending { it.timestampMs }
    }
}
