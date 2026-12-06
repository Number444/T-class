package com.xingheyuzhuan.shiguangschedule.ui.schoolselection.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xingheyuzhuan.shiguangschedule.data.model.RepositoryInfo
import com.xingheyuzhuan.shiguangschedule.data.model.SchoolHistoryModel
import com.xingheyuzhuan.shiguangschedule.data.repository.GitRepositoryImpl
import com.xingheyuzhuan.shiguangschedule.data.repository.SchoolHistoryRepository
import com.xingheyuzhuan.shiguangschedule.data.repository.SchoolRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.koin.core.annotation.KoinViewModel
import school_index.AdapterCategory
import school_index.School
import shiguangschedule.shared.generated.resources.Res

/**
 * 负责一级学校选择页面的数据管理、状态维护和过滤逻辑。
 * 使用 Koin 注解注入所需的 Repository 实例。
 */
@KoinViewModel
class SchoolSelectionViewModel(
    private val schoolRepository: SchoolRepository,
    private val historyRepository: SchoolHistoryRepository,
    private val gitRepository: GitRepositoryImpl,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedCategory = MutableStateFlow(AdapterCategory.BACHELOR_AND_ASSOCIATE)
    val selectedCategory: StateFlow<AdapterCategory> = _selectedCategory

    private val _isSyncingRepo = MutableStateFlow(false)
    val isSyncingRepo: StateFlow<Boolean> = _isSyncingRepo.asStateFlow()

    private val _syncStatusMessage = MutableStateFlow<String?>(null)
    val syncStatusMessage: StateFlow<String?> = _syncStatusMessage.asStateFlow()

    private var hasAutoSyncedOnce = false

    private val _allSchools: StateFlow<List<School>> = schoolRepository.getSchoolsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            _allSchools.collect { schools ->
                val hasRegularSchools = schools.any { school ->
                    school.adapters.any {
                        it.category == AdapterCategory.BACHELOR_AND_ASSOCIATE ||
                            it.category == AdapterCategory.POSTGRADUATE
                    }
                }
                if (schools.isNotEmpty() && !hasRegularSchools && !hasAutoSyncedOnce) {
                    hasAutoSyncedOnce = true
                    syncAdaptersNow()
                }
            }
        }
    }

    /**
     * 优先通过 ITDONG 三网镜像同步教务适配仓库，失败自动回退 Gitee 镜像。
     */
    fun syncAdaptersNow() {
        if (_isSyncingRepo.value) return
        viewModelScope.launch(Dispatchers.Default) {
            _isSyncingRepo.value = true
            _syncStatusMessage.value = "正在从国内镜像同步教务适配库..."
            try {
                val jsonBytes = Res.readBytes("files/git_repos.json")
                val repos = Json.decodeFromString<List<RepositoryInfo>>(jsonBytes.decodeToString())
                val orderedCandidates = buildList {
                    repos.find { it.url.contains("itdong", ignoreCase = true) }?.let { add(it) }
                    repos.find { it.url.contains("gitee", ignoreCase = true) }?.let { add(it) }
                    repos.firstOrNull { !it.editable && it !in this }?.let { add(it) }
                }

                var synced = false
                for (repo in orderedCandidates) {
                    _syncStatusMessage.value = "正在同步：${repo.name}..."
                    var hadError = false
                    try {
                        gitRepository.updateRepository(repo) { log ->
                            if (log.contains("失败") || log.contains("错误") || log.contains("Exception", ignoreCase = true)) {
                                hadError = true
                            }
                        }
                        schoolRepository.refresh()
                        val updated = schoolRepository.getSchools()
                        val hasSchools = updated.any { s ->
                            s.adapters.any {
                                it.category == AdapterCategory.BACHELOR_AND_ASSOCIATE ||
                                    it.category == AdapterCategory.POSTGRADUATE
                            }
                        }
                        if (hasSchools && !hadError) {
                            synced = true
                            break
                        }
                    } catch (_: Exception) {
                        // 自动回退下一个镜像源
                    }
                }

                _syncStatusMessage.value = if (synced) null else "自动同步未完成，请检查网络或手动切换仓库源"
            } catch (e: Exception) {
                _syncStatusMessage.value = "同步失败：${e.message ?: "请检查网络连接"}"
            } finally {
                _isSyncingRepo.value = false
            }
        }
    }

    val isLoading: StateFlow<Boolean> = _allSchools
        .map { it.isEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    // 观察历史记录
    val schoolHistory: StateFlow<SchoolHistoryModel> = historyRepository.historyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SchoolHistoryModel()
        )

    val displayCategories: List<AdapterCategory> = listOf(
        AdapterCategory.BACHELOR_AND_ASSOCIATE,
        AdapterCategory.POSTGRADUATE,
        AdapterCategory.GENERAL_TOOL
    )

    // 过滤逻辑
    val filteredSchools: StateFlow<List<School>> = combine(
        _allSchools,
        _searchQuery,
        _selectedCategory
    ) { allSchools, query, category ->
        val categoryFiltered = allSchools.filter { school ->
            school.adapters.any { adapter -> adapter.category == category }
        }

        if (query.isBlank()) {
            categoryFiltered
        } else {
            categoryFiltered.filter { school ->
                school.name.contains(query, ignoreCase = true) ||
                        school.initial.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSelectedCategory(category: AdapterCategory) {
        _selectedCategory.value = category
    }

    fun saveLastSchool(school: School) {
        viewModelScope.launch {
            historyRepository.saveLastSchool(_selectedCategory.value, school)
        }
    }

    fun clearHistory(category: AdapterCategory) {
        viewModelScope.launch {
            historyRepository.clearHistory(category)
        }
    }

    /**
     * 获取当前选中的适配器列表
     */
    suspend fun getAdaptersForSchoolAndCategory(schoolId: String): List<school_index.Adapter> {
        val allAdapters = schoolRepository.getAdaptersForSchool(schoolId)
        val currentCategory = _selectedCategory.value
        return allAdapters.filter { adapter ->
            adapter.category == currentCategory
        }
    }
}