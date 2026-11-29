package com.younes.ypharma.reminders.data

import androidx.room.*

enum class DosageForm(val raw: String, val labelEn: String, val labelAr: String) {
    TABLET("TABLET", "Tablet", "قرص"),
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

enum class MealInstruction(val raw: String) {
    BEFORE_MEAL("BEFORE_MEAL"),
    AFTER_MEAL("AFTER_MEAL"),
    WITH_MEAL("WITH_MEAL"),
    IRRELEVANT("IRRELEVANT");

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

enum class DoseStatus(val raw: String) {
    PENDING("PENDING"),
    TAKEN("TAKEN"),
    SKIPPED("SKIPPED"),
    SNOOZED("SNOOZED"),
    MISSED("MISSED");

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
