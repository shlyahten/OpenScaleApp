package com.openscaleapp.domain.usecase

import com.openscaleapp.domain.model.BmiCategory
import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.MetricStatus
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BodyCompositionCalculatorTest {

    private fun measurement(
        weightKg: Float,
        impedanceOhm: Float,
        deviceType: DeviceType = if (impedanceOhm > 0f) DeviceType.BODY_FAT_SCALE else DeviceType.SIMPLE_SCALE
    ) = ScaleMeasurement(
        weightKg = weightKg,
        impedanceOhm = impedanceOhm,
        isStabilized = true,
        unit = WeightUnit.KG,
        deviceType = deviceType,
        sequenceIndex = 1,
        productId = 0x0A11,
        macAddress = "80:F4:16:01:47:50"
    )

    private fun assertAllBiaFieldsNull(result: BodyComposition) {
        assertNull(result.bodyFatRate)
        assertNull(result.bodyFatStatus)
        assertNull(result.fatMassKg)
        assertNull(result.fatMassStatus)
        assertNull(result.skeletalMuscleRate)
        assertNull(result.skeletalMuscleKg)
        assertNull(result.skeletalMuscleStatus)
        assertNull(result.muscleRate)
        assertNull(result.muscleMassKg)
        assertNull(result.muscleStatus)
        assertNull(result.waterRate)
        assertNull(result.waterMassKg)
        assertNull(result.waterStatus)
        assertNull(result.visceralFat)
        assertNull(result.visceralFatStatus)
        assertNull(result.boneMassKg)
        assertNull(result.boneMassStatus)
        assertNull(result.bmrKcal)
        assertNull(result.bmrStatus)
        assertNull(result.proteinRate)
        assertNull(result.proteinStatus)
        assertNull(result.obesityDegree)
        assertNull(result.obesityDegreeStatus)
        assertNull(result.bodyAge)
        assertNull(result.leanMassKg)
    }

    private fun assertConservationInvariants(
        result: BodyComposition,
        weightKg: Float,
        gender: Gender
    ) {
        val fatMass = result.fatMassKg!!
        val leanMass = result.leanMassKg!!
        val muscleMass = result.muscleMassKg!!
        val boneMass = result.boneMassKg!!
        val waterMass = result.waterMassKg!!
        val smm = result.skeletalMuscleKg!!
        val bodyFatRate = result.bodyFatRate!!

        assertTrue("Expected fatMass + leanMass ≈ weight ($fatMass + $leanMass vs $weightKg)",
            abs((fatMass + leanMass) - weightKg) <= 0.1f)
        assertTrue("Expected muscleMass + boneMass ≈ leanMass ($muscleMass + $boneMass vs $leanMass)",
            abs((muscleMass + boneMass) - leanMass) <= 0.15f)
        assertTrue("Expected waterMass + boneMass <= leanMass ($waterMass + $boneMass vs $leanMass)",
            waterMass + boneMass <= leanMass + 0.1f)

        assertTrue("Expected 0 <= smm ($smm)", smm >= 0f)
        assertTrue("Expected smm <= muscleMass ($smm <= $muscleMass)", smm <= muscleMass + 0.05f)
        assertTrue("Expected muscleMass <= leanMass ($muscleMass <= $leanMass)", muscleMass <= leanMass + 0.05f)
        assertTrue("Expected leanMass <= weightKg ($leanMass <= $weightKg)", leanMass <= weightKg + 0.01f)

        val minBf = if (gender == Gender.MALE) 3.0f else 8.0f
        assertTrue("Expected bodyFatRate >= $minBf, got $bodyFatRate", bodyFatRate >= minBf)
        assertTrue("Expected bodyFatRate <= 65.0, got $bodyFatRate", bodyFatRate <= 65.0f)

        assertTrue(result.waterRate!! > 0f)
        assertTrue(result.muscleRate!! > 0f)
        assertTrue(result.skeletalMuscleRate!! >= 0f)
        assertTrue(result.proteinRate!! >= 0f)
        assertTrue(result.bmrKcal!! >= 370.0f)
        result.visceralFat?.let { vf ->
            assertTrue("Expected visceralFat in 1..59, got $vf", vf in 1.0f..59.0f)
        }
    }

    // -------------------------------------------------------------------------
    // 1. UserProfile.standardWeightKg (WHO target BMI 22.0 * (H/100)^2)
    // -------------------------------------------------------------------------

    @Test
    fun standardWeightKg_symmetricAcrossSexesAndMatchesWhoBmi22() {
        val heights = listOf(
            100f to 22.0f,
            165f to 59.895f,
            178f to 69.7048f,
            190f to 79.42f
        )
        for ((heightCm, expectedKg) in heights) {
            val male = UserProfile(gender = Gender.MALE, heightCm = heightCm, ageYears = 30)
            val female = UserProfile(gender = Gender.FEMALE, heightCm = heightCm, ageYears = 30)

            assertEquals("Male standardWeight at $heightCm cm", expectedKg, male.standardWeightKg, 0.01f)
            assertEquals("Female standardWeight at $heightCm cm", expectedKg, female.standardWeightKg, 0.01f)
            assertEquals("Sex symmetry at $heightCm cm", male.standardWeightKg, female.standardWeightKg, 0.0001f)
        }
    }

    @Test
    fun standardWeightKg_invalidOrNonFiniteHeightsReturnZero() {
        val invalidHeights = listOf(0f, -170f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)
        for (h in invalidHeights) {
            for (g in Gender.entries) {
                val profile = UserProfile(gender = g, heightCm = h, ageYears = 30)
                assertEquals("Expected 0f for height=$h gender=$g", 0f, profile.standardWeightKg, 0.0001f)
            }
        }
    }

    // -------------------------------------------------------------------------
    // 2. Reference Adult Male & Female Worked Vectors (SPEC.md Section 5)
    // -------------------------------------------------------------------------

    @Test
    fun calculate_referenceAdultMale_matchesPeerReviewedVector() {
        // Standing foot-to-foot Z_ff = 625.0 Ω maps to supine wrist-ankle R_eff = 500.0 Ω (×0.80).
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 76.65f, impedanceOhm = 625.0f),
            profile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 31)
        )

        assertEquals(24.2f, result.bmi, 0.05f)
        assertEquals(BmiCategory.NORMAL, result.bmiCategory)
        assertEquals(MetricStatus.HEALTHY, result.bmiStatus)

        assertEquals(24.0f, result.bodyFatRate!!, 0.05f)
        assertEquals(MetricStatus.HIGH, result.bodyFatStatus)

        assertEquals(18.4f, result.fatMassKg!!, 0.05f)
        assertEquals(MetricStatus.HIGH, result.fatMassStatus)

        assertEquals(58.22f, result.leanMassKg!!, 0.05f)

        assertEquals(43.5f, result.waterMassKg!!, 0.05f)
        assertEquals(56.8f, result.waterRate!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.waterStatus)

        assertEquals(3.3f, result.boneMassKg!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.boneMassStatus)

        assertEquals(55.0f, result.muscleMassKg!!, 0.05f)
        assertEquals(71.7f, result.muscleRate!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.muscleStatus)

        assertEquals(32.1f, result.skeletalMuscleKg!!, 0.05f)
        assertEquals(41.9f, result.skeletalMuscleRate!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.skeletalMuscleStatus)

        assertEquals(14.0f, result.proteinRate!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.proteinStatus)

        assertEquals(1627.6f, result.bmrKcal!!, 0.5f)
        assertEquals(MetricStatus.HEALTHY, result.bmrStatus)

        assertEquals(10.0f, result.obesityDegree!!, 0.1f)
        assertEquals(MetricStatus.HEALTHY, result.obesityDegreeStatus)

        assertEquals(9.5f, result.visceralFat!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.visceralFatStatus)

        assertEquals(38, result.bodyAge)

        assertConservationInvariants(result, 76.65f, Gender.MALE)
    }

    @Test
    fun calculate_referenceAdultFemale_matchesPeerReviewedVector() {
        // Standing foot-to-foot Z_ff = 687.5 Ω maps to supine wrist-ankle R_eff = 550.0 Ω (×0.80).
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 60.0f, impedanceOhm = 687.5f),
            profile = UserProfile(gender = Gender.FEMALE, heightCm = 165f, ageYears = 28)
        )

        assertEquals(22.0f, result.bmi, 0.05f)
        assertEquals(BmiCategory.NORMAL, result.bmiCategory)
        assertEquals(MetricStatus.HEALTHY, result.bmiStatus)

        assertEquals(27.0f, result.bodyFatRate!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.bodyFatStatus)

        assertEquals(16.2f, result.fatMassKg!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.fatMassStatus)

        assertEquals(43.80f, result.leanMassKg!!, 0.05f)

        assertEquals(32.6f, result.waterMassKg!!, 0.05f)
        assertEquals(54.4f, result.waterRate!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.waterStatus)

        assertEquals(2.5f, result.boneMassKg!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.boneMassStatus)

        assertEquals(41.4f, result.muscleMassKg!!, 0.05f)
        assertEquals(68.9f, result.muscleRate!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.muscleStatus)

        assertEquals(23.0f, result.skeletalMuscleKg!!, 0.05f)
        assertEquals(38.3f, result.skeletalMuscleRate!!, 0.05f)
        assertEquals(MetricStatus.PERFECT, result.skeletalMuscleStatus)

        assertEquals(13.7f, result.proteinRate!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.proteinStatus)

        assertEquals(1316.1f, result.bmrKcal!!, 0.5f)
        assertEquals(MetricStatus.HEALTHY, result.bmrStatus)

        assertEquals(0.2f, result.obesityDegree!!, 0.1f)
        assertEquals(MetricStatus.HEALTHY, result.obesityDegreeStatus)

        assertEquals(5.5f, result.visceralFat!!, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.visceralFatStatus)

        assertEquals(28, result.bodyAge)

        assertConservationInvariants(result, 60.0f, Gender.FEMALE)
    }

    // -------------------------------------------------------------------------
    // 3. Dynamic MetricStatus Transitions Across Contrasting Profiles
    // -------------------------------------------------------------------------

    @Test
    fun calculate_underweightYoungMale_triggersLowBmiBoneMuscleBmr() {
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 52.0f, impedanceOhm = 850.0f),
            profile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 22)
        )

        assertEquals(BmiCategory.UNDERWEIGHT, result.bmiCategory)
        assertEquals(MetricStatus.LOW, result.bmiStatus)
        assertEquals(MetricStatus.LOW, result.obesityDegreeStatus)
        assertEquals(MetricStatus.HEALTHY, result.bodyFatStatus)
        assertEquals(MetricStatus.HEALTHY, result.waterStatus)
        assertEquals(MetricStatus.LOW, result.boneMassStatus)
        assertEquals(MetricStatus.LOW, result.muscleStatus)
        assertEquals(MetricStatus.PERFECT, result.skeletalMuscleStatus)
        assertEquals(MetricStatus.HEALTHY, result.proteinStatus)
        assertEquals(MetricStatus.LOW, result.bmrStatus)
        assertEquals(MetricStatus.HEALTHY, result.visceralFatStatus)
        assertConservationInvariants(result, 52.0f, Gender.MALE)
    }

    @Test
    fun calculate_leanAthleticMale_triggersLowFatHighWaterPerfectMuscleBoneHighBmr() {
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 78.0f, impedanceOhm = 425.0f),
            profile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 25)
        )

        assertEquals(BmiCategory.NORMAL, result.bmiCategory)
        assertEquals(MetricStatus.HEALTHY, result.bmiStatus)
        assertEquals(MetricStatus.LOW, result.bodyFatStatus)
        assertEquals(MetricStatus.LOW, result.fatMassStatus)
        assertEquals(MetricStatus.HIGH, result.waterStatus)
        assertEquals(MetricStatus.PERFECT, result.boneMassStatus)
        assertEquals(MetricStatus.PERFECT, result.muscleStatus)
        assertEquals(MetricStatus.PERFECT, result.skeletalMuscleStatus)
        assertEquals(MetricStatus.HIGH, result.bmrStatus)
        assertEquals(MetricStatus.HEALTHY, result.visceralFatStatus)
        assertConservationInvariants(result, 78.0f, Gender.MALE)
    }

    @Test
    fun calculate_overweightMiddleAgedMale_triggersOverweightLowSmmLowProteinHighVisceral() {
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 88.0f, impedanceOhm = 650.0f),
            profile = UserProfile(gender = Gender.MALE, heightCm = 175f, ageYears = 45)
        )

        assertEquals(BmiCategory.OVERWEIGHT, result.bmiCategory)
        assertEquals(MetricStatus.OVERWEIGHT, result.bmiStatus)
        assertEquals(MetricStatus.OVERWEIGHT, result.obesityDegreeStatus)
        assertEquals(MetricStatus.ALERT, result.bodyFatStatus)
        assertEquals(MetricStatus.LOW, result.waterStatus)
        assertEquals(MetricStatus.HEALTHY, result.boneMassStatus)
        assertEquals(MetricStatus.HEALTHY, result.muscleStatus)
        assertEquals(MetricStatus.LOW, result.skeletalMuscleStatus)
        assertEquals(MetricStatus.LOW, result.proteinStatus)
        assertEquals(MetricStatus.HIGH, result.visceralFatStatus)
        assertConservationInvariants(result, 88.0f, Gender.MALE)
    }

    @Test
    fun calculate_obeseMale_triggersObeseAlertBmiFatSmmVisceralAndLowBmr() {
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 112.0f, impedanceOhm = 700.0f),
            profile = UserProfile(gender = Gender.MALE, heightCm = 175f, ageYears = 48)
        )

        assertEquals(BmiCategory.OBESE, result.bmiCategory)
        assertEquals(MetricStatus.ALERT, result.bmiStatus)
        assertEquals(MetricStatus.ALERT, result.obesityDegreeStatus)
        assertEquals(MetricStatus.ALERT, result.bodyFatStatus)
        assertEquals(MetricStatus.ALERT, result.fatMassStatus)
        assertEquals(MetricStatus.LOW, result.waterStatus)
        assertEquals(MetricStatus.ALERT, result.skeletalMuscleStatus)
        assertEquals(MetricStatus.LOW, result.proteinStatus)
        assertEquals(MetricStatus.LOW, result.bmrStatus)
        assertEquals(MetricStatus.ALERT, result.visceralFatStatus)
        assertConservationInvariants(result, 112.0f, Gender.MALE)
    }

    @Test
    fun calculate_sarcopenicOlderAdult_normalBmiStillFlagsLowMuscleBoneAndAlertSmmVisceral() {
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 72.0f, impedanceOhm = 950.0f),
            profile = UserProfile(gender = Gender.MALE, heightCm = 172f, ageYears = 75)
        )

        assertEquals(BmiCategory.NORMAL, result.bmiCategory)
        assertEquals(MetricStatus.HEALTHY, result.bmiStatus)
        assertEquals(MetricStatus.ALERT, result.bodyFatStatus)
        assertEquals(MetricStatus.LOW, result.waterStatus)
        assertEquals(MetricStatus.LOW, result.boneMassStatus)
        assertEquals(MetricStatus.LOW, result.muscleStatus)
        assertEquals(MetricStatus.ALERT, result.skeletalMuscleStatus)
        assertEquals(MetricStatus.ALERT, result.visceralFatStatus)
        assertConservationInvariants(result, 72.0f, Gender.MALE)
    }

    @Test
    fun calculate_femaleContrastingProfiles_coverLowHighPerfectAlertStatuses() {
        val leanAthleticFemale = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 56.0f, impedanceOhm = 475.0f),
            profile = UserProfile(gender = Gender.FEMALE, heightCm = 165f, ageYears = 24)
        )
        assertEquals(MetricStatus.LOW, leanAthleticFemale.bodyFatStatus)
        assertEquals(MetricStatus.HIGH, leanAthleticFemale.waterStatus)
        assertEquals(MetricStatus.PERFECT, leanAthleticFemale.boneMassStatus)
        assertEquals(MetricStatus.PERFECT, leanAthleticFemale.muscleStatus)
        assertEquals(MetricStatus.PERFECT, leanAthleticFemale.skeletalMuscleStatus)
        assertEquals(MetricStatus.HIGH, leanAthleticFemale.bmrStatus)
        assertConservationInvariants(leanAthleticFemale, 56.0f, Gender.FEMALE)

        val underweightPetiteFemale = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 44.0f, impedanceOhm = 875.0f),
            profile = UserProfile(gender = Gender.FEMALE, heightCm = 162f, ageYears = 22)
        )
        assertEquals(BmiCategory.UNDERWEIGHT, underweightPetiteFemale.bmiCategory)
        assertEquals(MetricStatus.LOW, underweightPetiteFemale.bmiStatus)
        assertEquals(MetricStatus.LOW, underweightPetiteFemale.boneMassStatus)
        assertEquals(MetricStatus.LOW, underweightPetiteFemale.muscleStatus)
        assertEquals(MetricStatus.PERFECT, underweightPetiteFemale.proteinStatus)
        assertConservationInvariants(underweightPetiteFemale, 44.0f, Gender.FEMALE)

        val obeseOlderFemale = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 92.0f, impedanceOhm = 775.0f),
            profile = UserProfile(gender = Gender.FEMALE, heightCm = 160f, ageYears = 65)
        )
        assertEquals(BmiCategory.OBESE, obeseOlderFemale.bmiCategory)
        assertEquals(MetricStatus.ALERT, obeseOlderFemale.bmiStatus)
        assertEquals(MetricStatus.ALERT, obeseOlderFemale.bodyFatStatus)
        assertEquals(MetricStatus.LOW, obeseOlderFemale.waterStatus)
        assertEquals(MetricStatus.ALERT, obeseOlderFemale.skeletalMuscleStatus)
        assertEquals(MetricStatus.LOW, obeseOlderFemale.proteinStatus)
        assertEquals(MetricStatus.HIGH, obeseOlderFemale.visceralFatStatus)
        assertConservationInvariants(obeseOlderFemale, 92.0f, Gender.FEMALE)
    }

    // -------------------------------------------------------------------------
    // 4. Physiological & Conservation Invariants + Impedance Monotonicity
    // -------------------------------------------------------------------------

    @Test
    fun calculate_diverseProfiles_satisfyConservationAndPhysiologicalInvariants() {
        val profiles = listOf(
            Triple(UserProfile(Gender.MALE, 160f, 14), 50f, 520f),
            Triple(UserProfile(Gender.FEMALE, 150f, 16), 45f, 600f),
            Triple(UserProfile(Gender.MALE, 185f, 28), 92f, 410f),
            Triple(UserProfile(Gender.FEMALE, 175f, 35), 68f, 540f),
            Triple(UserProfile(Gender.MALE, 172f, 55), 105f, 480f),
            Triple(UserProfile(Gender.FEMALE, 162f, 70), 58f, 720f),
            Triple(UserProfile(Gender.MALE, 200f, 30), 125f, 360f),
            Triple(UserProfile(Gender.FEMALE, 145f, 82), 42f, 850f)
        )

        for ((profile, weightKg, impedanceOhm) in profiles) {
            val result = BodyCompositionCalculator.calculate(
                measurement = measurement(weightKg = weightKg, impedanceOhm = impedanceOhm),
                profile = profile
            )
            assertConservationInvariants(result, weightKg, profile.gender)
        }
    }

    @Test
    fun calculate_increasingImpedance_isMonotonicForBodyFatLeanMassAndWater() {
        val impedances = listOf(250f, 400f, 550f, 700f, 850f, 1000f)
        val cases = listOf(
            UserProfile(Gender.MALE, 178f, 31) to 76.65f,
            UserProfile(Gender.FEMALE, 165f, 28) to 60.0f
        )

        for ((profile, weightKg) in cases) {
            val results = impedances.map { z ->
                BodyCompositionCalculator.calculate(
                    measurement = measurement(weightKg = weightKg, impedanceOhm = z),
                    profile = profile
                )
            }

            for (i in 0 until results.lastIndex) {
                val cur = results[i]
                val next = results[i + 1]
                assertTrue(
                    "Expected BF% non-decreasing for ${profile.gender} at Z=${impedances[i]}->${impedances[i + 1]}",
                    next.bodyFatRate!! >= cur.bodyFatRate!!
                )
                assertTrue(
                    "Expected leanMass non-increasing for ${profile.gender} at Z=${impedances[i]}->${impedances[i + 1]}",
                    next.leanMassKg!! <= cur.leanMassKg!!
                )
                assertTrue(
                    "Expected waterMass non-increasing for ${profile.gender} at Z=${impedances[i]}->${impedances[i + 1]}",
                    next.waterMassKg!! <= cur.waterMassKg!!
                )
            }

            assertTrue(results.last().bodyFatRate!! > results.first().bodyFatRate!!)
            assertTrue(results.last().leanMassKg!! < results.first().leanMassKg!!)
            assertTrue(results.last().waterMassKg!! < results.first().waterMassKg!!)
        }
    }

    // -------------------------------------------------------------------------
    // 5. Edge Cases: Zero Impedance, Non-Finite/Invalid, Extremes, Pediatric, Elderly
    // -------------------------------------------------------------------------

    @Test
    fun calculate_zeroImpedance_populatesOnlyBmiFieldsAndLeavesAllBiaNull() {
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 85.0f, impedanceOhm = 0f, deviceType = DeviceType.SIMPLE_SCALE),
            profile = UserProfile(gender = Gender.MALE, heightCm = 180f, ageYears = 25)
        )

        assertEquals(26.2f, result.bmi, 0.05f)
        assertEquals(BmiCategory.OVERWEIGHT, result.bmiCategory)
        assertEquals(MetricStatus.OVERWEIGHT, result.bmiStatus)
        assertAllBiaFieldsNull(result)
    }

    @Test
    fun calculate_zeroNegativeNanAndInfiniteInputs_neverCrashAndReturnSafeDefaults() {
        val invalidAnthropometrics = listOf(
            measurement(weightKg = 0f, impedanceOhm = 500f) to UserProfile(Gender.MALE, 178f, 30),
            measurement(weightKg = -70f, impedanceOhm = 500f) to UserProfile(Gender.FEMALE, 165f, 30),
            measurement(weightKg = Float.NaN, impedanceOhm = 500f) to UserProfile(Gender.MALE, 178f, 30),
            measurement(weightKg = Float.POSITIVE_INFINITY, impedanceOhm = 500f) to UserProfile(Gender.MALE, 178f, 30),
            measurement(weightKg = 70f, impedanceOhm = 500f) to UserProfile(Gender.MALE, 0f, 30),
            measurement(weightKg = 70f, impedanceOhm = 500f) to UserProfile(Gender.FEMALE, -165f, 30),
            measurement(weightKg = 70f, impedanceOhm = 500f) to UserProfile(Gender.MALE, Float.NaN, 30),
            measurement(weightKg = 70f, impedanceOhm = 500f) to UserProfile(Gender.MALE, Float.NEGATIVE_INFINITY, 30)
        )

        for ((m, p) in invalidAnthropometrics) {
            val result = BodyCompositionCalculator.calculate(m, p)
            assertEquals(0f, result.bmi, 0.0001f)
            assertEquals(BmiCategory.NORMAL, result.bmiCategory)
            assertEquals(MetricStatus.HEALTHY, result.bmiStatus)
            assertAllBiaFieldsNull(result)
        }

        val invalidImpedanceOrAge = listOf(
            measurement(weightKg = 70f, impedanceOhm = -500f) to UserProfile(Gender.MALE, 175f, 30),
            measurement(weightKg = 70f, impedanceOhm = Float.NaN) to UserProfile(Gender.MALE, 175f, 30),
            measurement(weightKg = 70f, impedanceOhm = Float.POSITIVE_INFINITY) to UserProfile(Gender.MALE, 175f, 30),
            measurement(weightKg = 70f, impedanceOhm = 500f) to UserProfile(Gender.MALE, 175f, 0),
            measurement(weightKg = 70f, impedanceOhm = 500f) to UserProfile(Gender.FEMALE, 165f, -5)
        )

        for ((m, p) in invalidImpedanceOrAge) {
            val result = BodyCompositionCalculator.calculate(m, p)
            assertTrue("Valid anthropometrics should still compute BMI", result.bmi > 0f)
            assertAllBiaFieldsNull(result)
        }
    }

    @Test
    fun calculate_extremeImpedance_remainsBoundedAndMonotonic() {
        val profile = UserProfile(gender = Gender.MALE, heightCm = 200f, ageYears = 18)
        val resultLow = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 70.0f, impedanceOhm = 10.0f),
            profile = profile
        )
        val resultHigh = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 150.0f, impedanceOhm = 2000.0f),
            profile = profile
        )

        assertTrue(resultLow.bodyFatRate!! in 3.0f..65.0f)
        assertTrue(resultHigh.bodyFatRate!! in 3.0f..65.0f)
        assertConservationInvariants(resultLow, 70.0f, Gender.MALE)
        assertConservationInvariants(resultHigh, 150.0f, Gender.MALE)

        val sameWeightLowZ = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 80.0f, impedanceOhm = 10.0f),
            profile = profile
        )
        val sameWeightHighZ = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 80.0f, impedanceOhm = 2000.0f),
            profile = profile
        )
        assertTrue(sameWeightHighZ.bodyFatRate!! >= sameWeightLowZ.bodyFatRate!!)
        assertTrue(sameWeightHighZ.leanMassKg!! <= sameWeightLowZ.leanMassKg!!)
    }

    @Test
    fun calculate_tinyHeight_doesNotCrashCoerceInAndPreservesInvariants() {
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 25.0f, impedanceOhm = 500.0f),
            profile = UserProfile(gender = Gender.FEMALE, heightCm = 30.0f, ageYears = 25)
        )

        assertNotNull(result.bodyFatRate)
        assertNotNull(result.leanMassKg)
        assertConservationInvariants(result, 25.0f, Gender.FEMALE)
    }

    @Test
    fun calculate_elderlyProfiles_doNotCrashBodyAgeCoerceIn() {
        for (age in listOf(96, 110)) {
            val result = BodyCompositionCalculator.calculate(
                measurement = measurement(weightKg = 70.0f, impedanceOhm = 550.0f),
                profile = UserProfile(gender = Gender.MALE, heightCm = 170f, ageYears = age)
            )
            assertNotNull("bodyAge should be computed for age=$age", result.bodyAge)
            val bodyAge = result.bodyAge!!
            assertTrue("bodyAge=$bodyAge out of 18..120", bodyAge in 18..120)
            assertTrue(
                "bodyAge=$bodyAge should stay within age±15 for age=$age",
                bodyAge in (age - 15)..(age + 15)
            )
            assertConservationInvariants(result, 70.0f, Gender.MALE)
        }
    }

    @Test
    fun calculate_pediatricAndAdolescent_computesWaterAndProteinWithoutBogusVisceralOrBodyAge() {
        val adolescent = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 52.0f, impedanceOhm = 520.0f),
            profile = UserProfile(gender = Gender.MALE, heightCm = 162f, ageYears = 14)
        )
        assertTrue("Adolescent waterRate must be > 0", adolescent.waterRate!! > 0f)
        assertTrue("Adolescent waterMassKg must be > 0", adolescent.waterMassKg!! > 0f)
        assertTrue("Adolescent proteinRate should be physiological (< 25%)", adolescent.proteinRate!! in 5f..25f)
        assertNotNull("Adolescent 10..17 should have Schofield bmrStatus", adolescent.bmrStatus)
        assertNull("Adolescent visceralFat should be null", adolescent.visceralFat)
        assertNull("Adolescent visceralFatStatus should be null", adolescent.visceralFatStatus)
        assertNull("Adolescent bodyAge should be null", adolescent.bodyAge)
        assertConservationInvariants(adolescent, 52.0f, Gender.MALE)

        val childUnder10 = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 30.0f, impedanceOhm = 550.0f),
            profile = UserProfile(gender = Gender.FEMALE, heightCm = 134f, ageYears = 9)
        )
        assertTrue("Child waterRate must be > 0", childUnder10.waterRate!! > 0f)
        assertNotNull(childUnder10.bmrKcal)
        assertNull("Under-10 bmrStatus should be null", childUnder10.bmrStatus)
        assertNull("Under-10 visceralFat should be null", childUnder10.visceralFat)
        assertNull("Under-10 visceralFatStatus should be null", childUnder10.visceralFatStatus)
        assertNull("Under-10 bodyAge should be null", childUnder10.bodyAge)
        assertConservationInvariants(childUnder10, 30.0f, Gender.FEMALE)
    }

    @Test
    fun `calculateNormalRanges matches adult male and female thresholds`() {
        val maleProfile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 31)
        val maleRanges = BodyCompositionCalculator.calculateNormalRanges(maleProfile, weightKg = 76.65f)
        assertEquals(18.5f, maleRanges.bmiMin, 0.01f)
        assertEquals(24.9f, maleRanges.bmiMax, 0.01f)
        assertEquals(8.0f, maleRanges.bodyFatMin, 0.01f)
        assertEquals(19.9f, maleRanges.bodyFatMax, 0.01f)
        assertEquals(9.5f, maleRanges.visceralFatMax, 0.01f)
        assertEquals(50.0f, maleRanges.waterMinPct, 0.01f)
        assertEquals(65.0f, maleRanges.waterMaxPct, 0.01f)
        assertEquals(37.0f, maleRanges.skeletalMuscleMinPct, 0.01f)
        assertEquals(13.5f, maleRanges.proteinMinPct, 0.01f)
        assertNotNull(maleRanges.bmrMinKcal)
        assertNotNull(maleRanges.bmrMaxKcal)

        val femaleProfile = UserProfile(gender = Gender.FEMALE, heightCm = 165f, ageYears = 45)
        val femaleRanges = BodyCompositionCalculator.calculateNormalRanges(femaleProfile, weightKg = 62.0f)
        assertEquals(23.0f, femaleRanges.bodyFatMin, 0.01f)
        assertEquals(33.9f, femaleRanges.bodyFatMax, 0.01f)
        assertEquals(45.0f, femaleRanges.waterMinPct, 0.01f)
        assertEquals(60.0f, femaleRanges.waterMaxPct, 0.01f)
        assertEquals(28.0f, femaleRanges.skeletalMuscleMinPct, 0.01f)
        assertEquals(12.0f, femaleRanges.proteinMinPct, 0.01f)
        assertNotNull(femaleRanges.fatMassMinKg)
        assertNotNull(femaleRanges.fatMassMaxKg)
    }

    @Test
    fun `calculateNormalRanges omits bmr range under age 10`() {
        val childProfile = UserProfile(gender = Gender.FEMALE, heightCm = 135f, ageYears = 8)
        val ranges = BodyCompositionCalculator.calculateNormalRanges(childProfile, weightKg = 30.0f)
        assertNull(ranges.bmrMinKcal)
        assertNull(ranges.bmrMaxKcal)
        assertEquals(16.0f, ranges.bodyFatMin, 0.01f)
        assertEquals(29.9f, ranges.bodyFatMax, 0.01f)
    }

    @Test
    fun calculate_chipseaFootToFoot600Ohm_alignsWithExpectedBodyComposition() {
        val result = BodyCompositionCalculator.calculate(
            measurement = measurement(weightKg = 75.95f, impedanceOhm = 600.0f),
            profile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 31)
        )

        assertEquals(24.0f, result.bmi, 0.05f)
        assertEquals(MetricStatus.HEALTHY, result.bmiStatus)
        assertEquals(MetricStatus.HEALTHY, result.obesityDegreeStatus)
        assertEquals(21.7f, result.bodyFatRate!!, 0.1f)
        assertEquals(16.5f, result.fatMassKg!!, 0.1f)
        assertEquals(59.46f, result.leanMassKg!!, 0.1f)
        assertEquals(56.1f, result.muscleMassKg!!, 0.15f)
        assertEquals(73.9f, result.muscleRate!!, 0.2f)
        assertEquals(3.3f, result.boneMassKg!!, 0.1f)
        assertEquals(1654.3f, result.bmrKcal!!, 1.0f)
        assertEquals(MetricStatus.HEALTHY, result.bmrStatus)
        assertEquals(MetricStatus.HEALTHY, result.proteinStatus)
        assertConservationInvariants(result, 75.95f, Gender.MALE)
    }
}
