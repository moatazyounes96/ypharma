package com.younes.pharmadex.reminders.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationPlanDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlan(plan: MedicationPlan): Long

    @Upsert
    suspend fun upsertPlan(plan: MedicationPlan): Long

    @Update
    suspend fun updatePlan(plan: MedicationPlan)

    @Delete
    suspend fun deletePlan(plan: MedicationPlan)

    @Query("SELECT * FROM medication_plan WHERE id = :id")
    suspend fun getPlanById(id: Long): MedicationPlan?

    @Transaction
    @Query("SELECT * FROM medication_plan WHERE id = :id")
    suspend fun getPlanWithDetails(id: Long): MedicationPlanWithDetails?

    @Transaction
    @Query("SELECT * FROM medication_plan WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun getPlansByProfile(profileId: Long): Flow<List<MedicationPlanWithDetails>>

    @Transaction
    @Query("SELECT * FROM medication_plan ORDER BY createdAt DESC")
    fun getAllPlansWithDetails(): Flow<List<MedicationPlanWithDetails>>

    @Transaction
    @Query("SELECT * FROM medication_plan WHERE isActive = 1")
    suspend fun getAllActivePlans(): List<MedicationPlanWithDetails>

    @Query("UPDATE medication_plan SET isActive = :isActive WHERE id = :planId")
    suspend fun setPlanActive(planId: Long, isActive: Boolean)
}

@Dao
interface PlanTimeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimes(times: List<PlanTime>)

    @Query("DELETE FROM plan_time WHERE planId = :planId")
    suspend fun deleteTimesForPlan(planId: Long)

    @Query("SELECT * FROM plan_time WHERE planId = :planId ORDER BY timeOfDay ASC")
    suspend fun getTimesForPlan(planId: Long): List<PlanTime>
}

@Dao
interface DoseEventDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvents(events: List<DoseEvent>): List<Long>

    @Update
    suspend fun updateEvent(event: DoseEvent)

    @Query("SELECT * FROM dose_event WHERE id = :eventId")
    suspend fun getEventById(eventId: Long): DoseEvent?

    @Transaction
    @Query("SELECT * FROM dose_event WHERE id = :eventId")
    suspend fun getEventWithPlanById(eventId: Long): DoseEventWithPlan?

    @Transaction
    @Query("SELECT * FROM dose_event WHERE COALESCE(rescheduledAt, scheduledAt) BETWEEN :startEpoch AND :endEpoch ORDER BY COALESCE(rescheduledAt, scheduledAt) ASC")
    fun getEventsBetween(startEpoch: Long, endEpoch: Long): Flow<List<DoseEventWithPlan>>

    @Transaction
    @Query("SELECT * FROM dose_event WHERE COALESCE(rescheduledAt, scheduledAt) BETWEEN :startEpoch AND :endEpoch ORDER BY COALESCE(rescheduledAt, scheduledAt) ASC")
    suspend fun getEventsBetweenDirect(startEpoch: Long, endEpoch: Long): List<DoseEventWithPlan>

    @Transaction
    @Query("SELECT * FROM dose_event WHERE status IN ('PENDING', 'SNOOZED') AND COALESCE(rescheduledAt, scheduledAt) BETWEEN :startEpoch AND :endEpoch ORDER BY COALESCE(rescheduledAt, scheduledAt) ASC")
    suspend fun getPendingOrSnoozedEventsBetweenDirect(startEpoch: Long, endEpoch: Long): List<DoseEventWithPlan>

    @Transaction
    @Query("SELECT * FROM dose_event WHERE COALESCE(rescheduledAt, scheduledAt) >= :fromEpoch AND status IN ('PENDING', 'SNOOZED') ORDER BY COALESCE(rescheduledAt, scheduledAt) ASC LIMIT 1")
    fun getNextUpcomingEvent(fromEpoch: Long): Flow<DoseEventWithPlan?>

    @Query("UPDATE dose_event SET status = :status, actedAt = :actedAt WHERE id = :eventId")
    suspend fun updateStatus(eventId: Long, status: DoseStatus, actedAt: Long? = System.currentTimeMillis())

    @Query("UPDATE dose_event SET status = 'SNOOZED', snoozeCount = snoozeCount + 1, rescheduledAt = :snoozedUntilEpoch WHERE id = :eventId")
    suspend fun snoozeEvent(eventId: Long, snoozedUntilEpoch: Long)

    @Query("SELECT COUNT(*) FROM dose_event WHERE scheduledAt BETWEEN :startEpoch AND :endEpoch AND status = 'TAKEN'")
    suspend fun countTakenBetween(startEpoch: Long, endEpoch: Long): Int

    @Query("SELECT COUNT(*) FROM dose_event WHERE scheduledAt BETWEEN :startEpoch AND :endEpoch")
    suspend fun countTotalScheduledBetween(startEpoch: Long, endEpoch: Long): Int

    @Transaction
    @Query("SELECT * FROM dose_event WHERE status IN ('PENDING', 'SNOOZED') AND COALESCE(rescheduledAt, scheduledAt) <= :thresholdEpoch")
    suspend fun getOverduePendingDoses(thresholdEpoch: Long): List<DoseEventWithPlan>

    @Query("SELECT * FROM dose_event WHERE planId = :planId AND scheduledAt BETWEEN :startEpoch AND :endEpoch")
    suspend fun getPlanEventsBetween(planId: Long, startEpoch: Long, endEpoch: Long): List<DoseEvent>

    @Query("SELECT * FROM dose_event WHERE planId = :planId AND status IN ('PENDING', 'SNOOZED')")
    suspend fun getOpenEventsForPlan(planId: Long): List<DoseEvent>

    @Query("DELETE FROM dose_event WHERE planId = :planId AND COALESCE(rescheduledAt, scheduledAt) >= :fromEpoch AND status IN ('PENDING', 'SNOOZED')")
    suspend fun deleteFuturePendingEvents(planId: Long, fromEpoch: Long)

    @Query("DELETE FROM dose_event WHERE COALESCE(rescheduledAt, scheduledAt) >= :fromEpoch AND status = 'PENDING'")
    suspend fun deleteFuturePendingForTimezoneChange(fromEpoch: Long)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile ORDER BY isDefault DESC, id ASC")
    fun getAllProfiles(): Flow<List<UserProfile>>

    @Query("SELECT * FROM profile WHERE id = :id")
    suspend fun getProfileById(id: Long): UserProfile?

    @Query("SELECT * FROM profile WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfile): Long

    @Query("SELECT COUNT(*) FROM profile")
    suspend fun getProfilesCount(): Int
}

@Dao
interface StockDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateStock(stock: StockTracker)

    @Query("SELECT * FROM stock WHERE planId = :planId")
    suspend fun getStockForPlan(planId: Long): StockTracker?

    @Query("UPDATE stock SET remainingUnits = MAX(0.0, remainingUnits - :amount) WHERE planId = :planId")
    suspend fun decrementStock(planId: Long, amount: Double)

    @Query("DELETE FROM stock WHERE planId = :planId")
    suspend fun deleteStockForPlan(planId: Long)
}

@Dao
interface DoseInboxDao {
    /**
     * The whole table, filtered in Kotlin. It holds one row per dose the inbox has shown, and the
     * table is small by construction; a `WHERE eventId IN (:ids)` would break on an empty list.
     */
    @Query("SELECT * FROM dose_inbox_state")
    suspend fun all(): List<DoseInboxState>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: DoseInboxState)
}
