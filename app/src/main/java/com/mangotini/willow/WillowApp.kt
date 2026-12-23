package com.mangotini.willow

import android.app.Application
import android.content.Context
import com.mangotini.willow.data.DayLogDao
import com.mangotini.willow.data.ProfileRepository
import com.mangotini.willow.data.WillowDatabase
import com.mangotini.willow.notifications.Reminders

class AppContainer(context: Context) {
    val database: WillowDatabase = WillowDatabase.build(context)
    val logDao: DayLogDao = database.logDao()
    val repository: ProfileRepository = ProfileRepository(context)
}

class WillowApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Reminders.ensureChannels(this)
        Reminders.scheduleFromStore(this)
    }
}
