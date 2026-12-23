# Body Composition Calculation Algorithms

**Starting with v2.1.2**, OpenScaleApp applies a foot-to-foot → wrist-ankle geometry calibration factor (`0.80`) and automatically recalculates historical records on load/display using the current formula and user profile.

Starting with **v2.1.0**, **OpenScaleApp** replaces the reverse-engineered Chipsea/OKOK (`CsAlgoBuilder`) polynomials and hardcoded status labels with **peer-reviewed single-frequency (50 kHz) bioelectrical impedance analysis (BIA)** equations, 4-compartment (4C) mass-conservation identities, and sex- and age-adjusted clinical status thresholds.

Source implementations:
- [UserProfile.kt](../app/src/main/kotlin/com/openscaleapp/domain/model/UserProfile.kt) — `standardWeightKg`
- [BodyCompositionCalculator.kt](../app/src/main/kotlin/com/openscaleapp/domain/usecase/BodyCompositionCalculator.kt) — all 17 body composition metrics and `MetricStatus` thresholds
- [BodyCompositionCalculatorTest.kt](../app/src/test/kotlin/com/openscaleapp/domain/usecase/BodyCompositionCalculatorTest.kt) — reference vectors, boundary checks, and physiological invariants

---

## 1. Inputs, Validation & Resistance Guard

| Symbol | Source | Units | Validation |
|---|---|---|---|
| $W$ | `measurement.weightKg` | kg | finite and `> 0` |
| $Z$ | `measurement.impedanceOhm` | $\Omega$ (50 kHz) | finite and `> 0` (otherwise BIA outputs return `null`) |
| $H$ | `profile.heightCm` | cm ($H_m = H / 100$ m) | finite and `> 0` |
| $A$ | `profile.ageYears` | years | `> 0` for BIA calculations |
| $\text{sex}$ | `profile.gender` | `1` = Male, `0` = Female | enum |

If $W$ or $H$ is non-finite or $\le 0$, `bmi` returns `0f`, `bmiCategory = NORMAL`, `bmiStatus = HEALTHY`, and all BIA fields return `null`. If $W$ and $H$ are valid but $Z \le 0$, non-finite, or $A \le 0$, only BMI is computed and all BIA fields return `null`.

### Effective Resistance Guard & Foot-to-Foot Calibration ($R_{\text{eff}}$)
Chipsea/OKOK scales measure standing **foot-to-foot** impedance magnitude ($Z_{\text{ff}}$, commonly `~550–620 Ω` for adults, and frequently emitted as `0x1770` = `600.0 Ω` on some Chipsea firmware revisions), whereas Sun et al. (2003) and Janssen et al. (2000) were calibrated on supine tetrapolar **wrist-to-ankle** resistance ($R_{\text{wa}} \approx 460\text{–}490\ \Omega$ for a 178 cm / 76 kg male).

A geometry calibration factor `0.80` converts $Z_{\text{ff}}$ to equivalent $R_{\text{wa}}$ before clamping:

$$R_{\text{eff}} = \operatorname{clamp}\!\bigl(0.80 \cdot Z,\; 250.0,\; \max(250.0,\; \min(1100.0,\; 6.5 \cdot H))\bigr)$$

$$\text{RI} = \frac{H^2}{R_{\text{eff}}} \quad [\text{cm}^2/\Omega]$$

Sun et al. (2003) FFM equations contain both $+a(H^2 / R)$ and $+bR$, which reaches a non-monotonic minimum near $R_{\min} = \sqrt{a/b}\cdot H \approx 6.593\cdot H$. The clamp preserves strict monotonicity ($\partial\text{FFM}/\partial Z < 0$) and protects against short/open-circuit spikes. For $Z = 600.0\ \Omega$, $R_{\text{eff}} = 480.0\ \Omega$ (`BF% ≈ 21.7%`, `FFM ≈ 59.5 kg` for a 75.95 kg, 178 cm, 31 y male).

---

## 2. Equations & Dynamic Status Thresholds

Rounding uses `BigDecimal` with `RoundingMode.HALF_UP`.

### 2.1 Standard (Ideal) Weight — `UserProfile.standardWeightKg`
$$\text{SW} = 22.0 \cdot H_m^2 \quad (0\text{ if } H \le 0 \text{ or non-finite})$$
- **Reference:** WHO (2000), *Tech Rep Ser* 894; Peterson et al. (2016), *Am J Clin Nutr* 103(5):1197–1203.
- **Limitation:** Adult BMI midpoint; does not distinguish muscle mass from fat mass in athletes or users `< 18 y`.

