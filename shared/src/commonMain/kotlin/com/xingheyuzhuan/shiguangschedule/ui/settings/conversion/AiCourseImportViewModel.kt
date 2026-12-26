package com.xingheyuzhuan.shiguangschedule.ui.settings.conversion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xingheyuzhuan.shiguangschedule.data.repository.AppSettingsRepository
import com.xingheyuzhuan.shiguangschedule.data.repository.CourseConversionRepository
import com.xingheyuzhuan.shiguangschedule.data.repository.CourseTableRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

data class AiCourseImportUiState(
    val rawInput: String = "",
    val preview: AiImportPreview? = null,
    val parseError: String? = null,
    val isImporting: Boolean = false,
    val resultMessage: String? = null,
    val isImportSuccess: Boolean = false,
)

@KoinViewModel
class AiCourseImportViewModel(
    private val courseConversionRepository: CourseConversionRepository,
    private val courseTableRepository: CourseTableRepository,
    private val appSettingsRepository: AppSettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiCourseImportUiState())
    val uiState: StateFlow<AiCourseImportUiState> = _uiState.asStateFlow()

    fun updateRawInput(text: String) {
        _uiState.update {
            it.copy(
                rawInput = text,
                preview = null,
                parseError = null,
                resultMessage = null,
                isImportSuccess = false,
            )
        }
    }

    fun clearInput() {
        _uiState.value = AiCourseImportUiState()
    }

    fun parseInput() {
        val raw = _uiState.value.rawInput
        val result = AiCourseImportParser.parse(raw)
        result.fold(
            onSuccess = { preview ->
                _uiState.update {
                    it.copy(
                        preview = preview,
                        parseError = null,
                        resultMessage = null,
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        preview = null,
                        parseError = error.message ?: "解析失败，请检查 JSON 格式",
                    )
                }
            }
        )
    }

    fun importToExistingTable(tableId: String) {
        if (_uiState.value.isImporting) return
        val preview = _uiState.value.preview ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, resultMessage = null) }
            try {
                courseConversionRepository.importCourseTableFromJson(tableId, preview.model)
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        isImportSuccess = true,
                        resultMessage = "已成功导入 ${preview.uniqueCourseCount} 门课程（${preview.courseCount} 条排课）",
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        isImportSuccess = false,
                        resultMessage = "导入失败：${e.message ?: "未知错误"}",
                    )
                }
            }
        }
    }

    fun createTableAndImport(tableName: String) {
        if (_uiState.value.isImporting) return
        val trimmed = tableName.trim()
        val preview = _uiState.value.preview ?: return
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, resultMessage = null) }
            try {
                val newTableId = courseTableRepository.createNewCourseTable(trimmed)
                courseConversionRepository.importCourseTableFromJson(newTableId, preview.model)
                val currentSettings = appSettingsRepository.getAppSettingsOnce()
                appSettingsRepository.insertOrUpdateAppSettings(
                    currentSettings.copy(currentCourseTableId = newTableId)
                )
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        isImportSuccess = true,
                        resultMessage = "已新建课表「$trimmed」并导入 ${preview.uniqueCourseCount} 门课程（${preview.courseCount} 条排课）",
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        isImportSuccess = false,
                        resultMessage = "新建并导入失败：${e.message ?: "未知错误"}",
                    )
                }
            }
        }
    }

    fun consumeResultMessage() {
        _uiState.update { it.copy(resultMessage = null) }
    }
}
