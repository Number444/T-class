package com.xingheyuzhuan.shiguangschedule.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import android.widget.RemoteViews
import com.xingheyuzhuan.shiguangschedule.data.model.ScheduleGridStyle
import com.xingheyuzhuan.shiguangschedule.data.model.toProto
import com.xingheyuzhuan.shiguangschedule.data.repository.StyleSettingsRepository
import com.xingheyuzhuan.shiguangschedule.data.repository.WidgetRepository
import com.xingheyuzhuan.shiguangschedule.widget.compact.CompactNativeProvider
import com.xingheyuzhuan.shiguangschedule.widget.compact.CompactNativeRenderer
import com.xingheyuzhuan.shiguangschedule.widget.double_days.DoubleDaysNativeProvider
import com.xingheyuzhuan.shiguangschedule.widget.double_days.DoubleDaysNativeRenderer
import com.xingheyuzhuan.shiguangschedule.widget.list_vertical.ListVerticalNativeProvider
import com.xingheyuzhuan.shiguangschedule.widget.list_vertical.ListVerticalNativeRenderer
import com.xingheyuzhuan.shiguangschedule.widget.tiny.TinyNativeProvider
import com.xingheyuzhuan.shiguangschedule.widget.tiny.TinyNativeRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// 1. 定义在顶层，避免 "local type aliases" 实验性特性报错
private typealias RenderFunc = (Context, WidgetSnapshot, Int) -> RemoteViews

// 创建一个局部的注入代理中心，用于在全局顶层方法中安全提取注入实例
private object WidgetDependencyContainer : KoinComponent {
    val repository: WidgetRepository by inject()
    val styleSettingsRepository: StyleSettingsRepository by inject()
}

private val nativeWidgetConfigs: List<Pair<Class<*>, RenderFunc>> = listOf(
    TinyNativeProvider::class.java to { ctx, snap, id -> TinyNativeRenderer.render(ctx, snap, id) },
    CompactNativeProvider::class.java to { ctx, snap, id -> CompactNativeRenderer.render(ctx, snap, id) },
    DoubleDaysNativeProvider::class.java to { ctx, snap, id -> DoubleDaysNativeRenderer.render(ctx, snap, id) },
    ListVerticalNativeProvider::class.java to { ctx, snap, id -> ListVerticalNativeRenderer.render(ctx, snap, id) }
)

/**
 * 检查桌面上是否仍有任意类型的课程表小组件处于激活状态
 */
internal fun hasAnyActiveWidgets(context: Context): Boolean {
    val appWidgetManager = AppWidgetManager.getInstance(context)
    return nativeWidgetConfigs.any { (providerClass, _) ->
        appWidgetManager.getAppWidgetIds(ComponentName(context, providerClass)).isNotEmpty()
    }
}

/**
 * 全局防抖管理中心
 * 用于拦截拖动滑块、频繁数据监听引起的密集 updateAppWidget 调用
 */
object WidgetUpdateDebouncer {
    @Volatile
    private var updateJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)
    private val updateMutex = Mutex()

    /**
     * 触发带防抖功能的更新
     * @param delayMillis 触发等待间隔，默认 300ms
     */
    fun requestUpdate(context: Context, delayMillis: Long = 300L) {
        synchronized(this) {
            updateJob?.cancel() // 取消未完成的排队任务
            updateJob = scope.launch {
                delay(delayMillis.milliseconds)
                updateMutex.withLock {
                    realUpdateAllWidgets(context)
                }
            }
        }
    }

    /**
     * 立即执行并挂起等待所有激活的小组件完成更新（供 WorkManager 后台任务使用）
     */
    suspend fun requestUpdateNow(context: Context) {
        synchronized(this) {
            updateJob?.cancel()
            updateJob = null
        }
        updateMutex.withLock {
            realUpdateAllWidgets(context)
        }
    }
}

/**
 * 小组件统一分发中心对外公开函数
 * 保持兼容原本的顶层调用接口，内部引入防抖逻辑
 */
suspend fun updateAllWidgets(context: Context) {
    WidgetUpdateDebouncer.requestUpdate(context)
}

/**
 * 立即执行并等待所有小组件刷新完成（不走防抖、不提前返回）
 */
suspend fun updateAllWidgetsNow(context: Context) {
    WidgetUpdateDebouncer.requestUpdateNow(context)
}