### 2.2 BMI & Obesity Degree
- **BMI** (1 decimal): $\text{BMI} = W / H_m^2$
  - `< 18.5` → `UNDERWEIGHT` (`LOW`)
  - `18.5 .. < 25.0` → `NORMAL` (`HEALTHY`)
  - `25.0 .. < 30.0` → `OVERWEIGHT` (`OVERWEIGHT`)
  - `≥ 30.0` → `OBESE` (`ALERT`)
  - **Reference:** WHO (2000). *Limitation:* adult cutoffs applied to `< 18 y` without pediatric z-score percentiles.
- **Obesity Degree %** (1 decimal):
  $$\text{OD} = \frac{W - \text{SW}}{\text{SW}} \times 100$$
  - `obesityDegreeStatus` aligns 1:1 with `bmiStatus` to avoid boundary rounding drift.

### 2.3 Fat-Free Mass (FFM / Lean Mass), Body Fat % & Fat Mass
**Sun et al. (2003)** (*Am J Clin Nutr* 77:331–340; $N=1829$, ages 12–94 y, 4C criterion, $R^2=0.90\text{–}0.91$):

$$\text{FFM}_{\text{raw}} = \begin{cases}
-10.678 + 0.262\,W + 0.652\,\text{RI} + 0.015\,R_{\text{eff}}, & \text{Male} \\
-9.529 + 0.168\,W + 0.696\,\text{RI} + 0.016\,R_{\text{eff}}, & \text{Female}
\end{cases}$$

- **Body Fat %** (1 decimal): $\text{BF\%} = \operatorname{clamp}\!\bigl(\frac{W - \text{FFM}_{\text{raw}}}{W}\times 100,\; \text{BF}_{\min},\; 65.0\bigr)$, where $\text{BF}_{\min} = 3.0\%$ (Male) / $8.0\%$ (Female, ACSM essential-fat lower bound).
- **Fat Mass** (1 decimal): $\text{FM}_{\text{raw}} = W \cdot (\text{BF\%}/100)$.
- **Lean Mass (FFM)** (2 decimals): $\text{FFM} = W - \text{FM}_{\text{raw}}$ (exact mass conservation prior to rounding).
- **`bodyFatStatus` & `fatMassStatus`** — **Gallagher et al. (2000)** (*Am J Clin Nutr* 72:694–701) for adults ($\ge 18\text{ y}$) and **McCarthy et al. (2006)** (*Int J Obes*) approximation for `< 18 y`:

| Sex | Age (y) | `LOW` | `HEALTHY` | `HIGH` | `ALERT` |
|---|---|---|---|---|---|
| Male | `< 18` | `< 10%` | `10% .. < 20%` | `20% .. < 25%` | `≥ 25%` |
| Male | `18–39` | `< 8%` | `8% .. < 20%` | `20% .. < 25%` | `≥ 25%` |
| Male | `40–59` | `< 11%` | `11% .. < 22%` | `22% .. < 28%` | `≥ 28%` |
| Male | `≥ 60` | `< 13%` | `13% .. < 25%` | `25% .. < 30%` | `≥ 30%` |
| Female | `< 18` | `< 16%` | `16% .. < 30%` | `30% .. < 35%` | `≥ 35%` |
| Female | `18–39` | `< 21%` | `21% .. < 33%` | `33% .. < 39%` | `≥ 39%` |
| Female | `40–59` | `< 23%` | `23% .. < 34%` | `34% .. < 40%` | `≥ 40%` |
| Female | `≥ 60` | `< 24%` | `24% .. < 36%` | `36% .. < 42%` | `≥ 42%` |

- *Limitation:* Sun et al. (2003) is extrapolated for ages `< 12 y`.

### 2.4 Total Body Water (TBW)
**Sun et al. (2003)**, bounded to physiological FFM hydration $[0.55,\; 0.82]$ (**Wang et al., 1999**):

$$\text{TBW}_{\text{raw}} = \begin{cases}
1.20 + 0.45\,\text{RI} + 0.18\,W, & \text{Male} \\
3.75 + 0.45\,\text{RI} + 0.11\,W, & \text{Female}
\end{cases}$$

$$\text{TBW} = \operatorname{clamp}(\text{TBW}_{\text{raw}},\; 0.55\cdot\text{FFM},\; 0.82\cdot\text{FFM})$$

