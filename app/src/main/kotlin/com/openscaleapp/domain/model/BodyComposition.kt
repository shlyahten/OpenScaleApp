package com.openscaleapp.domain.model

import androidx.compose.runtime.Immutable

enum class BmiCategory {
    UNDERWEIGHT,
    NORMAL,
    OVERWEIGHT,
    OBESE
}

enum class MetricStatus {
    LOW,
    HEALTHY,
    PERFECT,
    HIGH,
    OVERWEIGHT,
    ALERT
}

@Immutable
data class BodyComposition(
    val bmi: Float,
    val bmiCategory: BmiCategory = BmiCategory.NORMAL,
    val bmiStatus: MetricStatus = MetricStatus.HEALTHY,
    val bodyFatRate: Float? = null,
    val bodyFatStatus: MetricStatus? = null,
    val fatMassKg: Float? = null,
    val fatMassStatus: MetricStatus? = null,
    val skeletalMuscleRate: Float? = null,
    val skeletalMuscleKg: Float? = null,
    val skeletalMuscleStatus: MetricStatus? = null,
    val muscleRate: Float? = null,
    val muscleMassKg: Float? = null,
    val muscleStatus: MetricStatus? = null,
    val waterRate: Float? = null,
    val waterMassKg: Float? = null,
    val waterStatus: MetricStatus? = null,
    val visceralFat: Float? = null,
    val visceralFatStatus: MetricStatus? = null,
    val boneMassKg: Float? = null,
    val boneMassStatus: MetricStatus? = null,
    val bmrKcal: Float? = null,
    val bmrStatus: MetricStatus? = null,
    val proteinRate: Float? = null,
    val proteinStatus: MetricStatus? = null,
    val obesityDegree: Float? = null,
    val obesityDegreeStatus: MetricStatus? = null,
    val bodyAge: Int? = null,
    val leanMassKg: Float? = null
)

@Immutable
data class NormalRanges(
    val bmiMin: Float,
    val bmiMax: Float,
    val obesityDegreeMin: Float,
    val obesityDegreeMax: Float,
    val bodyFatMin: Float,
    val bodyFatMax: Float,
    val fatMassMinKg: Float? = null,
    val fatMassMaxKg: Float? = null,
    val visceralFatMax: Float,
    val skeletalMuscleMinPct: Float,
    val skeletalMuscleMinKg: Float? = null,
    val muscleMinPct: Float? = null,
    val muscleMinKg: Float? = null,
    val boneMassMinKg: Float? = null,
    val waterMinPct: Float,
    val waterMaxPct: Float,
    val waterMinKg: Float? = null,
    val waterMaxKg: Float? = null,
    val proteinMinPct: Float,
    val bmrMinKcal: Float? = null,
    val bmrMaxKcal: Float? = null
)
