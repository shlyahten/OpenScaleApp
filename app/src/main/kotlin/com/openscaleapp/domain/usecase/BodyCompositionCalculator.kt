package com.openscaleapp.domain.usecase

import com.openscaleapp.domain.model.BmiCategory
import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.MetricStatus
import com.openscaleapp.domain.model.NormalRanges
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Computes body composition metrics from scale weight (`kg`), single-frequency (`50 kHz`)
 * foot-to-foot bioelectrical impedance magnitude (`Ω`), and user anthropometrics using
 * peer-reviewed equations and 4-compartment conservation bounds.
 *
 * Device & modeling assumptions / limitations:
 * - Chipsea/OKOK BLE broadcasts report 50 kHz impedance magnitude `|Z|` without separating
 *   resistance `R` and reactance `Xc` (typical human 50 kHz phase angle `5–7°`, so `R ≈ Z`
 *   within `< 0.7%`).
 * - Standing foot-to-foot impedance (`Z_ff`) correlates well with supine wrist-ankle resistance
 *   (`R_wa`) used to calibrate Sun et al. (2003) and Janssen et al. (2000), but can introduce
 *   individual bias in subjects with disproportionate upper/lower-body muscle distribution,
 *   altered hydration, or high plantar skin resistance.
 * - `visceralFat` and `bodyAge` are documented screening/translational proxies (no waist
 *   circumference or DXA/CT VAT is available), and `boneMassKg` is a 4C proportional FFM
 *   estimate rather than a DXA bone mineral density measurement.
 */
object BodyCompositionCalculator {

    private const val MIN_RESISTANCE_OHM = 250.0f
    private const val MAX_RESISTANCE_CAP_OHM = 1100.0f

    /**
     * Geometry calibration factor converting standing foot-to-foot impedance magnitude (`Z_ff`)
     * from Chipsea/OKOK scales into equivalent supine tetrapolar wrist-to-ankle resistance
     * (`R_wa`) expected by Sun et al. (2003) and Janssen et al. (2000).
     *
     * Example: typical standing `Z_ff = 600 Ω` (also commonly emitted as `0x1770` on Chipsea
     * foot-pad scales) maps to `R_eff = 480 Ω`, matching reference adult whole-body resistance
     * (~460–490 Ω for a 178 cm / 76 kg male; BF% ≈ 21.7%, FFM ≈ 59.5 kg).
     */
    private const val FOOT_TO_FOOT_RESISTANCE_FACTOR = 0.80f