- **Water Mass** (`waterMassKg`, 1 decimal) and **Body Water %** (`waterRate = TBW / W * 100`, 1 decimal).
- **`waterStatus`** (**Watson et al., 1980; Chumlea et al., 2001**):
  - Male: `< 50%` `LOW`, `50% .. 65%` `HEALTHY`, `> 65%` `HIGH`
  - Female: `< 45%` `LOW`, `45% .. 60%` `HEALTHY`, `> 60%` `HIGH`
- *Limitation:* Extrapolated for ages `< 12 y`.

### 2.5 Bone Mineral Content (BMC)
4C molecular FFM model (**Wang et al., 1999**, *Am J Physiol* 276:E995–E1003; **Brožek et al., 1963**): osseous mineral averages `5.6%` of FFM (non-osseous mineral averages `1.2%` of FFM, total mineral = `6.8%` of FFM).

$$\text{BMC} = 0.056 \cdot \text{FFM} \quad (\text{1 decimal})$$

- **`boneMassStatus`**: relative to $\text{BMC}_{\text{ref}} = 0.056 \cdot (\text{SW} \cdot k_{\text{sex}}) \cdot k_{\text{ped}}$, where $k_{\text{sex}} = 0.82$ (M) / $0.74$ (F) and $k_{\text{ped}} = 0.85$ if $A < 16$ else $1.0$:
  - `BMC / BMC_ref < 0.85` → `LOW`
  - `0.85 .. 1.10` → `HEALTHY`
  - `> 1.10` → `PERFECT`
- *Limitation:* Single-frequency BIA cannot measure bone mineral density (BMD / DXA T-score or Z-score).

### 2.6 Soft Lean Mass (Muscle Mass & %)
3-compartment identity (**Heymsfield et al., 2015**):

$$\text{SLM} = \max(0,\; \text{FFM} - \text{BMC}) = 0.944 \cdot \text{FFM}$$

- **Muscle Mass** (`muscleMassKg`, 1 decimal) and **Muscle %** (`muscleRate = SLM / W * 100`, 1 decimal).
- **`muscleStatus`** via height-normalized Soft Lean Mass Index $\text{SLMI} = \text{SLM} / H_m^2$ (**Schutz et al., 2002**, *Int J Obes* 26:953–960; **ESPEN Cederholm et al., 2015**, *Clin Nutr* 34:335–340; scaled by $k_{\text{ped}} = 0.85$ for $A < 16$):
  - Male: `< 16.0 × k_ped` `LOW`, `≤ 18.7 × k_ped` `HEALTHY`, `> 18.7 × k_ped` `PERFECT`
  - Female: `< 14.2 × k_ped` `LOW`, `≤ 15.9 × k_ped` `HEALTHY`, `> 15.9 × k_ped` `PERFECT`

### 2.7 Skeletal Muscle Mass (SMM) & %
**Janssen et al. (2000)** (*J Appl Physiol* 89:465–471; MRI-validated, $R^2=0.86$):

$$\text{SMM} = \operatorname{clamp}\bigl(0.401\,\text{RI} + 3.825\,\text{sex} - 0.071\,A + 5.102,\; 0,\; \text{SLM}\bigr)$$

- **Skeletal Muscle Mass** (`skeletalMuscleKg`, 1 decimal) and **Skeletal Muscle %** (`skeletalMuscleRate = SMM / W * 100`, 1 decimal).
- **`skeletalMuscleStatus`** — NHANES III sarcopenia cutoffs (**Janssen et al., 2002**, *J Am Geriatr Soc* 50:889–896):
  - Male: `< 31%` `ALERT`, `31% .. < 37%` `LOW`, `37% .. < 44%` `HEALTHY`, `≥ 44%` `PERFECT`
  - Female: `< 22%` `ALERT`, `22% .. < 28%` `LOW`, `28% .. < 35%` `HEALTHY`, `≥ 35%` `PERFECT`
- *Limitation:* Validated for adults $\ge 18\text{ y}$; extrapolated for `< 18 y`.

### 2.8 Body Protein %
4C molecular mass conservation (**Wang et al., 1999**): subtracting TBW and total mineral (`6.8%` FFM = `5.6%` osseous + `1.2%` non-osseous) from FFM:

$$\text{ProteinMass} = \max(0,\; 0.932 \cdot \text{FFM} - \text{TBW}), \qquad \text{Protein\%} = \frac{\text{ProteinMass}}{W} \times 100$$

- **`proteinStatus`** (1 decimal):
  - Male: `< 13.5%` `LOW`, `13.5% .. 18.0%` `HEALTHY`, `> 18.0%` `PERFECT`
  - Female: `< 12.0%` `LOW`, `12.0% .. 16.0%` `HEALTHY`, `> 16.0%` `PERFECT`

