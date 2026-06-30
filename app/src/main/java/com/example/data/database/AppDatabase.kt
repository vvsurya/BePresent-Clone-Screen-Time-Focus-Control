package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [FocusSession::class, AppLimit::class, RewardItem::class, DailyGoal::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bePresentDao(): BePresentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bepresent_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.bePresentDao())
                }
            }
        }

        suspend fun populateDatabase(dao: BePresentDao) {
            // Seed initial reward items
            val rewards = listOf(
                RewardItem(
                    id = "badge_novice",
                    title = "Novice Focus Companion",
                    description = "Unlocked upon completing your very first 15-minute Pomodoro session.",
                    pointsCost = 50,
                    isUnlocked = false,
                    iconName = "ic_focus"
                ),
                RewardItem(
                    id = "theme_cosmic_slate",
                    title = "Cosmic Slate Custom Theme",
                    description = "Change the look of your interface to an ultra-premium, dark-themed cosmic style.",
                    pointsCost = 100,
                    isUnlocked = false,
                    iconName = "ic_star"
                ),
                RewardItem(
                    id = "discount_coffee",
                    title = "Brewed Focus Coupon",
                    description = "Unlock a 15% discount for premium organic focus coffee to power your work.",
                    pointsCost = 150,
                    isUnlocked = false,
                    iconName = "ic_shield"
                ),
                RewardItem(
                    id = "theme_forest",
                    title = "Emerald Forest Theme",
                    description = "A gorgeous, eye-safe, calming green interface that promotes deep tranquility.",
                    pointsCost = 250,
                    isUnlocked = false,
                    iconName = "ic_star"
                ),
                RewardItem(
                    id = "badge_zen",
                    title = "Zen Master Emblem",
                    description = "Maintain a 5-day focus streak. Show off your incredible willpower.",
                    pointsCost = 300,
                    isUnlocked = false,
                    iconName = "ic_trophy"
                ),
                RewardItem(
                    id = "badge_master",
                    title = "Deep Focus Overlord",
                    description = "Stay focused for a cumulative total of 500 minutes in BePresent.",
                    pointsCost = 500,
                    isUnlocked = false,
                    iconName = "ic_trophy"
                )
            )
            dao.insertRewards(rewards)
        }
    }
}
