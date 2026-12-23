package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate

data class HealthTip(val title: String, val body: String)

/** Short, general well-being tips. Not medical advice. One tip is picked per phase, per day. */
object Tips {

    private fun tip(titleRes: Int, bodyRes: Int): HealthTip =
        HealthTip(AppStrings.get(titleRes), AppStrings.get(bodyRes))

    private fun period(): List<HealthTip> = listOf(
        tip(R.string.tips_period_1_title, R.string.tips_period_1_body),
        tip(R.string.tips_period_2_title, R.string.tips_period_2_body),
        tip(R.string.tips_period_3_title, R.string.tips_period_3_body),
        tip(R.string.tips_period_4_title, R.string.tips_period_4_body),
        tip(R.string.tips_period_5_title, R.string.tips_period_5_body)
    )

    private fun follicular(): List<HealthTip> = listOf(
        tip(R.string.tips_follicular_1_title, R.string.tips_follicular_1_body),
        tip(R.string.tips_follicular_2_title, R.string.tips_follicular_2_body),
        tip(R.string.tips_follicular_3_title, R.string.tips_follicular_3_body),
        tip(R.string.tips_follicular_4_title, R.string.tips_follicular_4_body),
        tip(R.string.tips_follicular_5_title, R.string.tips_follicular_5_body)
    )

    private fun ovulation(): List<HealthTip> = listOf(
        tip(R.string.tips_ovulation_1_title, R.string.tips_ovulation_1_body),
        tip(R.string.tips_ovulation_2_title, R.string.tips_ovulation_2_body),
        tip(R.string.tips_ovulation_3_title, R.string.tips_ovulation_3_body),
        tip(R.string.tips_ovulation_4_title, R.string.tips_ovulation_4_body),
        tip(R.string.tips_ovulation_5_title, R.string.tips_ovulation_5_body)
    )

    private fun luteal(): List<HealthTip> = listOf(
        tip(R.string.tips_luteal_1_title, R.string.tips_luteal_1_body),
        tip(R.string.tips_luteal_2_title, R.string.tips_luteal_2_body),
        tip(R.string.tips_luteal_3_title, R.string.tips_luteal_3_body),
        tip(R.string.tips_luteal_4_title, R.string.tips_luteal_4_body),
        tip(R.string.tips_luteal_5_title, R.string.tips_luteal_5_body)
    )

    fun forPhase(phase: Phase, date: LocalDate): HealthTip {
        val list = when (phase) {
            Phase.PERIOD -> period()
            Phase.FOLLICULAR -> follicular()
            Phase.OVULATION -> ovulation()
            Phase.LUTEAL -> luteal()
        }
        val index = Math.floorMod(date.toEpochDay(), list.size.toLong()).toInt()
        return list[index]
    }
}
