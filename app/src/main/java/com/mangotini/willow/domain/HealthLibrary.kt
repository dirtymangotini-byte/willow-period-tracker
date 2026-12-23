package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings

/** A public health source shown in the app as a text link. */
data class HealthSource(val title: String, val url: String)

/** One short, bundled article. No network is used to read it. */
data class HealthArticle(
    val id: String,
    val title: String,
    val summary: String,
    val paragraphs: List<String>,
    val sources: List<HealthSource>
)

/**
 * The offline health library. Every article is written in plain language and stays on the phone.
 * Figures are only included where they can be checked against the listed public health source.
 * Nothing here is medical advice.
 */
object HealthLibrary {

    val DISCLAIMER: String
        get() = AppStrings.get(R.string.health_disclaimer)

    private fun src(titleRes: Int, url: String): HealthSource =
        HealthSource(AppStrings.get(titleRes), url)

    // Public health sources. Links open in the phone's browser only when the user taps them.
    val nhsPeriods: HealthSource
        get() = src(R.string.health_src_nhs_periods, "https://www.nhs.uk/conditions/periods/")
    val nhsHeavyPeriods: HealthSource
        get() = src(R.string.health_src_nhs_heavy_periods, "https://www.nhs.uk/conditions/heavy-periods/")
    val nhsPms: HealthSource
        get() = src(R.string.health_src_nhs_pms, "https://www.nhs.uk/conditions/pre-menstrual-syndrome/")
    val nhsPeriodPain: HealthSource
        get() = src(R.string.health_src_nhs_period_pain, "https://www.nhs.uk/conditions/period-pain/")
    val nhsContraception: HealthSource
        get() = src(R.string.health_src_nhs_contraception, "https://www.nhs.uk/contraception/")
    val nhsTrying: HealthSource
        get() = src(R.string.health_src_nhs_trying, "https://www.nhs.uk/pregnancy/trying-for-a-baby/")
    val nhsMenopause: HealthSource
        get() = src(R.string.health_src_nhs_menopause, "https://www.nhs.uk/conditions/menopause/")
    val nhsPcos: HealthSource
        get() = src(
            R.string.health_src_nhs_pcos,
            "https://www.nhs.uk/conditions/polycystic-ovary-syndrome-pcos/"
        )
    val nhsEndometriosis: HealthSource
        get() = src(R.string.health_src_nhs_endometriosis, "https://www.nhs.uk/conditions/endometriosis/")
    val nhsFibroids: HealthSource
        get() = src(R.string.health_src_nhs_fibroids, "https://www.nhs.uk/conditions/fibroids/")
    val nhsAnaemia: HealthSource
        get() = src(R.string.health_src_nhs_anaemia, "https://www.nhs.uk/conditions/iron-deficiency-anaemia/")
    val niceHeavyBleeding: HealthSource
        get() = src(R.string.health_src_nice_heavy_bleeding, "https://www.nice.org.uk/guidance/ng88")
    val niceMenopause: HealthSource
        get() = src(R.string.health_src_nice_menopause, "https://www.nice.org.uk/guidance/ng23")
    val acogAbnormalBleeding: HealthSource
        get() = src(
            R.string.health_src_acog_abnormal_bleeding,
            "https://www.acog.org/womens-health/faqs/abnormal-uterine-bleeding"
        )
    val acogDysmenorrhea: HealthSource
        get() = src(
            R.string.health_src_acog_dysmenorrhea,
            "https://www.acog.org/womens-health/faqs/dysmenorrhea"
        )
    val acogObesityPcos: HealthSource
        get() = src(
            R.string.health_src_acog_obesity_pcos,
            "https://www.acog.org/womens-health/faqs/polycystic-ovary-syndrome-pcos"
        )
    val acogPerimenopause: HealthSource
        get() = src(R.string.health_src_acog_perimenopause, "https://www.acog.org/womens-health/faqs/perimenopause")
    val whoContraception: HealthSource
        get() = src(
            R.string.health_src_who_contraception,
            "https://www.who.int/news-room/fact-sheets/detail/family-planning-contraception"
        )

    private fun article(
        id: String,
        titleRes: Int,
        summaryRes: Int,
        paragraphRes: List<Int>,
        sources: () -> List<HealthSource>
    ): HealthArticle = HealthArticle(
        id = id,
        title = AppStrings.get(titleRes),
        summary = AppStrings.get(summaryRes),
        paragraphs = paragraphRes.map { AppStrings.get(it) },
        sources = sources()
    )

