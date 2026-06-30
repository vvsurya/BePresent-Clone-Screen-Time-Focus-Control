package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BePresentDao {
    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY timestamp DESC")
    fun getAllFocusSessions(): Flow<List<FocusSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSession)

    // App Limits
    @Query("SELECT * FROM app_limits ORDER BY appName ASC")
    fun getAllAppLimits(): Flow<List<AppLimit>>

    @Query("SELECT * FROM app_limits WHERE packageName = :packageName LIMIT 1")
    suspend fun getAppLimit(packageName: String): AppLimit?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppLimit(limit: AppLimit)

    @Update
    suspend fun updateAppLimit(limit: AppLimit)

    @Query("UPDATE app_limits SET usedMinutesToday = :usedMinutes WHERE packageName = :packageName")
    suspend fun updateAppUsage(packageName: String, usedMinutes: Int)

    @Query("DELETE FROM app_limits WHERE packageName = :packageName")
    suspend fun deleteAppLimit(packageName: String)

    // Reward Items
    @Query("SELECT * FROM reward_items ORDER BY pointsCost ASC")
    fun getAllRewards(): Flow<List<RewardItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewards(rewards: List<RewardItem>)

    @Query("UPDATE reward_items SET isUnlocked = 1 WHERE id = :id")
    suspend fun unlockReward(id: String)

    // Daily Goals
    @Query("SELECT * FROM daily_goals WHERE date = :date LIMIT 1")
    fun getDailyGoalFlow(date: String): Flow<DailyGoal?>

    @Query("SELECT * FROM daily_goals WHERE date = :date LIMIT 1")
    suspend fun getDailyGoal(date: String): DailyGoal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyGoal(goal: DailyGoal)

    @Query("SELECT * FROM daily_goals ORDER BY date DESC")
    fun getAllDailyGoals(): Flow<List<DailyGoal>>
}