    fun calculate(measurement: ScaleMeasurement, profile: UserProfile): BodyComposition {
        val weightKg = measurement.weightKg
        val heightCm = profile.heightCm
        val ageYears = profile.ageYears
        val gender = profile.gender
        val impedanceOhm = measurement.impedanceOhm

        val hasValidBody = weightKg.isFinite() && weightKg > 0f &&
            heightCm.isFinite() && heightCm > 0f

        // 1. BMI & WHO adult classification (WHO Tech Rep Ser 894, 2000).
        // Returns 0f / NORMAL / HEALTHY when weight or height is non-finite or non-positive.
        val heightM = if (hasValidBody) heightCm / 100.0f else 0f
        val bmi = if (hasValidBody) {
            roundToOneDecimal(weightKg / (heightM * heightM))
        } else {
            0f
        }

        val bmiCategory = if (!hasValidBody) {
            BmiCategory.NORMAL
        } else {
            when {
                bmi < 18.5f -> BmiCategory.UNDERWEIGHT
                bmi < 25.0f -> BmiCategory.NORMAL
                bmi < 30.0f -> BmiCategory.OVERWEIGHT
                else -> BmiCategory.OBESE
            }
        }

        val bmiStatus = when (bmiCategory) {
            BmiCategory.UNDERWEIGHT -> MetricStatus.LOW
            BmiCategory.NORMAL -> MetricStatus.HEALTHY
            BmiCategory.OVERWEIGHT -> MetricStatus.OVERWEIGHT
            BmiCategory.OBESE -> MetricStatus.ALERT
        }

        val hasImpedance = hasValidBody &&
            impedanceOhm.isFinite() && impedanceOhm > 0f &&
            ageYears > 0

        if (!hasImpedance) {
            return BodyComposition(
                bmi = bmi,
                bmiCategory = bmiCategory,
                bmiStatus = bmiStatus
            )
        }

        val isMale = gender == Gender.MALE
        val sexIndicator = if (isMale) 1 else 0

        // Effective resistance guard:
        // 1) Convert standing foot-to-foot impedance `Z_ff` to equivalent wrist-to-ankle resistance.
        // 2) Sun et al. (2003) FFM equations contain +a*(H^2/R) + b*R, reaching a non-monotonic
        //    minimum near R_min = sqrt(a/b)*H ≈ 6.593*H. Clamping R_eff to
        //    [250 Ω, max(250 Ω, min(1100 Ω, 6.5*H))] preserves strict monotonicity (dFFM/dZ < 0)
        //    and protects against short-circuit / open-circuit extremes.
        val calibratedResistance = impedanceOhm * FOOT_TO_FOOT_RESISTANCE_FACTOR
        val maxR = maxOf(MIN_RESISTANCE_OHM, minOf(MAX_RESISTANCE_CAP_OHM, 6.5f * heightCm))
        val rEff = calibratedResistance.coerceIn(MIN_RESISTANCE_OHM, maxR)
        val impedanceIndex = (heightCm * heightCm) / rEff // cm^2 / Ohm

        // 2. Fat-Free Mass (Sun et al., Am J Clin Nutr 2003;77:331–340; ages 12–94 y, 4C ref),
        // Body Fat % and Fat Mass with ACSM essential-fat lower bound & exact W = FM + FFM conservation.
        val rawFfm = if (isMale) {
            -10.678f + (0.262f * weightKg) + (0.652f * impedanceIndex) + (0.015f * rEff)
        } else {
            -9.529f + (0.168f * weightKg) + (0.696f * impedanceIndex) + (0.016f * rEff)
        }
        val rawBfPercent = ((weightKg - rawFfm) / weightKg) * 100.0f
        val minBfPercent = if (isMale) 3.0f else 8.0f
        val clampedBfPercent = rawBfPercent.coerceIn(minBfPercent, 65.0f)

        val bfFraction = clampedBfPercent / 100.0f
        val fatMassRaw = weightKg * bfFraction
        val ffmRaw = weightKg - fatMassRaw // exact conservation: fatMassRaw + ffmRaw == weightKg

        val bodyFatRate = roundToOneDecimal(clampedBfPercent)
        val fatMassKg = roundToOneDecimal(fatMassRaw)
        val leanMassKg = roundToTwoDecimals(ffmRaw)

        // Age- & sex-adjusted body fat thresholds: Gallagher et al. (Am J Clin Nutr 2000;72:694–701)
        // for adults >= 18 y, and McCarthy et al. (Int J Obes 2006) adolescent approximation for < 18 y.
        val bodyFatStatus = computeBodyFatStatus(isMale, ageYears, clampedBfPercent)
        val fatMassStatus = bodyFatStatus

        // 3. Total Body Water (Sun et al., Am J Clin Nutr 2003;77:331–340; ages 12–94 y;
        // extrapolated for ages < 12 y rather than returning 0). Bounded to physiological FFM
        // hydration [0.55, 0.82] (Wang et al., Am J Physiol 1999) so TBW + TotalMineral <= FFM.
        val rawTbw = if (isMale) {
            1.20f + (0.45f * impedanceIndex) + (0.18f * weightKg)
        } else {
            3.75f + (0.45f * impedanceIndex) + (0.11f * weightKg)
        }
        val tbwKg = rawTbw.coerceIn(0.55f * ffmRaw, 0.82f * ffmRaw)
        val waterMassKg = roundToOneDecimal(tbwKg)
        val tbwPercent = (tbwKg / weightKg) * 100.0f
        val waterRate = roundToOneDecimal(tbwPercent)

        // Clinical TBW% norms (Watson et al. 1980 / Chumlea et al. 2001).
        val waterStatus = if (isMale) {
            when {
                tbwPercent < 50.0f -> MetricStatus.LOW
                tbwPercent <= 65.0f -> MetricStatus.HEALTHY
                else -> MetricStatus.HIGH
            }
        } else {
            when {
                tbwPercent < 45.0f -> MetricStatus.LOW
                tbwPercent <= 60.0f -> MetricStatus.HEALTHY
                else -> MetricStatus.HIGH
            }
        }

        // 4. Bone Mineral Content (4C molecular FFM model: Wang et al. 1999 / Brozek et al. 1963).
        // Osseous mineral averages 5.6% of FFM (non-osseous mineral averages 1.2% of FFM).
        // Limitation: single-frequency BIA cannot measure BMD (DXA T-score/Z-score).
        val bmcKg = 0.056f * ffmRaw
        val boneMassKg = roundToOneDecimal(bmcKg)

        val standardWeightKg = profile.standardWeightKg
        val pediatricScale = if (ageYears < 16) 0.85f else 1.0f
        val ffmRef = standardWeightKg * (if (isMale) 0.82f else 0.74f)
        val bmcRef = 0.056f * ffmRef * pediatricScale
        val bmcRatio = if (bmcRef > 0f) bmcKg / bmcRef else 1.0f
        val boneMassStatus = when {
            bmcRatio < 0.85f -> MetricStatus.LOW
            bmcRatio <= 1.10f -> MetricStatus.HEALTHY
            else -> MetricStatus.PERFECT
        }

        // 5. Soft Lean Mass (3-compartment identity SLM = FFM - BMC; Heymsfield et al. 2015).
        // Guarantees SLM + BMC == FFM.
        val slmKg = (ffmRaw - bmcKg).coerceAtLeast(0f)
        val muscleMassKg = roundToOneDecimal(slmKg)
        val muscleRate = roundToOneDecimal((slmKg / weightKg) * 100.0f)

        // Height-normalized Soft Lean Mass Index (SLMI = 0.944 * FFMI):
        // Schutz et al. (Int J Obes 2002;26:953–960) & ESPEN Cederholm et al. (Clin Nutr 2015).
        val slmi = slmKg / (heightM * heightM)
        val muscleStatus = if (isMale) {
            when {
                slmi < 16.0f * pediatricScale -> MetricStatus.LOW
                slmi <= 18.7f * pediatricScale -> MetricStatus.HEALTHY
                else -> MetricStatus.PERFECT
            }
        } else {
            when {
                slmi < 14.2f * pediatricScale -> MetricStatus.LOW
                slmi <= 15.9f * pediatricScale -> MetricStatus.HEALTHY
                else -> MetricStatus.PERFECT
            }
        }

        // 6. Skeletal Muscle Mass (Janssen et al., J Appl Physiol 2000;89:465–471; adult MRI ref,
        // extrapolated for ageYears < 18), bounded to [0, SLM] for 3C consistency.
        val rawSmm = (0.401f * impedanceIndex) + (3.825f * sexIndicator) - (0.071f * ageYears) + 5.102f
        val smmKg = rawSmm.coerceIn(0f, slmKg)
        val skeletalMuscleKg = roundToOneDecimal(smmKg)
        val smmPercent = (smmKg / weightKg) * 100.0f
        val skeletalMuscleRate = roundToOneDecimal(smmPercent)

        // NHANES III sarcopenia cutoffs (Janssen et al., J Am Geriatr Soc 2002;50:889–896).
        val skeletalMuscleStatus = if (isMale) {
            when {
                smmPercent < 31.0f -> MetricStatus.ALERT
                smmPercent < 37.0f -> MetricStatus.LOW
                smmPercent < 44.0f -> MetricStatus.HEALTHY
                else -> MetricStatus.PERFECT
            }
        } else {
            when {
                smmPercent < 22.0f -> MetricStatus.ALERT
                smmPercent < 28.0f -> MetricStatus.LOW
                smmPercent < 35.0f -> MetricStatus.HEALTHY
                else -> MetricStatus.PERFECT
            }
        }

        // 7. Body Protein % (4C molecular conservation: Wang et al., Am J Physiol 1999;276:E995–E1003).
        // Total mineral = 5.6% osseous + 1.2% non-osseous = 6.8% of FFM -> Protein = 0.932*FFM - TBW.
        val proteinMassKg = (0.932f * ffmRaw - tbwKg).coerceAtLeast(0f)
        val proteinPercent = (proteinMassKg / weightKg) * 100.0f
        val proteinRate = roundToOneDecimal(proteinPercent)
        val proteinStatus = if (isMale) {
            when {
                proteinPercent < 13.5f -> MetricStatus.LOW
                proteinPercent <= 18.0f -> MetricStatus.HEALTHY
                else -> MetricStatus.PERFECT
            }
        } else {
            when {
                proteinPercent < 12.0f -> MetricStatus.LOW
                proteinPercent <= 16.0f -> MetricStatus.HEALTHY
                else -> MetricStatus.PERFECT
            }
        }

        // 8. Basal Metabolic Rate (Katch-McArdle 1996 / Cunningham 1980 using BIA-derived FFM).
        val bmrRaw = 370.0f + (21.6f * ffmRaw)
        val bmrKcal = roundToOneDecimal(bmrRaw)

        // Benchmark predicted BMR (±10% agreement band; Frankenfield et al., J Am Diet Assoc 2005):
        // - Adults >= 18 y: Mifflin-St Jeor (Am J Clin Nutr 1990;51:241–247)
        // - Adolescents 10..17 y: Schofield (Hum Nutr Clin Nutr 1985;39S1:5–41) / FAO/WHO/UNU
        // - Children < 10 y: null (neither benchmark applies)
        val bmrExpected = when {
            ageYears >= 18 -> {
                val sexOffset = if (isMale) 5.0f else -161.0f
                (10.0f * weightKg) + (6.25f * heightCm) - (5.0f * ageYears) + sexOffset
            }
            ageYears >= 10 -> {
                if (isMale) {
                    (17.686f * weightKg) + 658.2f
                } else {
                    (13.384f * weightKg) + 692.6f
                }
            }
            else -> null
        }
        val bmrStatus = bmrExpected?.let { expected ->
            val bmrRatio = bmrRaw / expected.coerceAtLeast(1.0f)
            when {
                bmrRatio < 0.90f -> MetricStatus.LOW
                bmrRatio <= 1.10f -> MetricStatus.HEALTHY
                else -> MetricStatus.HIGH
            }
        }

        // 9. Obesity Degree % relative to WHO BMI=22.0 standard weight.
        // Status aligns 1:1 with WHO BMI category to eliminate boundary rounding drift.
        val rawObesityDegree = if (standardWeightKg > 0f) {
            ((weightKg - standardWeightKg) / standardWeightKg) * 100.0f
        } else {
            0f
        }
        val obesityDegree = roundToOneDecimal(rawObesityDegree)
        val obesityDegreeStatus = bmiStatus

        // 10. Visceral Fat Index (screening proxy on 1–59 scale ≈ VFA / 10 cm^2; adults >= 18 y only).
        // Limitation: direct VAT requires CT/MRI/DXA or waist circumference; not defined for < 18 y.
        val visceralFat = if (ageYears >= 18) {
            val rawVfr = if (isMale) {
                (0.40f * bmi) + (0.15f * clampedBfPercent) + (0.08f * ageYears) - 6.5f
            } else {
                (0.32f * bmi) + (0.10f * clampedBfPercent) + (0.06f * ageYears) - 6.0f
            }
            val halfStepped = round(rawVfr * 2.0f) / 2.0f
            roundToOneDecimal(halfStepped.coerceIn(1.0f, 59.0f))
        } else {
            null
        }
        val visceralFatStatus = visceralFat?.let { vfr ->
            when {
                vfr <= 9.5f -> MetricStatus.HEALTHY
                vfr <= 14.5f -> MetricStatus.HIGH
                else -> MetricStatus.ALERT
            }
        }

        // 11. Metabolic / Physiological Body Age (translational wellness proxy; adults >= 18 y only).
        // Compares Katch-McArdle BMR vs Mifflin-St Jeor reference and BF% vs Gallagher midpoint.
        val bodyAge = if (ageYears >= 18 && bmrExpected != null) {
            val deltaBmr = (bmrExpected - bmrRaw) / bmrExpected.coerceAtLeast(1.0f)
            val bfMidpoint = healthyBodyFatMidpoint(isMale, ageYears)
            val bodyAgeRaw = ageYears + (30.0f * deltaBmr) + (0.5f * (clampedBfPercent - bfMidpoint))
            bodyAgeRaw.roundToInt().coerceIn(ageYears - 15, ageYears + 15).coerceIn(18, 120)
        } else {
            null
        }

        return BodyComposition(
            bmi = bmi,
            bmiCategory = bmiCategory,
            bmiStatus = bmiStatus,
            bodyFatRate = bodyFatRate,
            bodyFatStatus = bodyFatStatus,
            fatMassKg = fatMassKg,
            fatMassStatus = fatMassStatus,
            skeletalMuscleRate = skeletalMuscleRate,
            skeletalMuscleKg = skeletalMuscleKg,
            skeletalMuscleStatus = skeletalMuscleStatus,
            muscleRate = muscleRate,
            muscleMassKg = muscleMassKg,
            muscleStatus = muscleStatus,
            waterRate = waterRate,
            waterMassKg = waterMassKg,
            waterStatus = waterStatus,
            visceralFat = visceralFat,
            visceralFatStatus = visceralFatStatus,
            boneMassKg = boneMassKg,
            boneMassStatus = boneMassStatus,
            bmrKcal = bmrKcal,
            bmrStatus = bmrStatus,
            proteinRate = proteinRate,
            proteinStatus = proteinStatus,
            obesityDegree = obesityDegree,
            obesityDegreeStatus = obesityDegreeStatus,
            bodyAge = bodyAge,
            leanMassKg = leanMassKg
        )
    }

