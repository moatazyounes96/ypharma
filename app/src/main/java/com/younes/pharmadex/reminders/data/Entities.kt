package com.younes.pharmadex.reminders.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.room.*
import com.younes.pharmadex.R

enum class DosageForm(val raw: String, val labelEn: String, val labelAr: String) {
    TABLET("TABLET", "Tablet", "قرص"),
    CAPSULE("CAPSULE", "Capsule", "كبسولة"),
    SYRUP("SYRUP", "Syrup", "شراب"),
    INJECTION("INJECTION", "Injection", "حقنة"),
    DROPS("DROPS", "Drops", "قطرات"),
    CREAM("CREAM", "Cream", "كريم"),
    INHALER("INHALER", "Inhaler", "بخاخ"),
    SACHET("SACHET", "Sachet", "كيس"),
    OTHER("OTHER", "Other", "أخرى");

    fun label(arabic: Boolean) = if (arabic) labelAr else labelEn

    companion object {
        fun from(value: String?): DosageForm = entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: OTHER
    }
}

enum class MealInstruction(val raw: String, @StringRes val labelRes: Int) {
    BEFORE_MEAL("BEFORE_MEAL", R.string.instruction_before_meal),
    AFTER_MEAL("AFTER_MEAL", R.string.instruction_after_meal),
    WITH_MEAL("WITH_MEAL", R.string.instruction_with_meal),
    IRRELEVANT("IRRELEVANT", R.string.instruction_irrelevant);

    /** The words a user reads, never the storage token. Every entry has to name a string resource,
     *  so a new instruction cannot be added without a label and no caller needs a fallback. */
    fun label(context: Context): String = context.getString(labelRes)

    companion object {
        fun from(value: String?): MealInstruction = entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: IRRELEVANT
    }
}

enum class ScheduleType(val raw: String) {
    FIXED_TIMES("FIXED_TIMES"),
    EVERY_N_HOURS("EVERY_N_HOURS"),
    SPECIFIC_WEEKDAYS("SPECIFIC_WEEKDAYS"),
    AS_NEEDED("AS_NEEDED");

    companion object {
        fun from(value: String?): ScheduleType = entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: FIXED_TIMES
    }
}

enum class DoseStatus(val raw: String, @StringRes val labelRes: Int) {
    PENDING("PENDING", R.string.status_pending),
    TAKEN("TAKEN", R.string.status_taken),
    SKIPPED("SKIPPED", R.string.status_skipped),
    SNOOZED("SNOOZED", R.string.status_snoozed),
    MISSED("MISSED", R.string.status_missed);

    /** The words a user reads, never the storage token. See MealInstruction.label. */
    fun label(context: Context): String = context.getString(labelRes)

    companion object {
        fun from(value: String?): DoseStatus = entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: PENDING
    }
}

@Entity(
    tableName = "medication_plan",
    indices = [Index("profileId"), Index("isActive")]
)
data class MedicationPlan(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /**
     * F1: the DDInter ingredient ids this plan actually contains, resolved from the cloud package
     * at the boundary. This used to be `drugId`, which callers filled with the cloud `row_no` - a
     * catalog row number that has nothing to do with DDInter ingredient ids, so every interaction
     * lookup silently matched the wrong drug or nothing at all. Null means "not mapped yet".
     */
    val ingredientIds: List<Long>? = null,
    val customName: String,
    val strengthText: String? = null,
    val form: DosageForm = DosageForm.TABLET,
    val doseAmount: Double = 1.0,
    val doseUnit: String = "قرص",
    val instructions: MealInstruction = MealInstruction.IRRELEVANT,
    val startDate: Long,
    val endDate: Long? = null,
    val durationDays: Int? = null,
    val scheduleType: ScheduleType = ScheduleType.FIXED_TIMES,
    val intervalHours: Int? = null,
    val weekdaysMask: Int? = null,
    val notes: String? = null,
    val profileId: Long = 1L,
    val isActive: Boolean = true,
    /**
     * The dose behind this reminder was computed on a weight the app estimated from the age, not one
     * the user measured. It stays on the reminder so the list can say so (owner, 26 Dec 2026).
     */
    val weightEstimated: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "plan_time",
    foreignKeys = [
        ForeignKey(
            entity = MedicationPlan::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("planId")]
)
data class PlanTime(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val planId: Long,
    val timeOfDay: String // "HH:mm" e.g. "08:00"
)

@Entity(
    tableName = "dose_event",
    foreignKeys = [
        ForeignKey(
            entity = MedicationPlan::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("scheduledAt"),
        Index("status"),
        Index("planId"),
        Index(value = ["planId", "scheduledAt"], unique = true)
    ]
)
data class DoseEvent(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val planId: Long,
    val scheduledAt: Long, // Epoch milliseconds
    val status: DoseStatus = DoseStatus.PENDING,
    val actedAt: Long? = null,
    val snoozeCount: Int = 0,
    /** Time the user moved this dose to. scheduledAt keeps the original slot so the rolling generator never recreates it. */
    val rescheduledAt: Long? = null
) {
    fun effectiveAt(): Long = rescheduledAt ?: scheduledAt
}

/**
 * The inbox's own state for one dose, kept beside `dose_event` in the same database because the
 * reminder only exists on this device: a server-side read flag for a row the server never wrote
 * would be a lie about where the truth is.
 *
 * Nothing here is medication state. Dismissing a row is an inbox action, so it must never be read
 * as a dose that was taken or skipped: if it were, an adherence report would say he took something
 * he only swiped away. A dismissed dose that the window later closes untaken is still missed.
 */
@Entity(
    tableName = "dose_inbox_state",
    foreignKeys = [
        ForeignKey(
            entity = DoseEvent::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("eventId")]
)
data class DoseInboxState(
    @PrimaryKey
    val eventId: Long,
    /** When the inbox first showed this row. Null means it is still new. */
    val seenAt: Long? = null,
    /** When he pressed the X. The row leaves the inbox; the dose itself is untouched. */
    val dismissedAt: Long? = null
)

@Entity(tableName = "profile")
data class UserProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val role: String = "PATIENT", // PATIENT, PHARMACIST, DOCTOR
    val syndicateOrLicenseNumber: String? = null,
    val accreditationStatus: String = "VERIFIED", // VERIFIED, PENDING, ACTIVE
    val accreditationAuthority: String? = null,
    val accreditationDate: Long = System.currentTimeMillis(),
    val email: String? = null,
    val avatar: String? = null,
    val isDefault: Boolean = false
)

@Entity(
    tableName = "stock",
    foreignKeys = [
        ForeignKey(
            entity = MedicationPlan::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class StockTracker(
    @PrimaryKey
    val planId: Long,
    val remainingUnits: Double,
    val refillThreshold: Double,
    val unitName: String
)

data class MedicationPlanWithDetails(
    @Embedded
    val plan: MedicationPlan,
    @Relation(
        parentColumn = "id",
        entityColumn = "planId"
    )
    val times: List<PlanTime>,
    @Relation(
        parentColumn = "id",
        entityColumn = "planId"
    )
    val stock: StockTracker?
)

data class DoseEventWithPlan(
    @Embedded
    val event: DoseEvent,
    @Relation(
        parentColumn = "planId",
        entityColumn = "id"
    )
    val plan: MedicationPlan
)
