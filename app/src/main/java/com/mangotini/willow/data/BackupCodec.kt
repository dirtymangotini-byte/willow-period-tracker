package com.mangotini.willow.data

import com.mangotini.willow.domain.DayLog
import org.json.JSONArray
import org.json.JSONObject

/** Turns all local data into a readable JSON backup file. */
object BackupCodec {

    const val FORMAT = "willow-backup"
    const val VERSION = 1

    fun encode(profile: UserProfile, reminders: ReminderSettings, logs: List<DayLog>): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)

        root.put(
            "profile",
            JSONObject().apply {
                put("goal", profile.goal.name)
                put("lastPeriodStart", profile.lastPeriodStart.toString())
                put("averageCycleLength", profile.averageCycleLength)
                put("periodLength", profile.periodLength)
                put("lutealPhase", profile.lutealPhase)
            }
        )

        root.put(
            "reminders",
            JSONObject().apply {
                put("dailyLogEnabled", reminders.dailyLogEnabled)
                put("dailyLogMinutes", reminders.dailyLogMinutes)
                put("periodEnabled", reminders.periodEnabled)
                put("periodDaysBefore", reminders.periodDaysBefore)
            }
        )

        val logArray = JSONArray()
        for (log in logs.sortedBy { it.date }) {
            logArray.put(
                JSONObject().apply {
                    put("date", log.date.toString())
                    put("flow", log.flow?.name ?: JSONObject.NULL)
                    put("symptoms", JSONArray(log.symptoms.toList()))
                    put("moods", JSONArray(log.moods.toList()))
                    put("discharge", log.discharge ?: JSONObject.NULL)
                    put("sex", log.sex ?: JSONObject.NULL)
                    put("waterMl", log.waterMl ?: JSONObject.NULL)
                    put("temperatureC", log.temperatureC ?: JSONObject.NULL)
                    put("weightKg", log.weightKg ?: JSONObject.NULL)
                    put("note", log.note)
                }
            )
        }
        root.put("logs", logArray)
        return root.toString(2)
    }

    fun backupFileName(today: java.time.LocalDate): String = "willow-backup-${today}.json"
}
