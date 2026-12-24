package com.mangotini.willow

import android.app.Application
import android.content.Context
import com.mangotini.willow.data.CrashLogger
import com.mangotini.willow.data.CustomEntryDao
import com.mangotini.willow.data.DatabaseEncryption
import com.mangotini.willow.data.DayLogDao
import com.mangotini.willow.data.ProfileRepository
import com.mangotini.willow.data.WillowDatabase
import com.mangotini.willow.notifications.Reminders
import com.mangotini.willow.security.DatabaseKeyVault
import com.mangotini.willow.text.AppLanguage
import com.mangotini.willow.text.AppStrings

/**
 * Holds the database and repository for the whole app. The database opens only when
 * [openDatabase] is called, so App lock can hold it closed until the gate passes.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val lock = Any()
    private var openDb: WillowDatabase? = null

    val repository: ProfileRepository = ProfileRepository(context)

    /**
     * Opens the encrypted database. The key comes from the Android keystore vault unless a
     * passphrase is passed in. A plain 1.5.4 database is encrypted in place here.
     */
    fun openDatabase(passphrase: String? = null): WillowDatabase = synchronized(lock) {
        openDb?.let { return it }
        val db = if (DatabaseEncryption.isTestRuntime()) {
            WillowDatabase.buildForTests(appContext)
        } else {
            val key = passphrase ?: DatabaseKeyVault.getOrCreatePassphrase(appContext)
            WillowDatabase.buildEncrypted(appContext, key)
        }
        openDb = db
        db
    }

    val database: WillowDatabase get() = openDatabase()
    val logDao: DayLogDao get() = database.logDao()
    val customDao: CustomEntryDao get() = database.customDao()

    /** Closes the database and drops the open handle. The next open needs the gate again. */
    fun closeDatabase() {
        synchronized(lock) {
            runCatching { openDb?.close() }
            openDb = null
        }
    }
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
        // Install the crash catcher first so any later start-up failure is written to the
        // phone-only error log that Diagnostics reads.
        CrashLogger.install(this)
        AppStrings.useAndroid(this)
        container = AppContainer(this)
        Reminders.ensureChannels(this)
        Reminders.scheduleFromStore(this)
        Reminders.syncBeyond(this)
    }
}
