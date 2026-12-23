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
    /**
     * Ideal / standard body weight (kg) derived from the WHO healthy-adult BMI midpoint
     * (`22.0 kg/m²`), consistent with the universal BMI-based ideal body weight formulation
     * (WHO Consultation on Obesity, 2000, WHO Tech Rep Ser 894; Peterson et al., *Am J Clin Nutr*
     * 2016;103(5):1197–1203).
     *
     * Returns `0f` for non-finite or non-positive [heightCm].
     *
     * Limitation: Target `BMI = 22.0` is an adult reference and does not distinguish lean mass
     * from fat mass in muscular athletes or children/adolescents (`ageYears < 18`).
     */
    val standardWeightKg: Float
        get() {
            if (!heightCm.isFinite() || heightCm <= 0f) return 0f
            val heightM = heightCm / 100.0f
            return 22.0f * heightM * heightM
        }
}