/**
 * 实际执行全量更新的私有核心方法
 */
private suspend fun realUpdateAllWidgets(context: Context) {
    try {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val activeTargets = nativeWidgetConfigs.mapNotNull { (providerClass, renderFunc) ->
            val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, providerClass))
            if (ids.isNotEmpty()) Triple(providerClass, renderFunc, ids) else null
        }

        // 桌面上无任何激活的小组件时，跳过所有数据库与样式查询
        if (activeTargets.isEmpty()) {
            Log.d("WidgetUpdateHelper", "无激活的桌面小组件，跳过本次同步与渲染")
            return
        }

        // 1. 从 Koin 容器中动态获取单例化的仓库
        val repository = WidgetDependencyContainer.repository
        val styleSettingsRepository = WidgetDependencyContainer.styleSettingsRepository

        // 2. 并发拉取基础数据（带超时保护）
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)

        val (dbCourses, currentWeek, appSettings, currentStyle) = coroutineScope {
            val coursesDeferred = async {
                withTimeoutOrNull(3.seconds) {
                    repository.getWidgetCoursesByDateRange(today.toString(), tomorrow.toString()).first()
                } ?: emptyList()
            }
            val weekDeferred = async {
                withTimeoutOrNull(2.seconds) {
                    repository.getCurrentWeekFlow().first()
                } ?: 0
            }
            val settingsDeferred = async {
                withTimeoutOrNull(2.seconds) {
                    repository.getAppSettingsFlow().first()
                }
            }
            val styleDeferred = async {
                withTimeoutOrNull(2.seconds) {
                    styleSettingsRepository.getStyleOnce()
                }
            }
            DataFetchResult(
                coursesDeferred.await(),
                weekDeferred.await(),
                settingsDeferred.await(),
                styleDeferred.await()
            )
        }

        val finalStyleToSync = currentStyle?.toProto() ?: ScheduleGridStyle.DEFAULT.toProto()

        // 计算开学倒计时天数
        val semesterStartDateStr = appSettings?.semesterStartDate
        val daysUntilTermStart = if (!semesterStartDateStr.isNullOrEmpty()) {
            try {
                val startDate = LocalDate.parse(semesterStartDateStr)
                java.time.temporal.ChronoUnit.DAYS.between(today, startDate).toInt()
            } catch (_: Exception) {
                0
            }
        } else {
            0
        }

        // 获取周起始日（若拿不到则兜底为 1，即周一）
        val firstDayOfWeek = appSettings?.firstDayOfWeek ?: 1

        // 3. 构造数据快照 (Protobuf)
        val courseProtoList = dbCourses.map { course ->
            WidgetCourseProto(
                id = course.id,
                name = course.name,
                teacher = course.teacher,
                position = course.position,
                start_time = course.startTime,
                end_time = course.endTime,
                color_int = course.colorInt,
                is_skipped = course.isSkipped,
                date = course.date
            )
        }

        val snapshot = WidgetSnapshot(
            current_week = currentWeek,
            style = finalStyleToSync,
            courses = courseProtoList,
            days_until_term_start = daysUntilTermStart,
            first_day_of_week = firstDayOfWeek
        )

        // 4. 统一分发更新（仅更新存在实例的规格）
        for ((providerClass, renderFunc, ids) in activeTargets) {
            var successCount = 0
            for (appWidgetId in ids) {
                try {
                    val remoteViews = renderFunc(context, snapshot, appWidgetId)
                    appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
                    successCount++
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    Log.e("WidgetUpdateHelper", "规格 ${providerClass.simpleName} 实例 $appWidgetId 渲染失败", e)
                }
            }
            if (successCount > 0) {
                Log.d("WidgetUpdateHelper", "成功刷新规格 ${providerClass.simpleName} ($successCount/${ids.size} 个实例)")
            }
        }

    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        Log.e("WidgetUpdateHelper", "更新流程异常: ${e.stackTraceToString()}")
    }
}

private data class DataFetchResult(
    val dbCourses: List<com.xingheyuzhuan.shiguangschedule.data.db.widget.WidgetCourse>,
    val currentWeek: Int,
    val appSettings: com.xingheyuzhuan.shiguangschedule.data.db.widget.WidgetAppSettings?,
    val currentStyle: ScheduleGridStyle?
)