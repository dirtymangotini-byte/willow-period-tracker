package com.mangotini.willow.domain

import java.time.LocalDate

data class HealthTip(val title: String, val body: String)

/** Short, general well-being tips. Not medical advice. One tip is picked per phase, per day. */
object Tips {

    private val period = listOf(
        HealthTip("Be kind to your energy", "Energy often dips on heavy days. Plan less and rest more if you can."),
        HealthTip("Keep warm", "A warm bath, hot water bottle or warm drink can ease cramp discomfort."),
        HealthTip("Iron-friendly meals", "Dark leafy greens, beans and lean meat help replace what you lose during a period."),
        HealthTip("Gentle movement", "A slow walk or easy stretching can ease aches. Hard workouts can wait a day."),
        HealthTip("Hydrate", "Drinking water through the day can ease bloating and headaches.")
    )

    private val follicular = listOf(
        HealthTip("Ride the energy wave", "After your period, energy often rises. It is a good time for bigger projects."),
        HealthTip("Strength and cardio", "Many people feel strongest in this phase. Try a workout you enjoy."),
        HealthTip("Fresh food", "Fill half your plate with vegetables and add a source of protein."),
        HealthTip("Build the habit", "Use this steady phase to set a sleep and movement routine you can keep."),
        HealthTip("Plan ahead", "Look at the weeks ahead and put important plans on days you expect to feel best.")
    )

    private val ovulation = listOf(
        HealthTip("Your fertile window", "The five days before ovulation and ovulation day are the most fertile days."),
        HealthTip("Notice the signs", "Cervical mucus can look clear and slippery, like raw egg white, near ovulation."),
        HealthTip("Trying to conceive?", "Regular sex every one to two days across the fertile window gives the best chance."),
        HealthTip("Stay hydrated", "Water helps every system, and discharge can be easier to read when you drink enough."),
        HealthTip("Peak social energy", "If you feel more outgoing now, make time for people you enjoy.")
    )

    private val luteal = listOf(
        HealthTip("Slow down a little", "In the second half of your cycle, rest and gentler plans can feel better."),
        HealthTip("Steady blood sugar", "Whole grains, nuts and regular meals can help with cravings and mood swings."),
        HealthTip("Ease PMS", "Less caffeine and alcohol, more sleep and gentle walks can soften PMS symptoms."),
        HealthTip("Name the feeling", "Mood swings are common before a period. Writing a line in your log can help."),
        HealthTip("Prepare for your period", "Keep a spare pad, tampon or cup in your bag as your period gets close.")
    )

    fun forPhase(phase: Phase, date: LocalDate): HealthTip {
        val list = when (phase) {
            Phase.PERIOD -> period
            Phase.FOLLICULAR -> follicular
            Phase.OVULATION -> ovulation
            Phase.LUTEAL -> luteal
        }
        val index = Math.floorMod(date.toEpochDay(), list.size.toLong()).toInt()
        return list[index]
    }
}
