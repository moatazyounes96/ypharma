package com.younes.pharmadex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.reminders.backup.EncryptedBackupManager
import com.younes.pharmadex.reminders.data.RemindersDatabase
import com.younes.pharmadex.reminders.data.RemindersRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The restore, performed against a database that is open.
 *
 * This is the failure H-09 named: writing over reminders.db while Room holds it either corrupts the
 * file or leaves the old pages in place, and it fails at the moment the user has already lost the
 * thing he was protecting. The test does not mock that: it opens the real database, takes the file
 * the export path would take, changes the live database, restores, and then reads the database again.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BackupRestoreTest {

    private fun openAndMark(context: Context, table: String) {
        RemindersDatabase.getInstance(context).openHelper.writableDatabase.execSQL(
            "CREATE TABLE IF NOT EXISTS `$table` (x INTEGER)"
        )
    }

    private fun hasTable(context: Context, table: String): Boolean {
        val db = RemindersDatabase.getInstance(context).openHelper.readableDatabase
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use {
            return it.moveToFirst()
        }
    }

    @Test
    fun `restoring over an open database replaces the file and the reopened handle sees it`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // The state the user wants back: a table that exists only in the backup.
        openAndMark(context, "in_backup")
        RemindersRepository.checkpoint(context)
        val backupBytes = EncryptedBackupManager.databaseFile(context)!!.readBytes()
        assertTrue(backupBytes.isNotEmpty())

        // Then the app keeps running and the live database changes.
        openAndMark(context, "added_after_backup")
        assertTrue(hasTable(context, "added_after_backup"))

        // Restore, with the database still open, which is what the button does.
        assertTrue(RemindersRepository.replaceDatabase(context, backupBytes))

        // The reopened handle must show the restored file, not the one that was open before.
        assertTrue("the restored table is there", hasTable(context, "in_backup"))
        assertFalse("the later change is gone, so the file really was replaced",
            hasTable(context, "added_after_backup"))
    }
}
