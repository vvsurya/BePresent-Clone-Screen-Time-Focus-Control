package com.example.ui.viewmodel

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppLimit
import com.example.data.database.DailyGoal
import com.example.data.database.FocusSession
import com.example.data.database.RewardItem
import com.example.data.repository.BePresentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

enum class TimerState {
    IDLE, RUNNING, PAUSED, FINISHED
}

class MainViewModel(private val repository: BePresentRepository) : ViewModel() {

    // Theme Customization State
    private val _currentTheme = MutableStateFlow("default") // "default", "cosmic_slate", "emerald_forest"
    val currentTheme: StateFlow<String> = _currentTheme.asStateFlow()

    // Focus Session State
    private val _focusDurationMinutes = MutableStateFlow(25)
    val focusDurationMinutes: StateFlow<Int> = _focusDurationMinutes.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState.IDLE)
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _timeLeftSeconds = MutableStateFlow(25 * 60)
    val timeLeftSeconds: StateFlow<Int> = _timeLeftSeconds.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Work")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _appBlockingActive = MutableStateFlow(false)
    val appBlockingActive: StateFlow<Boolean> = _appBlockingActive.asStateFlow()

    private var timerJob: Job? = null

    // Screen Time & App Usage
    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _demoMode = MutableStateFlow(true) // Start in demo mode so emulator displays beautiful charts instantly
    val demoMode: StateFlow<Boolean> = _demoMode.asStateFlow()

    // Real and Simulated App usage lists
    private val _appUsageList = MutableStateFlow<List<AppLimit>>(emptyList())
    val appUsageList: StateFlow<List<AppLimit>> = _appUsageList.asStateFlow()

    // Database flows
    val allFocusSessions: StateFlow<List<FocusSession>> = repository.allFocusSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAppLimits: StateFlow<List<AppLimit>> = repository.allAppLimits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRewards: StateFlow<List<RewardItem>> = repository.allRewards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDailyGoals: StateFlow<List<DailyGoal>> = repository.allDailyGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyGoalToday: StateFlow<DailyGoal?> = repository.getDailyGoalTodayFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        // Initialize daily goal for today
        viewModelScope.launch(Dispatchers.IO) {
            val todayGoal = repository.getDailyGoalToday()
            // If the user's screen time is empty, query or set initial
            if (todayGoal.screenTimeUsedMinutes == 0) {
                repository.updateScreenTimeToday(0)
            }
            refreshAppUsage()
        }
    }

    // Timer actions
    fun setFocusDuration(minutes: Int) {
        if (_timerState.value == TimerState.IDLE) {
            _focusDurationMinutes.value = minutes
            _timeLeftSeconds.value = minutes * 60
        }
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun toggleAppBlocking(active: Boolean) {
        _appBlockingActive.value = active
    }

    fun startTimer() {
        if (_timerState.value == TimerState.RUNNING) return
        _timerState.value = TimerState.RUNNING
        timerJob = viewModelScope.launch {
            while (_timeLeftSeconds.value > 0) {
                delay(1000)
                _timeLeftSeconds.value -= 1
            }
            onTimerFinished()
        }
    }

    fun pauseTimer() {
        if (_timerState.value == TimerState.RUNNING) {
            timerJob?.cancel()
            _timerState.value = TimerState.PAUSED
        }
    }

    fun resumeTimer() {
        if (_timerState.value == TimerState.PAUSED) {
            startTimer()
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        _timerState.value = TimerState.IDLE
        _timeLeftSeconds.value = _focusDurationMinutes.value * 60
    }

    private fun onTimerFinished() {
        _timerState.value = TimerState.FINISHED
        val duration = _focusDurationMinutes.value
        val points = duration * 2 // 2 points per minute focused!

        viewModelScope.launch(Dispatchers.IO) {
            val session = FocusSession(
                durationMinutes = duration,
                pointsEarned = points,
                completed = true,
                category = _selectedCategory.value
            )
            repository.insertFocusSession(session)
            
            // Check if streak should increment
            val today = repository.getDailyGoalToday()
            if (today.streakCount == 0 || today.pointsEarned == 0) {
                repository.incrementStreak()
            } else {
                repository.addPoints(points)
            }

            // Play celebratory sound synthesized dynamically!
            playFocusSuccessSound()
        }
    }

    fun resetTimer() {
        stopTimer()
    }

    // Permissions & App Usage
    fun checkPermission(context: Context) {
        val granted = hasUsageStatsPermission(context)
        _hasPermission.value = granted
        if (granted) {
            _demoMode.value = false
        }
        refreshAppUsage(context)
    }

    fun setDemoMode(enable: Boolean) {
        _demoMode.value = enable
        refreshAppUsage()
    }

    fun selectTheme(themeId: String) {
        _currentTheme.value = themeId
    }

    fun refreshAppUsage(context: Context? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            if (_demoMode.value || context == null || !hasUsageStatsPermission(context)) {
                // Generate high-fidelity simulated app stats for Demo Mode
                val demoList = listOf(
                    AppLimit("com.zhiliaoapp.musically", "TikTok", 45, 62, true),
                    AppLimit("com.instagram.android", "Instagram", 60, 48, false),
                    AppLimit("com.google.android.youtube", "YouTube", 90, 75, false),
                    AppLimit("com.twitter.android", "Twitter / X", 30, 42, true),
                    AppLimit("com.facebook.katana", "Facebook", 40, 15, false),
                    AppLimit("com.snapchat.android", "Snapchat", 30, 28, false)
                )
                // Add limits if they don't exist in database
                for (app in demoList) {
                    val existing = repository.allAppLimits.first().firstOrNull { it.packageName == app.packageName }
                    if (existing == null) {
                        repository.setAppLimit(app)
                    } else {
                        // Keep current database limits, but update usage to keep demo fresh
                        repository.updateAppUsage(app.packageName, app.usedMinutesToday)
                    }
                }
                
                // Fetch from Room
                val savedLimits = repository.allAppLimits.first()
                _appUsageList.value = savedLimits.ifEmpty { demoList }

                // Update today's cumulative screen time used from these values
                val totalUsed = _appUsageList.value.sumOf { it.usedMinutesToday }
                repository.updateScreenTimeToday(totalUsed)
            } else {
                // Fetch REAL usage stats!
                val usageStatsList = getRealUsageStats(context)
                val installedApps = getInstalledApps(context)
                
                val realLimits = mutableListOf<AppLimit>()
                for ((pkgName, minutes) in usageStatsList) {
                    val appName = installedApps[pkgName] ?: continue
                    val existingLimit = repository.allAppLimits.first().firstOrNull { it.packageName == pkgName }
                    
                    val appLimit = if (existingLimit != null) {
                        existingLimit.copy(
                            usedMinutesToday = minutes,
                            isBlocked = existingLimit.limitMinutes > 0 && minutes >= existingLimit.limitMinutes
                        )
                    } else {
                        AppLimit(
                            packageName = pkgName,
                            appName = appName,
                            limitMinutes = 0, // No limit by default
                            usedMinutesToday = minutes,
                            isBlocked = false
                        )
                    }
                    repository.setAppLimit(appLimit)
                    realLimits.add(appLimit)
                }

                _appUsageList.value = realLimits.sortedByDescending { it.usedMinutesToday }
                val totalUsed = realLimits.sumOf { it.usedMinutesToday }
                repository.updateScreenTimeToday(totalUsed)
            }
        }
    }

    fun setAppLimitMinutes(packageName: String, appName: String, minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val limits = _appUsageList.value
            val existing = limits.firstOrNull { it.packageName == packageName }
            val newLimit = if (existing != null) {
                existing.copy(
                    limitMinutes = minutes,
                    isBlocked = minutes > 0 && existing.usedMinutesToday >= minutes
                )
            } else {
                AppLimit(
                    packageName = packageName,
                    appName = appName,
                    limitMinutes = minutes,
                    usedMinutesToday = 0,
                    isBlocked = false
                )
            }
            repository.setAppLimit(newLimit)
            refreshAppUsage()
        }
    }

    fun removeAppLimit(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAppLimit(packageName)
            refreshAppUsage()
        }
    }

    fun changeDailyGoalLimit(minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setDailyScreenTimeLimit(minutes)
        }
    }

    fun unlockThemeOrBadge(reward: RewardItem, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = repository.unlockReward(reward)
            if (success) {
                if (reward.id.startsWith("theme_")) {
                    selectTheme(reward.id)
                }
            }
            viewModelScope.launch(Dispatchers.Main) {
                onResult(success)
            }
        }
    }

    // Helper functions to fetch real app usage
    private fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun getRealUsageStats(context: Context): Map<String, Int> {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val stats = usageStatsManager.queryAndAggregateUsageStats(startTime, endTime)
        val usageMap = mutableMapOf<String, Int>()
        for ((pkg, usage) in stats) {
            val totalTimeMinutes = (usage.totalTimeInForeground / (1000 * 60)).toInt()
            if (totalTimeMinutes > 0) {
                usageMap[pkg] = totalTimeMinutes
            }
        }
        return usageMap
    }

    private fun getInstalledApps(context: Context): Map<String, String> {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val appMap = mutableMapOf<String, String>()
        for (app in apps) {
            // Filter out system apps that don't have launcher intents if desired, or keep simple
            val label = pm.getApplicationLabel(app).toString()
            appMap[app.packageName] = label
        }
        return appMap
    }

    fun openSettingsIntent(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback for some systems that don't support URI
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            context.startActivity(intent)
        }
    }

    // Audio synthesizer for gamified completions
    private fun playFocusSuccessSound() {
        val sampleRate = 8000
        val duration = 0.5 // 0.5 seconds
        val numSamples = (sampleRate * duration).toInt()
        val sample = DoubleArray(numSamples)
        val generatedSnd = ByteArray(2 * numSamples)

        // Arpeggio: ascending sound to symbolize success
        for (i in 0 until numSamples) {
            // Split into 3 phases for C5, E5, G5
            val t = i.toDouble() / sampleRate
            val freq = when {
                t < 0.15 -> 523.25 // C5
                t < 0.30 -> 659.25 // E5
                else -> 783.99     // G5
            }
            sample[i] = Math.sin(2.0 * Math.PI * i / (sampleRate / freq))
        }

        var idx = 0
        for (dVal in sample) {
            val valShort = (dVal * 32767).toInt().toShort()
            generatedSnd[idx++] = (valShort.toInt() and 0x00ff).toByte()
            generatedSnd[idx++] = (valShort.toInt() and 0xff00).toShort().toInt().shr(8).toByte()
        }

        try {
            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                generatedSnd.size,
                AudioTrack.MODE_STATIC
            )
            audioTrack.write(generatedSnd, 0, generatedSnd.size)
            audioTrack.play()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

// ViewModelFactory
class ViewModelFactory(private val repository: BePresentRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
