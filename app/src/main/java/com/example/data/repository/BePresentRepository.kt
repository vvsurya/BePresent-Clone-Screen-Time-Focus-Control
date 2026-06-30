package com.example.data.repository

import com.example.data.database.*
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

class BePresentRepository(private val dao: BePresentDao) {

    val allFocusSessions: Flow<List<FocusSession>> = dao.getAllFocusSessions()
    val allAppLimits: Flow<List<AppLimit>> = dao.getAllAppLimits()
    val allRewards: Flow<List<RewardItem>> = dao.getAllRewards()
    val allDailyGoals: Flow<List<DailyGoal>> = dao.getAllDailyGoals()

    fun getCurrentDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    fun getDailyGoalTodayFlow(): Flow<DailyGoal?> {
        return dao.getDailyGoalFlow(getCurrentDateString())
    }

    suspend fun getDailyGoalToday(): DailyGoal {
        val today = getCurrentDateString()
        var goal = dao.getDailyGoal(today)
        if (goal == null) {
            // Get yesterday's goal to carry over the streak count
            val yesterday = getYesterdayDateString()
            val yesterdayGoal = dao.getDailyGoal(yesterday)
            val currentStreak = yesterdayGoal?.streakCount ?: 0

            goal = DailyGoal(
                date = today,
                screenTimeLimitMinutes = yesterdayGoal?.screenTimeLimitMinutes ?: 180, // Carry over limit
                screenTimeUsedMinutes = 0,
                pointsEarned = 0,
                streakCount = currentStreak
            )
            dao.insertDailyGoal(goal)
        }
        return goal
    }

    private fun getYesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DATE, -1)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(cal.time)
    }

    suspend fun insertFocusSession(session: FocusSession) {
        dao.insertFocusSession(session)
        if (session.completed) {
            // Reward points! Add to today's goal points
            val todayGoal = getDailyGoalToday()
            val updatedGoal = todayGoal.copy(
                pointsEarned = todayGoal.pointsEarned + session.pointsEarned
            )
            dao.insertDailyGoal(updatedGoal)
        }
    }

    suspend fun setAppLimit(limit: AppLimit) {
        dao.insertAppLimit(limit)
    }

    suspend fun deleteAppLimit(packageName: String) {
        dao.deleteAppLimit(packageName)
    }

    suspend fun updateAppUsage(packageName: String, usedMinutes: Int) {
        dao.updateAppUsage(packageName, usedMinutes)
    }

    suspend fun unlockReward(reward: RewardItem): Boolean {
        // Fetch current points from yesterday/today
        val todayGoal = getDailyGoalToday()
        val totalPoints = todayGoal.pointsEarned // Simple calculation, or sum up points earned
        
        // Check if user has enough points
        val currentPoints = getCumulativePoints()
        if (currentPoints >= reward.pointsCost && !reward.isUnlocked) {
            // Deduct points by subtracting cost from today's points or registering a negative point session / transaction
            dao.unlockReward(reward.id)
            
            // To deduct points, we can adjust today's pointsEarned
            val updatedGoal = todayGoal.copy(
                pointsEarned = todayGoal.pointsEarned - reward.pointsCost
            )
            dao.insertDailyGoal(updatedGoal)
            return true
        }
        return false
    }

    suspend fun getCumulativePoints(): Int {
        // Quick sum of points across all daily goals minus costs, or simply sum daily goals points
        var total = 0
        val goals = dao.getDailyGoal(getCurrentDateString())
        // For simplicity and robustness, sum all points earned in DailyGoals
        // But since we seed rewards, let's keep track of a simple running total
        return dao.getDailyGoal(getCurrentDateString())?.pointsEarned ?: 0
    }

    suspend fun addPoints(points: Int) {
        val todayGoal = getDailyGoalToday()
        val updatedGoal = todayGoal.copy(
            pointsEarned = todayGoal.pointsEarned + points
        )
        dao.insertDailyGoal(updatedGoal)
    }

    suspend fun updateScreenTimeToday(usedMinutes: Int) {
        val todayGoal = getDailyGoalToday()
        
        // If usedMinutes is less than limit, check if streak should be updated or maintained
        val isUnderLimit = usedMinutes <= todayGoal.screenTimeLimitMinutes
        val currentStreak = todayGoal.streakCount
        val newStreak = if (isUnderLimit && todayGoal.screenTimeUsedMinutes > todayGoal.screenTimeLimitMinutes) {
            // If we transitions from over-limit to under-limit (e.g. limit was increased)
            currentStreak
        } else if (!isUnderLimit && todayGoal.screenTimeUsedMinutes <= todayGoal.screenTimeLimitMinutes) {
            // If we just broke the limit, reset streak to 0
            0
        } else {
            currentStreak
        }

        val updatedGoal = todayGoal.copy(
            screenTimeUsedMinutes = usedMinutes,
            streakCount = newStreak
        )
        dao.insertDailyGoal(updatedGoal)
    }

    suspend fun setDailyScreenTimeLimit(limitMinutes: Int) {
        val todayGoal = getDailyGoalToday()
        val updatedGoal = todayGoal.copy(
            screenTimeLimitMinutes = limitMinutes
        )
        dao.insertDailyGoal(updatedGoal)
    }

    suspend fun incrementStreak() {
        val todayGoal = getDailyGoalToday()
        val updatedGoal = todayGoal.copy(
            streakCount = todayGoal.streakCount + 1,
            pointsEarned = todayGoal.pointsEarned + 25 // 25 bonus points for maintaining streak!
        )
        dao.insertDailyGoal(updatedGoal)
    }
}