### 2.9 Basal Metabolic Rate (BMR)
**Katch-McArdle (1996) / Cunningham (1980)** using BIA-derived FFM (1 decimal):

$$\text{BMR} = 370.0 + 21.6 \cdot \text{FFM} \quad [\text{kcal/day}]$$

- **`bmrStatus`**: $\pm 10\%$ agreement band (**Frankenfield et al., 2005**, *J Am Diet Assoc*) against predicted $\text{BMR}_{\text{exp}}$:
  - Adults ($A \ge 18$): **Mifflin-St Jeor (1990)** (*Am J Clin Nutr* 51:241–247): $10W + 6.25H - 5A + (+5\text{ M} \;/\; -161\text{ F})$
  - Adolescents ($10 \le A < 18$): **Schofield / FAO/WHO/UNU (1985)**: $17.686W + 658.2$ (M) / $13.384W + 692.6$ (F)
  - Children ($A < 10$): `bmrStatus = null`
  - Thresholds: `BMR / BMR_exp < 0.90` → `LOW`, `0.90 .. 1.10` → `HEALTHY`, `> 1.10` → `HIGH`.

### 2.10 Visceral Fat Index *(Screening Proxy)*
- Returned as **`null`** for $A < 18$.
- For adults ($A \ge 18$), estimated on the `1.0–59.0` scale ($\approx \text{VFA} / 10\text{ cm}^2$), rounded to nearest `0.5`, using the 1-decimal `bmi`, clamped `BF%`, and age:

$$\text{VFR}_{\text{raw}} = \begin{cases}
0.40\,\text{BMI} + 0.15\,\text{BF\%} + 0.08\,A - 6.5, & \text{Male} \\
0.32\,\text{BMI} + 0.10\,\text{BF\%} + 0.06\,A - 6.0, & \text{Female}
\end{cases}$$

- **`visceralFatStatus`**: `≤ 9.5` `HEALTHY`, `10.0 .. 14.5` `HIGH`, `≥ 15.0` `ALERT`.
- *Limitation:* Statistical screening proxy only — true visceral adipose tissue (VAT) requires CT, MRI, DXA, or waist circumference.

### 2.11 Metabolic / Physiological Body Age *(Wellness Proxy)*
- Returned as **`null`** for $A < 18$.
- For adults ($A \ge 18$), compares Katch-McArdle BMR against Mifflin-St Jeor $\text{BMR}_{\text{exp}}$ and `BF%` against the Gallagher healthy midpoint ($\text{BF}_{\text{mid}}$: M `14.0` / `16.5` / `19.0`, F `27.0` / `28.5` / `30.0` for `18–39` / `40–59` / `≥ 60`):

$$\text{BodyAge} = \operatorname{round}\!\left(A + 30.0 \cdot \frac{\text{BMR}_{\text{exp}} - \text{BMR}}{\max(\text{BMR}_{\text{exp}}, 1.0)} + 0.5 \cdot (\text{BF\%} - \text{BF}_{\text{mid}})\right)$$

- Sequentially clamped to $[A - 15,\; A + 15]$ and then $[18,\; 120]$.
- *Limitation:* No universal clinical definition exists for "metabolic age".

---

## 3. Conservation & Consistency Invariants

1. **2-compartment conservation:** $\text{FM}_{\text{raw}} + \text{FFM}_{\text{raw}} = W$ (within `±0.055 kg` after rounding).
2. **3-compartment consistency:** $\text{SLM} + \text{BMC} = \text{FFM}$ and $0 \le \text{SMM} \le \text{SLM} \le \text{FFM}$.
3. **4-compartment hydration & protein consistency:** $\text{TBW} + 0.068\cdot\text{FFM} \le \text{FFM}$ and $\text{ProteinMass} = 0.932\cdot\text{FFM} - \text{TBW} \ge 0$.
4. **Monotonicity:** Increasing $Z$ (within the valid resistance window) strictly decreases $\text{FFM}$ and increases $\text{BF\%}$.
5. **No silent placeholders:** Adult-only indices (`visceralFat`, `bodyAge`) return `null` below 18 years; `bmrStatus` returns `null` below 10 years.

Verified empirically across a grid of **13,728** input combinations (ages `1–120`, heights `10–250 cm`, weights `10–220 kg`, impedance `0–2000 Ω`, `NaN`, `+Inf`, both sexes): 0 exceptions, 0 `NaN`/`Infinity`, 0 conservation or monotonicity violations.

