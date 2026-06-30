package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMinutes: Int,
    val pointsEarned: Int,
    val completed: Boolean,
    val category: String // "Work", "Study", "Mindfulness", "Reading", "Exercise"
)

@Entity(tableName = "app_limits")
data class AppLimit(
    @PrimaryKey val packageName: String,
    val appName: String,
    val limitMinutes: Int,
    val usedMinutesToday: Int = 0,
    val isBlocked: Boolean = false
)

@Entity(tableName = "reward_items")
data class RewardItem(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val pointsCost: Int,
    val isUnlocked: Boolean = false,
    val iconName: String // "ic_focus", "ic_star", "ic_shield", "ic_trophy"
)

@Entity(tableName = "daily_goals")
data class DailyGoal(
    @PrimaryKey val date: String, // "yyyy-MM-dd"
    val screenTimeLimitMinutes: Int = 180, // Default 3 hours
    val screenTimeUsedMinutes: Int = 0,
    val pointsEarned: Int = 0,
    val streakCount: Int = 0
)
