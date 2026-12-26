package com.xingheyuzhuan.shiguangschedule.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.geometry.Rect
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.Destination
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.account_circle_24px
import shiguangschedule.shared.generated.resources.account_circle_filled_24px
import shiguangschedule.shared.generated.resources.nav_course_schedule
import shiguangschedule.shared.generated.resources.nav_settings
import shiguangschedule.shared.generated.resources.nav_today_schedule
import shiguangschedule.shared.generated.resources.view_agenda_24px
import shiguangschedule.shared.generated.resources.view_agenda_filled_24px
import shiguangschedule.shared.generated.resources.view_week_24px
import shiguangschedule.shared.generated.resources.view_week_filled_24px
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils

private data class NavItemData(
    val label: String,
    val destination: Destination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/** 导航栏占用的底部高度，供页面计算滚动内容留白。 */
val LocalScaffoldPadding = compositionLocalOf { PaddingValues(0.dp) }

/** 当前页面主内容的实时背景模糊层，供悬浮玻璃组件与弹层复用。 */
val LocalPageBackdrop = compositionLocalOf<Backdrop?> { null }

/** 同窗口 OS4 玻璃下拉弹层宿主状态，确保 GlassDropdownPopup 与页面 backdrop 坐标严格对齐。 */
class GlassDropdownHostState {
    var ownerId: Any? by mutableStateOf(null)
        private set
    var show: Boolean by mutableStateOf(false)
        private set
    var anchorBounds: Rect by mutableStateOf(Rect.Zero)
        private set
    var onDismissCallback: (() -> Unit)? by mutableStateOf(null)
        private set
    var content: (@Composable ColumnScope.() -> Unit)? by mutableStateOf(null)
        private set

    fun open(
        owner: Any,
        bounds: Rect,
        onDismiss: () -> Unit,
        menuContent: @Composable ColumnScope.() -> Unit,
    ) {
        ownerId = owner
        anchorBounds = bounds
        onDismissCallback = onDismiss
        content = menuContent
        show = true
    }

    fun close(owner: Any) {
        if (ownerId === owner) {
            show = false
            onDismissCallback = null
        }
    }

    fun dismissFromOutside() {
        if (!show) return
        show = false
        val callback = onDismissCallback
        onDismissCallback = null
        callback?.invoke()
    }
}

val LocalGlassDropdownHost = compositionLocalOf<GlassDropdownHostState?> { null }

/** 页面可请求隐藏导航栏，用于浮层与导航栏冲突的场景。 */
object NavigationBarController {
    var isHiddenRequested by mutableStateOf(false)
        private set

    var popupOcclusionCount by mutableIntStateOf(0)
        private set

    val isOccludedByPopup: Boolean
        get() = popupOcclusionCount > 0

    fun requestHidden(hidden: Boolean) {
        isHiddenRequested = hidden
    }

    fun pushPopupOcclusion() {
        popupOcclusionCount += 1
    }

    fun popPopupOcclusion() {
        popupOcclusionCount = (popupOcclusionCount - 1).coerceAtLeast(0)
    }
}

/** 自适应导航脚手架：窄屏使用悬浮胶囊栏，中/大屏使用 Material3 官方导航组件。 */
@Composable
fun AdaptiveNavigationScaffold(
    currentDestination: Destination,
    currentTopLevel: Destination.MainDestination,
    onTabSelected: (Destination) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val todayLabel = stringResource(Res.string.nav_today_schedule)
    val courseLabel = stringResource(Res.string.nav_course_schedule)
    val settingsLabel = stringResource(Res.string.nav_settings)

    val todaySelectedIcon = vectorResource(Res.drawable.view_agenda_filled_24px)
    val todayUnselectedIcon = vectorResource(Res.drawable.view_agenda_24px)
    val courseSelectedIcon = vectorResource(Res.drawable.view_week_filled_24px)
    val courseUnselectedIcon = vectorResource(Res.drawable.view_week_24px)
    val settingsSelectedIcon = vectorResource(Res.drawable.account_circle_filled_24px)
    val settingsUnselectedIcon = vectorResource(Res.drawable.account_circle_24px)

    val navItems = remember(
        todayLabel, courseLabel, settingsLabel,
        todaySelectedIcon, todayUnselectedIcon,
        courseSelectedIcon, courseUnselectedIcon,
        settingsSelectedIcon, settingsUnselectedIcon,
    ) {
        listOf(
            NavItemData(
                label = todayLabel,
                destination = Destination.TodaySchedule,
                selectedIcon = todaySelectedIcon,
                unselectedIcon = todayUnselectedIcon,
            ),
            NavItemData(
                label = courseLabel,
                destination = Destination.CourseSchedule,
                selectedIcon = courseSelectedIcon,
                unselectedIcon = courseUnselectedIcon,
            ),
            NavItemData(
                label = settingsLabel,
                destination = Destination.Settings,
                selectedIcon = settingsSelectedIcon,
                unselectedIcon = settingsUnselectedIcon,
            ),
        )
    }

    val layoutType = NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(
        currentWindowAdaptiveInfoV2()
    )

    LaunchedEffect(currentDestination, currentTopLevel) {
        NavigationBarController.requestHidden(false)
    }

    if (layoutType == NavigationSuiteType.NavigationBar) {
        CompactNavigation(
            navItems = navItems,
            currentDestination = currentDestination,
            currentTopLevel = currentTopLevel,
            onTabSelected = onTabSelected,
            content = content,
        )
    } else {
        ExpandedNavigation(
            navItems = navItems,
            currentTopLevel = currentTopLevel,
            onTabSelected = onTabSelected,
            layoutType = layoutType,
            content = content,
        )
    }
}

/** 窄屏布局：内容铺满并捕获实时背景层，HyperOS 4 柔光玻璃胶囊导航栏悬浮于底部。 */
@Composable
private fun CompactNavigation(
    navItems: List<NavItemData>,
    currentDestination: Destination,
    currentTopLevel: Destination.MainDestination,
    onTabSelected: (Destination) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val density = LocalDensity.current
    var barHeightPx by remember { mutableIntStateOf(0) }
    val navBarBottom = WindowInsets.navigationBars
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()
    val barBottomPadding = (navBarBottom + 4.dp).coerceAtLeast(24.dp)
    val barHeightDp = if (barHeightPx > 0) with(density) { barHeightPx.toDp() } else 64.dp
    val clearance = barHeightDp + barBottomPadding
    val surfaceColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
    val dropdownHostState = remember { GlassDropdownHostState() }
    val dismissDropdown = remember(dropdownHostState) { { dropdownHostState.dismissFromOutside() } }

    LaunchedEffect(currentDestination, currentTopLevel) {
        if (dropdownHostState.show) {
            dropdownHostState.dismissFromOutside()
        }
    }

    val reserveNavigationSpace = !NavigationBarController.isHiddenRequested &&
        currentDestination is Destination.MainDestination
    val showNavigation = reserveNavigationSpace && !NavigationBarController.isOccludedByPopup
    val selectedIndex = navItems.indexOfFirst { it.destination == currentTopLevel }.coerceAtLeast(0)
    val glassItems = remember(navItems, selectedIndex) {
        navItems.mapIndexed { idx, item ->
            GlassNavigationItem(
                icon = if (idx == selectedIndex) item.selectedIcon else item.unselectedIcon,
                label = item.label,
                contentDescription = item.label,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalScaffoldPadding provides
                if (reserveNavigationSpace) PaddingValues(bottom = clearance) else PaddingValues(0.dp),
            LocalPageBackdrop provides backdrop,
            LocalGlassDropdownHost provides dropdownHostState,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
            ) {
                content(PaddingValues(0.dp))
            }
        }

        GlassNavigationBar(
            items = glassItems,
            selectedIndex = selectedIndex,
            onSelect = { index ->
                navItems.getOrNull(index)?.let { onTabSelected(it.destination) }
            },
            backdrop = backdrop,
            visible = showNavigation,
            defaultWindowInsetsPadding = false,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = barBottomPadding)
                .widthIn(max = 280.dp)
                .onSizeChanged { barHeightPx = it.height },
        )

        GlassDropdownPopup(
            show = dropdownHostState.show,
            onDismissRequest = dismissDropdown,
            anchorBounds = dropdownHostState.anchorBounds,
            backdrop = backdrop,
        ) {
            dropdownHostState.content?.invoke(this)
        }

        MiuixPopupUtils.MiuixPopupHost()
    }
}

