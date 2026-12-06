package com.coctimers.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.coctimers.app.data.local.ProfileEntity
import com.coctimers.app.data.local.UpgradeTimerEntity
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.data.model.VillageType
import com.coctimers.app.data.repository.TimerRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TimerFilter(val label: String) {
    ALL("Все"),
    BUILDERS("Строители"),
    LAB("Лаборатория"),
    HEROES_PETS("Герои и Питомцы")
}

data class MainUiState(
    val profiles: List<ProfileEntity> = emptyList(),
    val activeProfile: ProfileEntity? = null,
    val selectedVillage: VillageType = VillageType.HOME,
    val selectedFilter: TimerFilter = TimerFilter.ALL,
    val activeTimers: List<UpgradeTimerEntity> = emptyList(),
    val completedTimers: List<UpgradeTimerEntity> = emptyList(),
    val busyBuildersCount: Int = 0,
    val totalBuildersCount: Int = 5,
    val isLabBusy: Boolean = false,
    val nowMillis: Long = System.currentTimeMillis()
)

class MainViewModel(
    private val repository: TimerRepository
) : ViewModel() {

    private val selectedVillage = MutableStateFlow(VillageType.HOME)
    private val selectedFilter = MutableStateFlow(TimerFilter.ALL)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repository.profilesFlow,
        repository.activeProfileFlow,
        repository.activeProfileTimersFlow,
        selectedVillage,
        selectedFilter,
        tickerFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val profiles = values[0] as List<ProfileEntity>
        val activeProfile = values[1] as ProfileEntity?
        @Suppress("UNCHECKED_CAST")
        val allTimers = values[2] as List<UpgradeTimerEntity>
        val village = values[3] as VillageType
        val filter = values[4] as TimerFilter
        val nowMillis = values[5] as Long

        val villageTimers = allTimers.filter { it.village == village }
        val filteredTimers = villageTimers.filter { timer ->
            when (filter) {
                TimerFilter.ALL -> true
                TimerFilter.BUILDERS -> timer.category == UpgradeCategory.BUILDER || timer.category == UpgradeCategory.BUILDER_BASE
                TimerFilter.LAB -> timer.category == UpgradeCategory.LAB
                TimerFilter.HEROES_PETS -> timer.category == UpgradeCategory.HERO || timer.category == UpgradeCategory.PET
            }
        }

        val active = filteredTimers.filter { !it.isCompleted && it.endTimestampMillis > nowMillis }
        val completed = filteredTimers.filter { it.isCompleted || it.endTimestampMillis <= nowMillis }

        val homeActive = allTimers.filter {
            it.village == VillageType.HOME && !it.isCompleted && it.endTimestampMillis > nowMillis
        }
        val busyBuilders = homeActive.count {
            it.category == UpgradeCategory.BUILDER || it.category == UpgradeCategory.HERO
        }
        val isLabBusy = homeActive.any { it.category == UpgradeCategory.LAB }

        MainUiState(
            profiles = profiles,
            activeProfile = activeProfile,
            selectedVillage = village,
            selectedFilter = filter,
            activeTimers = active,
            completedTimers = completed,
            busyBuildersCount = busyBuilders,
            totalBuildersCount = activeProfile?.totalBuilders ?: 5,
            isLabBusy = isLabBusy,
            nowMillis = nowMillis
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile()
        }
    }

    fun selectVillage(village: VillageType) {
        selectedVillage.value = village
    }

    fun selectFilter(filter: TimerFilter) {
        selectedFilter.value = filter
    }

    fun switchProfile(tag: String) {
        viewModelScope.launch {
            repository.switchProfile(tag)
        }
    }

    fun importJson(rawJson: String) {
        viewModelScope.launch {
            repository.importFromJson(rawJson)
                .onSuccess { result ->
                    val expiredMsg = if (result.skippedExpiredCount > 0) {
                        ", пропущено завершённых: ${result.skippedExpiredCount}"
                    } else ""
                    _events.tryEmit("Импортировано для ${result.profileTag}: ${result.importedCount}$expiredMsg")
                }
                .onFailure { error ->
                    _events.tryEmit(error.message ?: "Ошибка разбора JSON")
                }
        }
    }

    fun addManualTimer(
        name: String,
        category: UpgradeCategory,
        village: VillageType,
        currentLevel: Int?,
        days: Int,
        hours: Int,
        minutes: Int
    ) {
        val totalSeconds = days * 86400L + hours * 3600L + minutes * 60L
        if (name.isBlank() || totalSeconds <= 0L) {
            _events.tryEmit("Укажите название и длительность больше 0")
            return
        }
        viewModelScope.launch {
            repository.addManualTimer(
                name = name,
                category = category,
                village = village,
                currentLevel = currentLevel,
                durationSeconds = totalSeconds
            )
            _events.tryEmit("Таймер добавлен")
        }
    }

    fun subtractOneHour(timerId: Long) {
        viewModelScope.launch {
            repository.reduceTimerByMillis(timerId, 3600_000L)
        }
    }

    fun applyBuilderPotionSingle(timerId: Long) {
        viewModelScope.launch {
            // 10x speed for 1 hour saves 9 real hours
            repository.reduceTimerByMillis(timerId, 9L * 3600_000L)
            _events.tryEmit("Зелье применено (-9ч)")
        }
    }

    fun applyBuilderPotionToAll() {
        val tag = uiState.value.activeProfile?.tag ?: return
        viewModelScope.launch {
            repository.applyBuilderPotionToAllBuilders(tag)
            _events.tryEmit("Зелье строителя применено ко всем строителям (-9ч)")
        }
    }

    fun completeNow(timerId: Long) {
        viewModelScope.launch {
            repository.completeTimerNow(timerId)
        }
    }

    fun deleteTimer(timerId: Long) {
        viewModelScope.launch {
            repository.deleteTimer(timerId)
        }
    }

    fun renameTimer(timerId: Long, newName: String, saveForDataId: Boolean) {
        viewModelScope.launch {
            repository.renameTimer(timerId, newName, saveForDataId)
        }
    }

    class Factory(private val repository: TimerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