    private fun computeBodyFatStatus(
        isMale: Boolean,
        ageYears: Int,
        bfPercent: Float
    ): MetricStatus {
        val (lowUpper, healthyUpper, highUpper) = bodyFatThresholds(isMale, ageYears)

        return when {
            bfPercent < lowUpper -> MetricStatus.LOW
            bfPercent < healthyUpper -> MetricStatus.HEALTHY
            bfPercent < highUpper -> MetricStatus.HIGH
            else -> MetricStatus.ALERT
        }
    }

    /**
     * Returns `(lowUpper, healthyUpper, highUpper)` body fat % thresholds for
     * Gallagher et al. (2000) / McCarthy et al. (2006).
     */
    internal fun bodyFatThresholds(isMale: Boolean, ageYears: Int): Triple<Float, Float, Float> =
        if (isMale) {
            when {
                ageYears < 18 -> Triple(10.0f, 20.0f, 25.0f)
                ageYears < 40 -> Triple(8.0f, 20.0f, 25.0f)
                ageYears < 60 -> Triple(11.0f, 22.0f, 28.0f)
                else -> Triple(13.0f, 25.0f, 30.0f)
            }
        } else {
            when {
                ageYears < 18 -> Triple(16.0f, 30.0f, 35.0f)
                ageYears < 40 -> Triple(21.0f, 33.0f, 39.0f)
                ageYears < 60 -> Triple(23.0f, 34.0f, 40.0f)
                else -> Triple(24.0f, 36.0f, 42.0f)
            }
        }

