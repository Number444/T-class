package com.xingheyuzhuan.shiguangschedule

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import kotlin.test.Test
import kotlin.test.assertEquals

class CoreNavigationTest {

    private fun createNavigator(
        start: Destination.MainDestination = Destination.CourseSchedule
    ): Pair<NavigationState, Navigator> {
        val currentTopLevel = mutableStateOf(start)
        val backStack = NavBackStack<Destination>(Destination.MainHome)
        val state = NavigationState(
            startRoute = start,
            currentTopLevel = currentTopLevel,
            backStack = backStack
        )
        return state to Navigator(state)
    }

    @Test
    fun initialRouteIsMainHome() {
        val (state, navigator) = createNavigator()
        assertEquals(Destination.MainHome, navigator.currentRoute())
        assertEquals(Destination.CourseSchedule, state.currentTopLevel)
        assertEquals(1, state.backStack.size)
    }

    @Test
    fun navigateToMainDestinationUpdatesTabAndClearsSecondaryStack() {
        val (state, navigator) = createNavigator()
        navigator.navigate(Destination.StyleSettings)
        navigator.navigate(Destination.ThemeSettings)
        assertEquals(3, state.backStack.size)
        assertEquals(Destination.ThemeSettings, navigator.currentRoute())

        navigator.navigate(Destination.TodaySchedule)
        assertEquals(Destination.TodaySchedule, state.currentTopLevel)
        assertEquals(Destination.MainHome, navigator.currentRoute())
        assertEquals(1, state.backStack.size)
    }

    @Test
    fun navigateToMainHomeDoesNotOverwriteCurrentTopLevel() {
        val (state, navigator) = createNavigator(Destination.TodaySchedule)
        navigator.navigate(Destination.Settings)
        navigator.navigate(Destination.MoreOptions)

        navigator.navigate(Destination.MainHome)
        assertEquals(Destination.Settings, state.currentTopLevel)
        assertEquals(Destination.MainHome, navigator.currentRoute())
        assertEquals(1, state.backStack.size)
    }

    @Test
    fun navigateDeduplicatesConsecutiveIdenticalSecondaryRoute() {
        val (state, navigator) = createNavigator()
        navigator.navigate(Destination.QuickActions)
        navigator.navigate(Destination.QuickActions)

        assertEquals(2, state.backStack.size)
        assertEquals(Destination.QuickActions, navigator.currentRoute())
    }

    @Test
    fun goBackPopsSecondaryRoutesUntilMainHome() {
        val (state, navigator) = createNavigator()
        navigator.navigate(Destination.Settings)
        navigator.navigate(Destination.MoreOptions)
        navigator.navigate(Destination.OpenSourceLicenses)

        assertEquals(Destination.OpenSourceLicenses, navigator.currentRoute())
        navigator.goBack()
        assertEquals(Destination.MoreOptions, navigator.currentRoute())
        navigator.goBack()
        assertEquals(Destination.MainHome, navigator.currentRoute())
        // 到达 MainHome 栈底后继续 goBack 不应清空栈底
        navigator.goBack()
        assertEquals(Destination.MainHome, navigator.currentRoute())
        assertEquals(1, state.backStack.size)
    }

    @Test
    fun navigateExternalSwitchesTabAndReplacesSecondaryStack() {
        val (state, navigator) = createNavigator(Destination.TodaySchedule)
        navigator.navigate(Destination.QuickActions)

        navigator.navigateExternal(Destination.Settings, Destination.BackupAndRestore)
        assertEquals(Destination.Settings, state.currentTopLevel)
        assertEquals(listOf(Destination.MainHome, Destination.BackupAndRestore), state.backStack.toList())
        assertEquals(Destination.BackupAndRestore, navigator.currentRoute())
    }
}
