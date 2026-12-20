package com.openscaleapp.domain.model

import androidx.compose.runtime.Immutable

enum class Gender {
    MALE,
    FEMALE
}

@Immutable
data class UserProfile(
    val gender: Gender = Gender.MALE,
    val heightCm: Float = 178f,
    val ageYears: Int = 31
) {
    val standardWeightKg: Float
        get() = if (gender == Gender.MALE) {
            ((heightCm - 80f) * 0.7f).coerceAtLeast(0f)
        } else {
            ((heightCm - 70f) * 0.6f).coerceAtLeast(0f)
        }
}