    /**
     * Computes the exact normal (healthy) reference ranges matching the thresholds used by
     * [calculate] for a given [profile] and optional [weightKg].
     */
    fun calculateNormalRanges(profile: UserProfile, weightKg: Float? = null): NormalRanges {
        val isMale = profile.gender == Gender.MALE
        val ageYears = profile.ageYears
        val heightCm = profile.heightCm
        val hasHeight = heightCm.isFinite() && heightCm > 0f
        val heightM = if (hasHeight) heightCm / 100.0f else 0f
        val hasWeight = weightKg != null && weightKg.isFinite() && weightKg > 0f
        val w = if (hasWeight) weightKg else 0f
        val pediatricScale = if (ageYears < 16) 0.85f else 1.0f

        val (bfLow, bfHealthyUpper, _) = bodyFatThresholds(isMale, ageYears)
        val bfHigh = roundToOneDecimal(bfHealthyUpper - 0.1f)

        val waterLow = if (isMale) 50.0f else 45.0f
        val waterHigh = if (isMale) 65.0f else 60.0f

        val smmMinPct = if (isMale) 37.0f else 28.0f
        val proteinMinPct = if (isMale) 13.5f else 12.0f

        val minSlmi = (if (isMale) 16.0f else 14.2f) * pediatricScale
        val muscleMinKg = if (hasHeight) roundToOneDecimal(minSlmi * heightM * heightM) else null
        val muscleMinPct = if (muscleMinKg != null && hasWeight) {
            roundToOneDecimal((muscleMinKg / w) * 100.0f)
        } else {
            null
        }

        val standardWeightKg = profile.standardWeightKg
        val ffmRef = standardWeightKg * (if (isMale) 0.82f else 0.74f)
        val bmcRef = 0.056f * ffmRef * pediatricScale
        val boneMinKg = if (bmcRef > 0f) roundToOneDecimal(bmcRef * 0.85f) else null

        val bmrExpected = if (hasWeight && hasHeight && ageYears > 0) {
            when {
                ageYears >= 18 -> {
                    val sexOffset = if (isMale) 5.0f else -161.0f
                    (10.0f * w) + (6.25f * heightCm) - (5.0f * ageYears) + sexOffset
                }
                ageYears >= 10 -> {
                    if (isMale) {
                        (17.686f * w) + 658.2f
                    } else {
                        (13.384f * w) + 692.6f
                    }
                }
                else -> null
            }
        } else {
            null
        }

        return NormalRanges(
            bmiMin = 18.5f,
            bmiMax = 24.9f,
            obesityDegreeMin = -15.9f,
            obesityDegreeMax = 13.2f,
            bodyFatMin = bfLow,
            bodyFatMax = bfHigh,
            fatMassMinKg = if (hasWeight) roundToOneDecimal(w * bfLow / 100.0f) else null,
            fatMassMaxKg = if (hasWeight) roundToOneDecimal(w * bfHigh / 100.0f) else null,
            visceralFatMax = 9.5f,
            skeletalMuscleMinPct = smmMinPct,
            skeletalMuscleMinKg = if (hasWeight) roundToOneDecimal(w * smmMinPct / 100.0f) else null,
            muscleMinPct = muscleMinPct,
            muscleMinKg = muscleMinKg,
            boneMassMinKg = boneMinKg,
            waterMinPct = waterLow,
            waterMaxPct = waterHigh,
            waterMinKg = if (hasWeight) roundToOneDecimal(w * waterLow / 100.0f) else null,
            waterMaxKg = if (hasWeight) roundToOneDecimal(w * waterHigh / 100.0f) else null,
            proteinMinPct = proteinMinPct,
            bmrMinKcal = bmrExpected?.let { roundToOneDecimal(it * 0.90f) },
            bmrMaxKcal = bmrExpected?.let { roundToOneDecimal(it * 1.10f) }
        )
    }

    private fun healthyBodyFatMidpoint(isMale: Boolean, ageYears: Int): Float = if (isMale) {
        when {
            ageYears < 40 -> 14.0f
            ageYears < 60 -> 16.5f
            else -> 19.0f
        }
    } else {
        when {
            ageYears < 40 -> 27.0f
            ageYears < 60 -> 28.5f
            else -> 30.0f
        }
    }

    private fun roundToOneDecimal(value: Float): Float {
        if (!value.isFinite()) return 0f
        return BigDecimal(value.toDouble()).setScale(1, RoundingMode.HALF_UP).toFloat()
    }

    private fun roundToTwoDecimals(value: Float): Float {
        if (!value.isFinite()) return 0f
        return BigDecimal(value.toDouble()).setScale(2, RoundingMode.HALF_UP).toFloat()
    }
}