/** 中/大屏布局：使用官方 NavigationSuite 侧边导航。 */
@Composable
private fun ExpandedNavigation(
    navItems: List<NavItemData>,
    currentTopLevel: Destination.MainDestination,
    onTabSelected: (Destination) -> Unit,
    layoutType: NavigationSuiteType,
    content: @Composable (PaddingValues) -> Unit,
) {
    val navigationState = rememberNavigationSuiteScaffoldState()
    NavigationSuiteScaffoldLayout(
        navigationSuiteType = layoutType,
        state = navigationState,
        navigationSuite = {
            NavigationSuite(
                layoutType = layoutType,
                content = {
                    navItems.forEach { item ->
                        val selected = currentTopLevel == item.destination
                        item(
                            selected = selected,
                            onClick = { if (!selected) onTabSelected(item.destination) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                )
                            },
                            label = { Text(item.label) },
                        )
                    }
                },
            )
        },
        content = {
            val surfaceColor = MiuixTheme.colorScheme.surface
            val backdrop = rememberLayerBackdrop {
                drawRect(surfaceColor)
                drawContent()
            }
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(
                    LocalScaffoldPadding provides PaddingValues(0.dp),
                    LocalPageBackdrop provides backdrop,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(backdrop)
                    ) {
                        content(PaddingValues())
                    }
                }
                MiuixPopupUtils.MiuixPopupHost()
            }
        },
    )
}