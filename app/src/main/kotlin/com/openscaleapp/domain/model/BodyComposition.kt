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
