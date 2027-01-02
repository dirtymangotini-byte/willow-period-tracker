package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Where a pregnancy date comes from. Each method shows who gives authority for the date. */
enum class DatingAuthority(private val labelRes: Int) {
    CLINICIAN(R.string.preg_auth_clinician),
    USER(R.string.preg_auth_user),
    ART(R.string.preg_auth_art);

    val label: String get() = AppStrings.get(labelRes)
}

/** The five dating methods Willow accepts. */
enum class DatingMethod(
    val authority: DatingAuthority,
    /** Days added to the input date to get the due date. Null means the input is already the EDD. */
    val offsetDays: Long?,
    private val labelRes: Int,
    private val ruleRes: Int
) {
    CLINICIAN_EDD(DatingAuthority.CLINICIAN, null, R.string.preg_method_clinician, R.string.preg_rule_clinician),
    LMP(DatingAuthority.USER, 280L, R.string.preg_method_lmp, R.string.preg_rule_lmp),
    CONCEPTION(DatingAuthority.USER, 266L, R.string.preg_method_conception, R.string.preg_rule_conception),
    IVF_DAY3(DatingAuthority.ART, 263L, R.string.preg_method_ivf3, R.string.preg_rule_ivf3),
    IVF_DAY5(DatingAuthority.ART, 261L, R.string.preg_method_ivf5, R.string.preg_rule_ivf5);

    val label: String get() = AppStrings.get(labelRes)
    /** Short line that shows the date rule, e.g. transfer date plus 263 days. */
    val rule: String get() = AppStrings.get(ruleRes)

    /** True when Willow works out the due date from a logged start date. */
    val isProvisional: Boolean get() = this != CLINICIAN_EDD

    /** True when the due date is borrowed from a clinician and not worked out by Willow. */
    val isBorrowed: Boolean get() = this == CLINICIAN_EDD

    companion object {
        fun fromName(name: String?): DatingMethod = entries.firstOrNull { it.name == name } ?: LMP
    }
}

/** Result of dating a pregnancy. Provisional = worked out by Willow; borrowed = from a clinician. */
data class PregnancyDating(
    val method: DatingMethod,
    val inputDate: LocalDate,
    val dueDate: LocalDate,
    val authority: DatingAuthority,
    val provisional: Boolean,
    val borrowed: Boolean
) {
    val statusLabel: String
        get() = AppStrings.get(if (provisional) R.string.preg_date_provisional else R.string.preg_date_borrowed)
}

object PregnancyDatingCalc {
    const val MIN_YEAR = 2020
    const val MAX_YEAR = 2100

    /**
     * Works out the due date for [method] from [inputDate]: the clinician EDD itself, LMP plus
     * 280 days, conception plus 266 days, IVF day-3 transfer plus 263 days or IVF day-5 transfer
     * plus 261 days. Returns null for a date outside a plausible range.
     */
    fun date(method: DatingMethod, inputDate: LocalDate): PregnancyDating? {
        if (inputDate.year !in MIN_YEAR..MAX_YEAR) return null
        val due = when (method.offsetDays) {
            null -> inputDate
            else -> inputDate.plusDays(method.offsetDays)
        }
        if (due.year !in MIN_YEAR..MAX_YEAR) return null
        return PregnancyDating(
            method = method,
            inputDate = inputDate,
            dueDate = due,
            authority = method.authority,
            provisional = method.isProvisional,
            borrowed = method.isBorrowed
        )
    }

    /** Days from today to the due date. Negative when the due date has passed. */
    fun daysToGo(dueDate: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, dueDate)
}

/** One original week line for a pregnancy week. Current week only is shown on Today. */
object PregnancyWeeks {
    const val LAST_WEEK = 40

    private val lines = listOf(
        R.string.preg_wk_1, R.string.preg_wk_2, R.string.preg_wk_3, R.string.preg_wk_4,
        R.string.preg_wk_5, R.string.preg_wk_6, R.string.preg_wk_7, R.string.preg_wk_8,
        R.string.preg_wk_9, R.string.preg_wk_10, R.string.preg_wk_11, R.string.preg_wk_12,
        R.string.preg_wk_13, R.string.preg_wk_14, R.string.preg_wk_15, R.string.preg_wk_16,
        R.string.preg_wk_17, R.string.preg_wk_18, R.string.preg_wk_19, R.string.preg_wk_20,
        R.string.preg_wk_21, R.string.preg_wk_22, R.string.preg_wk_23, R.string.preg_wk_24,
        R.string.preg_wk_25, R.string.preg_wk_26, R.string.preg_wk_27, R.string.preg_wk_28,
        R.string.preg_wk_29, R.string.preg_wk_30, R.string.preg_wk_31, R.string.preg_wk_32,
        R.string.preg_wk_33, R.string.preg_wk_34, R.string.preg_wk_35, R.string.preg_wk_36,
        R.string.preg_wk_37, R.string.preg_wk_38, R.string.preg_wk_39, R.string.preg_wk_40
    )

    /** The line for [week]. Weeks after 40 reuse week 40. */
    fun lineFor(week: Int): String {
        val index = (week - 1).coerceIn(0, lines.lastIndex)
        return AppStrings.get(lines[index])
    }

    val all: List<Pair<Int, String>> get() = (1..LAST_WEEK).map { it to lineFor(it) }
}
