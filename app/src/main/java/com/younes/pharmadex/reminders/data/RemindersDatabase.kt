package com.younes.pharmadex.reminders.data

import android.content.Context
import android.util.Base64
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import com.younes.pharmadex.data.SecureStore
import java.io.File
import java.io.FileInputStream
import java.security.SecureRandom

@Database(
    entities = [
        MedicationPlan::class,
        PlanTime::class,
        DoseEvent::class,
        UserProfile::class,
        StockTracker::class,
        DoseInboxState::class
    ],
    version = 5,
    exportSchema = true
)
@TypeConverters(RemindersTypeConverters::class)
abstract class RemindersDatabase : RoomDatabase() {

    abstract fun medicationPlanDao(): MedicationPlanDao
    abstract fun planTimeDao(): PlanTimeDao
    abstract fun doseEventDao(): DoseEventDao
    abstract fun profileDao(): ProfileDao
    abstract fun stockDao(): StockDao
    abstract fun doseInboxDao(): DoseInboxDao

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
         * F2: the inbox's own state for a dose. The inbox reads medication state and never writes
         * it, so this table holds only what the inbox itself owns: whether the row has been shown,
         * and whether he dismissed it. Keeping it separate is the point - a dismissed row must not
         * be able to look like a dose that happened.
         */
        internal val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medication_plan ADD COLUMN weightEstimated INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `dose_inbox_state` (" +
                        "`eventId` INTEGER NOT NULL, " +
                        "`seenAt` INTEGER, " +
                        "`dismissedAt` INTEGER, " +
                        "PRIMARY KEY(`eventId`), " +
                        "FOREIGN KEY(`eventId`) REFERENCES `dose_event`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_dose_inbox_state_eventId` " +
                        "ON `dose_inbox_state` (`eventId`)"
                )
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

        private const val CIPHER_PREFS = "pd_reminders_cipher"
        private const val CIPHER_KEY = "pass"
        private val SQLITE_PLAIN_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

        internal fun isSqlCipherAvailable(): Boolean = try {
            System.loadLibrary("sqlcipher")
            true
        } catch (_: Throwable) {
            false
        }

        internal fun isPlainSqliteFile(file: File): Boolean {
            if (!file.exists() || file.length() < 16) return false
            return try {
                val head = ByteArray(16)
                FileInputStream(file).use { it.read(head) } == 16 && head.contentEquals(SQLITE_PLAIN_HEADER)
            } catch (_: Exception) {
                false
            }
        }

        internal fun getOrCreatePassphrase(context: Context): String {
            val store = SecureStore(context, CIPHER_PREFS)
            val existing = store.getString(CIPHER_KEY)
            if (!existing.isNullOrBlank()) return existing
            val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val created = Base64.encodeToString(bytes, Base64.NO_WRAP)
            bytes.fill(0)
            store.putString(CIPHER_KEY, created)
            return created
        }

        private fun migratePlaintextToCipher(context: Context, dbFile: File, passphrase: String) {
            if (!isPlainSqliteFile(dbFile)) return
            val tmp = File(dbFile.parentFile, "reminders.db.enc.tmp")
            if (tmp.exists()) tmp.delete()
            var plainDb: net.zetetic.database.sqlcipher.SQLiteDatabase? = null
            try {
                // Five arguments: the last one is the SQLCipher database hook. With four, the compiler
                // falls back to (path, factory, flags) and reads the passphrase as a CursorFactory.
                plainDb = net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
                    dbFile.absolutePath, "", null,
                    net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READWRITE,
                    null,
                )
                val safeTmp = tmp.absolutePath.replace("'", "''")
                val safePass = passphrase.replace("'", "''")
                plainDb.execSQL("ATTACH DATABASE '$safeTmp' AS encrypted KEY '$safePass'")
                plainDb.rawQuery("SELECT sqlcipher_export('encrypted')", null).use { it.moveToFirst() }
                plainDb.execSQL("DETACH DATABASE encrypted")
                plainDb.close()
                plainDb = null
                File(dbFile.path + "-wal").delete()
                File(dbFile.path + "-shm").delete()
                File(dbFile.path + "-journal").delete()
                if (!tmp.renameTo(dbFile)) {
                    tmp.copyTo(dbFile, overwrite = true)
                    tmp.delete()
                }
            } catch (_: Throwable) {
                try { plainDb?.close() } catch (_: Throwable) {}
                tmp.delete()
            }
        }

        fun getInstance(context: Context): RemindersDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val appCtx = context.applicationContext
                    val builder = Room.databaseBuilder(
                        appCtx,
                        RemindersDatabase::class.java,
                        "reminders.db"
                    )
                    if (isSqlCipherAvailable()) {
                        val pass = getOrCreatePassphrase(appCtx)
                        val dbFile = appCtx.getDatabasePath("reminders.db")
                        migratePlaintextToCipher(appCtx, dbFile, pass)
                        builder.openHelperFactory(
                            net.zetetic.database.sqlcipher.SupportOpenHelperFactory(
                                pass.toByteArray(Charsets.UTF_8)
                            )
                        )
                    }
                    builder
                        .addCallback(object : Callback() {
                            override fun onCreate(db: SupportSQLiteDatabase) {
                                super.onCreate(db)
                                // Insert synchronously inside onCreate so the default profile always
                                // exists on fresh install (Room.build() is lazy and opens SQLite later).
                                db.execSQL(
                                    "INSERT OR IGNORE INTO profile (id, name, role, accreditationStatus, accreditationDate, avatar, isDefault) " +
                                        "VALUES (1, 'أنا', 'PATIENT', 'VERIFIED', ?, 'user', 1)",
                                    arrayOf(System.currentTimeMillis())
                                )
                            }
                        })
                        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                        // No fallbackToDestructiveMigration(): a missing migration must fail loudly
                        // instead of silently wiping the user's medication plans and dose history.
                        // Every new schema version needs its own Migration before version is bumped.
                        .build().also { INSTANCE = it }
                }
            }
        }
    }
}
