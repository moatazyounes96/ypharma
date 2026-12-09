package com.younes.ypharma.reminders.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        MedicationPlan::class,
        PlanTime::class,
        DoseEvent::class,
        UserProfile::class,
        StockTracker::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(RemindersTypeConverters::class)
abstract class RemindersDatabase : RoomDatabase() {

    abstract fun medicationPlanDao(): MedicationPlanDao
    abstract fun planTimeDao(): PlanTimeDao
    abstract fun doseEventDao(): DoseEventDao
    abstract fun profileDao(): ProfileDao
    abstract fun stockDao(): StockDao

    companion object {
        @Volatile
        private var INSTANCE: RemindersDatabase? = null

        /** Set by the create callback, consumed right after INSTANCE is assigned. */
        @Volatile
        private var needsPrepopulate = false

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE dose_event ADD COLUMN rescheduledAt INTEGER")
            }
        }

        /**
         * F1: `medication_plan.drugId` (a cloud catalog row_no) becomes `ingredientIds` (a comma
         * separated list of real DDInter ingredient ids). The column type changes from INTEGER to
         * TEXT, so SQLite needs a table rebuild; the old values are deliberately NOT copied because
         * a row_no is not an ingredient id - carrying it over would keep the original bug alive.
         * Room runs migrations with foreign key enforcement off (it is switched on in onOpen), so
         * dropping the parent table here does not cascade into dose_event/plan_time/stock.
         */
        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `medication_plan_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`ingredientIds` TEXT, " +
                        "`customName` TEXT NOT NULL, " +
                        "`strengthText` TEXT, " +
                        "`form` TEXT NOT NULL, " +
                        "`doseAmount` REAL NOT NULL, " +
                        "`doseUnit` TEXT NOT NULL, " +
                        "`instructions` TEXT NOT NULL, " +
                        "`startDate` INTEGER NOT NULL, " +
                        "`endDate` INTEGER, " +
                        "`durationDays` INTEGER, " +
                        "`scheduleType` TEXT NOT NULL, " +
                        "`intervalHours` INTEGER, " +
                        "`weekdaysMask` INTEGER, " +
                        "`notes` TEXT, " +
                        "`profileId` INTEGER NOT NULL, " +
                        "`isActive` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO `medication_plan_new` (" +
                        "`id`, `ingredientIds`, `customName`, `strengthText`, `form`, `doseAmount`, " +
                        "`doseUnit`, `instructions`, `startDate`, `endDate`, `durationDays`, " +
                        "`scheduleType`, `intervalHours`, `weekdaysMask`, `notes`, `profileId`, " +
                        "`isActive`, `createdAt`) " +
                        "SELECT `id`, NULL, `customName`, `strengthText`, `form`, `doseAmount`, " +
                        "`doseUnit`, `instructions`, `startDate`, `endDate`, `durationDays`, " +
                        "`scheduleType`, `intervalHours`, `weekdaysMask`, `notes`, `profileId`, " +
                        "`isActive`, `createdAt` FROM `medication_plan`"
                )
                db.execSQL("DROP TABLE `medication_plan`")
                db.execSQL("ALTER TABLE `medication_plan_new` RENAME TO `medication_plan`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_medication_plan_profileId` ON `medication_plan` (`profileId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_medication_plan_isActive` ON `medication_plan` (`isActive`)")
            }
        }

        /**
         * Closes the open database and drops the cached instance, so the next getInstance() opens
         * whatever file is on disk. Restore needs this before it writes: Room holds a live connection
         * and a write-ahead log, and writing over reminders.db underneath it either corrupts the file
         * or leaves the old pages visible, which is the one failure a restore cannot recover from.
         */
        fun closeInstance() {
            synchronized(this) {
                try { INSTANCE?.close() } catch (_: Exception) { }
                INSTANCE = null
            }
        }

        fun getInstance(context: Context): RemindersDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RemindersDatabase::class.java,
                    "reminders.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Do NOT call getInstance() here: INSTANCE is still null while build()
                            // is running, so that would re-enter this synchronized block. Flag it and
                            // let the code below prepopulate once the instance exists.
                            needsPrepopulate = true
                        }
                    })
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    // No fallbackToDestructiveMigration(): a missing migration must fail loudly
                    // instead of silently wiping the user's medication plans and dose history.
                    // Every new schema version needs its own Migration before version is bumped.
                    .build()
                INSTANCE = instance
                if (needsPrepopulate) {
                    needsPrepopulate = false
                    CoroutineScope(Dispatchers.IO).launch {
                        instance.profileDao().insertProfile(
                            UserProfile(
                                id = 1L,
                                name = "أنا",
                                avatar = "user",
                                isDefault = true
                            )
                        )
                    }
                }
                instance
            }
        }
    }
}