---

## 4. Hardware & Methodological Limitations (50 kHz Foot-to-Foot BIA)

1. **Magnitude-only impedance ($|Z|$):** Chipsea/OKOK `0xC0` packets transmit 50 kHz impedance magnitude without phase angle or reactance $X_c$. At typical human phase angles ($5^\circ\text{–}7^\circ$), $R = Z\cos\phi \approx Z$ within `< 0.7%`.
2. **Foot-to-foot vs. wrist-ankle path:** Sun et al. (2003) and Janssen et al. (2000) were calibrated on supine tetrapolar wrist-ankle measurements. Standing foot-to-foot $Z$ correlates strongly with FFM and TBW ($r \approx 0.85\text{–}0.95$; Nuñez et al., 1997; Jebb et al., 2000), but may introduce individual bias with upper/lower-body muscle disproportion, hydration shifts, or dry plantar skin.
3. **Non-diagnostic estimates:** Results are intended for personal trend tracking rather than clinical diagnosis.

---

## 5. References

1. **WHO Consultation on Obesity (2000).** *Obesity: preventing and managing the global epidemic.* WHO Technical Report Series 894.
2. **Peterson CM et al. (2016).** Universal equation for estimating ideal body weight and body weight at any BMI. *Am J Clin Nutr* 103(5):1197–1203.
3. **Sun SS et al. (2003).** Development of bioelectrical impedance analysis prediction equations for body composition with the use of a multicomponent model for use in epidemiologic surveys. *Am J Clin Nutr* 77(2):331–340.
4. **Gallagher D et al. (2000).** Healthy percentage body fat ranges: an approach for developing guidelines based on body mass index. *Am J Clin Nutr* 72(3):694–701.
5. **McCarthy HD et al. (2006).** Body fat reference curves for children. *Int J Obes* 30(4):598–602.
6. **Wang Z et al. (1999).** Hydration of fat-free body mass: review and critique of a classic body-composition constant. *Am J Physiol* 276(6):E995–E1003.
7. **Brožek J et al. (1963).** Densitometric analysis of body composition: revision of some quantitative assumptions. *Ann N Y Acad Sci* 110:113–140.
8. **Heymsfield SB et al. (2015).** Skeletal muscle mass and quality: evolution of modern measurement concepts in the context of sarcopenia. *Proc Nutr Soc* 74(4):355–366.
9. **Schutz Y et al. (2002).** Fat-free mass index and fat mass index percentiles in Caucasians aged 18–98 y. *Int J Obes* 26(7):953–960.
10. **Cederholm T et al. (2015).** Diagnostic criteria for malnutrition — An ESPEN Consensus Statement. *Clin Nutr* 34(3):335–340.
11. **Janssen I et al. (2000).** Estimation of skeletal muscle mass by bioelectrical impedance analysis. *J Appl Physiol* 89(2):465–471.
12. **Janssen I et al. (2002).** Low relative skeletal muscle mass (sarcopenia) in older persons is associated with functional impairment and physical disability. *J Am Geriatr Soc* 50(5):889–896.
13. **Watson PE et al. (1980).** Total body water volumes for adult males and females estimated from simple anthropometric measurements. *Am J Clin Nutr* 33(1):27–39.
14. **Chumlea WC et al. (2001).** Body composition estimates from NHANES III bioelectrical impedance data. *Int J Obes* 25(8):1112–1121.
15. **Katch FI, McArdle WD (1996) / Cunningham JJ (1980).** A reanalysis of the factors influencing basal metabolic rate in normal adults. *Am J Clin Nutr* 33(11):2372–2374.
16. **Mifflin MD et al. (1990).** A new predictive equation for resting energy expenditure in healthy individuals. *Am J Clin Nutr* 51(2):241–247.
17. **Schofield WN (1985).** Predicting basal metabolic rate, new standards and review of previous work. *Hum Nutr Clin Nutr* 39(Suppl 1):5–41.
18. **Frankenfield D et al. (2005).** Comparison of predictive equations for resting metabolic rate in healthy nonobese and obese adults. *J Am Diet Assoc* 105(5):775–789.
19. **Nuñez C et al. (1997).** Bioimpedance analysis: evaluation of leg-to-leg system based on pressure contact foot-pad electrodes. *Med Sci Sports Exerc* 29(4):524–531.
20. **Jebb SA et al. (2000).** Evaluation of the novel Tanita body-fat analyser to measure body composition by comparison with a four-compartment model. *Br J Nutr* 83(2):115–122.
