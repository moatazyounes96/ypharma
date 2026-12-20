package com.younes.pharmadex.reminders

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.reminders.data.DoseEvent
import com.younes.pharmadex.reminders.data.DoseInboxState
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.RemindersDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The schema version 4 upgrade, on a real version 3 file.
 *
 * This database holds medication plans and dose history, and RemindersDatabase deliberately has no
 * destructive fallback: a wrong migration throws when the app opens rather than wiping his data. So
 * the migration is exercised here the way an upgrade reaches a phone - a version 3 file, opened by
 * version 4 Room, which validates the migrated schema against the entity before anything reads it.
 */
@RunWith(AndroidJUnit4::class)
class DoseInboxMigrationTest {

    private val name = "migration-3-4.db"

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(name)
    }

    /** The version 3 schema, exactly as app/schemas/.../3.json records it, plus Room's identity row. */
    private fun writeVersionThreeFile(context: Context) {
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val raw = SQLiteDatabase.openOrCreateDatabase(file, null)
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `medication_plan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`ingredientIds` TEXT, `customName` TEXT NOT NULL, `strengthText` TEXT, `form` TEXT NOT NULL, " +
                "`doseAmount` REAL NOT NULL, `doseUnit` TEXT NOT NULL, `instructions` TEXT NOT NULL, " +
                "`startDate` INTEGER NOT NULL, `endDate` INTEGER, `durationDays` INTEGER, `scheduleType` TEXT NOT NULL, " +
                "`intervalHours` INTEGER, `weekdaysMask` INTEGER, `notes` TEXT, `profileId` INTEGER NOT NULL, " +
                "`isActive` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_medication_plan_profileId` ON `medication_plan` (`profileId`)")
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_medication_plan_isActive` ON `medication_plan` (`isActive`)")
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `plan_time` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`planId` INTEGER NOT NULL, `timeOfDay` TEXT NOT NULL, " +
                "FOREIGN KEY(`planId`) REFERENCES `medication_plan`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_time_planId` ON `plan_time` (`planId`)")
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `dose_event` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`planId` INTEGER NOT NULL, `scheduledAt` INTEGER NOT NULL, `status` TEXT NOT NULL, " +
                "`actedAt` INTEGER, `snoozeCount` INTEGER NOT NULL, `rescheduledAt` INTEGER, " +
                "FOREIGN KEY(`planId`) REFERENCES `medication_plan`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_dose_event_scheduledAt` ON `dose_event` (`scheduledAt`)")
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_dose_event_status` ON `dose_event` (`status`)")
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_dose_event_planId` ON `dose_event` (`planId`)")
        raw.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dose_event_planId_scheduledAt` ON `dose_event` (`planId`, `scheduledAt`)")
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `profile` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `role` TEXT NOT NULL, `syndicateOrLicenseNumber` TEXT, " +
                "`accreditationStatus` TEXT NOT NULL, `accreditationAuthority` TEXT, " +
                "`accreditationDate` INTEGER NOT NULL, `email` TEXT, `avatar` TEXT, `isDefault` INTEGER NOT NULL)"
        )
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `stock` (`planId` INTEGER NOT NULL, `remainingUnits` REAL NOT NULL, " +
                "`refillThreshold` REAL NOT NULL, `unitName` TEXT NOT NULL, PRIMARY KEY(`planId`), " +
                "FOREIGN KEY(`planId`) REFERENCES `medication_plan`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        raw.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        raw.execSQL(
            "INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES(42, 'f858011bc6177c802415580b2aef40a1')"
        )
        raw.version = 3
        raw.close()
    }

    @Test
    fun aVersionThreeFileOpensAsVersionFourAndKeepsItsDoses() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(name)
        writeVersionThreeFile(context)

        val db = Room.databaseBuilder(context, RemindersDatabase::class.java, name)
            .addMigrations(RemindersDatabase.MIGRATION_3_4)
            .build()

        // Opening runs the migration and Room validates the result against the entity definitions:
        // a column, key, index or foreign key that does not match throws right here.
        assertTrue(db.doseInboxDao().all().isEmpty())

        val planId = db.medicationPlanDao().insertPlan(
            MedicationPlan(customName = "أوجمنتين", doseAmount = 1.0, doseUnit = "قرص", startDate = 0L)
        )
        val eventId = db.doseEventDao()
            .insertEvents(listOf(DoseEvent(planId = planId, scheduledAt = 1_700_000_000_000L)))
            .first()

        db.doseInboxDao().upsert(DoseInboxState(eventId = eventId, seenAt = 5L, dismissedAt = 9L))
        val stored = db.doseInboxDao().all().single()
        assertEquals(eventId, stored.eventId)
        assertEquals(9L, stored.dismissedAt)

        db.close()
    }
}