    val articles: List<HealthArticle>
        get() = listOf(
            article(
                "cycle",
                R.string.health_cycle_title,
                R.string.health_cycle_summary,
                listOf(
                    R.string.health_cycle_p1,
                    R.string.health_cycle_p2,
                    R.string.health_cycle_p3,
                    R.string.health_cycle_p4,
                    R.string.health_cycle_p5,
                    R.string.health_cycle_p6
                )
            ) { listOf(nhsPeriods, acogPerimenopause) },
            article(
                "normal-range",
                R.string.health_normal_range_title,
                R.string.health_normal_range_summary,
                listOf(
                    R.string.health_normal_range_p1,
                    R.string.health_normal_range_p2,
                    R.string.health_normal_range_p3,
                    R.string.health_normal_range_p4,
                    R.string.health_normal_range_p5,
                    R.string.health_normal_range_p6
                )
            ) { listOf(nhsPeriods, nhsHeavyPeriods, acogAbnormalBleeding) },
            article(
                "symptoms",
                R.string.health_symptoms_title,
                R.string.health_symptoms_summary,
                listOf(
                    R.string.health_symptoms_p1,
                    R.string.health_symptoms_p2,
                    R.string.health_symptoms_p3,
                    R.string.health_symptoms_p4,
                    R.string.health_symptoms_p5,
                    R.string.health_symptoms_p6
                )
            ) { listOf(nhsPeriods, nhsPms, acogDysmenorrhea) },
            article(
                "pms-pmdd",
                R.string.health_pms_pmdd_title,
                R.string.health_pms_pmdd_summary,
                listOf(
                    R.string.health_pms_pmdd_p1,
                    R.string.health_pms_pmdd_p2,
                    R.string.health_pms_pmdd_p3,
                    R.string.health_pms_pmdd_p4,
                    R.string.health_pms_pmdd_p5,
                    R.string.health_pms_pmdd_p6
                )
            ) { listOf(nhsPms, acogDysmenorrhea) },
            article(
                "contraception",
                R.string.health_contraception_title,
                R.string.health_contraception_summary,
                listOf(
                    R.string.health_contraception_p1,
                    R.string.health_contraception_p2,
                    R.string.health_contraception_p3,
                    R.string.health_contraception_p4,
                    R.string.health_contraception_p5,
                    R.string.health_contraception_p6
                )
            ) { listOf(nhsContraception, whoContraception) },
            article(
                "fertility",
                R.string.health_fertility_title,
                R.string.health_fertility_summary,
                listOf(
                    R.string.health_fertility_p1,
                    R.string.health_fertility_p2,
                    R.string.health_fertility_p3,
                    R.string.health_fertility_p4,
                    R.string.health_fertility_p5,
                    R.string.health_fertility_p6
                )
            ) { listOf(nhsTrying, whoContraception, nhsPeriods) },
            article(
                "see-gp",
                R.string.health_see_gp_title,
                R.string.health_see_gp_summary,
                listOf(
                    R.string.health_see_gp_p1,
                    R.string.health_see_gp_p2,
                    R.string.health_see_gp_p3,
                    R.string.health_see_gp_p4,
                    R.string.health_see_gp_p5,
                    R.string.health_see_gp_p6,
                    R.string.health_see_gp_p7,
                    R.string.health_note_not_medical
                )
            ) { listOf(nhsHeavyPeriods, nhsPeriods, niceHeavyBleeding, acogAbnormalBleeding) },
            article(
                "pcos-endometriosis-fibroids",
                R.string.health_pcos_endometriosis_fibroids_title,
                R.string.health_pcos_endometriosis_fibroids_summary,
                listOf(
                    R.string.health_pcos_endometriosis_fibroids_p1,
                    R.string.health_pcos_endometriosis_fibroids_p2,
                    R.string.health_pcos_endometriosis_fibroids_p3,
                    R.string.health_pcos_endometriosis_fibroids_p4,
                    R.string.health_note_not_medical
                )
            ) { listOf(nhsPcos, nhsEndometriosis, nhsFibroids, acogObesityPcos, acogDysmenorrhea) },
            article(
                "perimenopause",
                R.string.health_perimenopause_title,
                R.string.health_perimenopause_summary,
                listOf(
                    R.string.health_perimenopause_p1,
                    R.string.health_perimenopause_p2,
                    R.string.health_perimenopause_p3,
                    R.string.health_perimenopause_p4,
                    R.string.health_perimenopause_p5,
                    R.string.health_note_not_medical
                )
            ) { listOf(nhsMenopause, niceMenopause, acogPerimenopause) },
            article(
                "iron-tiredness",
                R.string.health_iron_tiredness_title,
                R.string.health_iron_tiredness_summary,
                listOf(
                    R.string.health_iron_tiredness_p1,
                    R.string.health_iron_tiredness_p2,
                    R.string.health_iron_tiredness_p3,
                    R.string.health_iron_tiredness_p4,
                    R.string.health_iron_tiredness_p5,
                    R.string.health_note_not_medical
                )
            ) { listOf(nhsAnaemia, nhsHeavyPeriods) },
            article(
                "what-your-data-can-tell-you",
                R.string.health_what_your_data_can_tell_you_title,
                R.string.health_what_your_data_can_tell_you_summary,
                listOf(
                    R.string.health_what_your_data_can_tell_you_p1,
                    R.string.health_what_your_data_can_tell_you_p2,
                    R.string.health_what_your_data_can_tell_you_p3,
                    R.string.health_what_your_data_can_tell_you_p4,
                    R.string.health_what_your_data_can_tell_you_p5,
                    R.string.health_note_not_medical
                )
            ) { listOf(nhsPeriods, acogAbnormalBleeding, niceHeavyBleeding) }
        )

    fun articleById(id: String): HealthArticle? = articles.firstOrNull { it.id == id }

    val allSources: List<HealthSource>
        get() = listOf(
            nhsPeriods, nhsHeavyPeriods, nhsPms, nhsPeriodPain, nhsContraception, nhsTrying, nhsMenopause,
            nhsPcos, nhsEndometriosis, nhsFibroids, nhsAnaemia, niceHeavyBleeding, niceMenopause,
            acogAbnormalBleeding, acogDysmenorrhea, acogObesityPcos, acogPerimenopause, whoContraception
        )
}
