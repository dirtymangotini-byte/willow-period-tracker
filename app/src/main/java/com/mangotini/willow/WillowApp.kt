package com.mangotini.willow

import android.app.Application
import android.content.Context
import com.mangotini.willow.data.DayLogDao
import com.mangotini.willow.data.ProfileRepository
import com.mangotini.willow.data.WillowDatabase
import com.mangotini.willow.notifications.Reminders
import com.mangotini.willow.text.AppLanguage
import com.mangotini.willow.text.AppStrings

class AppContainer(context: Context) {
    val database: WillowDatabase = WillowDatabase.build(context)
    val logDao: DayLogDao = database.logDao()
    val repository: ProfileRepository = ProfileRepository(context)
}

class WillowApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: Context) {
        val tag = AppLanguage.savedTag(base)
        AppLanguage.applyDefaultLocale(tag)
        super.attachBaseContext(AppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        AppStrings.useAndroid(this)
        container = AppContainer(this)
        Reminders.ensureChannels(this)
        Reminders.scheduleFromStore(this)
    }
}
