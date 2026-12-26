package com.xingheyuzhuan.shiguangschedule

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/** 导航状态容器：单根栈承载 MainHome 及二级页面，一级三位置由 currentTopLevel 驱动同一界面的 HorizontalPager 平移。 */
class NavigationState(
    val startRoute: Destination.MainDestination,
    currentTopLevel: MutableState<Destination.MainDestination>,
    val backStack: NavBackStack<Destination>
) {
    /** 当前选中的一级位置（今日 / 课表 / 设置）。 */
    var currentTopLevel: Destination.MainDestination by currentTopLevel

    /** 将栈转换为带独立 decorator 的 NavEntry 列表，二级页面与首页状态互不干扰。 */
    @Composable
    fun toDecoratedEntries(
        entryProvider: (Destination) -> NavEntry<Destination>
    ): List<NavEntry<Destination>> {
        val saveableDecorator = rememberSaveableStateHolderNavEntryDecorator<Destination>()
        val viewModelDecorator = rememberViewModelStoreNavEntryDecorator<Destination>()
        val decorators = remember(saveableDecorator, viewModelDecorator) {
            listOf(saveableDecorator, viewModelDecorator)
        }
        return rememberDecoratedNavEntries(
            backStack = backStack,
            entryDecorators = decorators,
            entryProvider = entryProvider
        )
    }
}

/** 导航操作器：负责修改 [NavigationState]，自身不保存可变状态。 */
class Navigator(private val state: NavigationState) {
    /** 切一级位置时平滑更新 currentTopLevel 并清理二级栈；二级页面压入当前栈。 */
    fun navigate(route: Destination) {
        if (route is Destination.MainDestination) {
            if (route != Destination.MainHome) {
                state.currentTopLevel = route
            }
            clearSecondaryStack()
        } else {
            val stack = state.backStack
            if (stack.lastOrNull() != route) stack.add(route)
        }
    }

    /** 外部入口专用：切到指定一级位置并把目标压入二级栈。 */
    fun navigateExternal(targetTab: Destination.MainDestination, route: Destination) {
        if (targetTab != Destination.MainHome) {
            state.currentTopLevel = targetTab
        }
        clearSecondaryStack()
        val stack = state.backStack
        if (stack.lastOrNull() != route) stack.add(route)
    }

    /** 只弹二级页面；栈底 MainHome 交由系统返回退出。 */
    fun goBack() {
        val stack = state.backStack
        if (stack.size > 1) {
            stack.removeLastOrNull()
        }
    }

    /** 清空二级页面，保留栈底 MainHome。 */
    fun clearSecondaryStack() {
        val stack = state.backStack
        while (stack.size > 1) stack.removeLastOrNull()
    }

    /** 当前真正显示的页面（当前栈顶）。 */
    fun currentRoute(): Destination =
        state.backStack.lastOrNull() ?: Destination.MainHome
}
