package com.nakibul.hassan.habitbuilder.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.ScreenPadding
import com.nakibul.hassan.habitbuilder.ui.component.TabBar
import com.nakibul.hassan.habitbuilder.ui.component.TabItem
import com.nakibul.hassan.habitbuilder.ui.habitform.HabitFormScreen
import com.nakibul.hassan.habitbuilder.ui.habitform.HabitLibraryScreen
import com.nakibul.hassan.habitbuilder.ui.progress.ProgressScreen
import com.nakibul.hassan.habitbuilder.ui.settings.ManageHabitsScreen
import com.nakibul.hassan.habitbuilder.ui.settings.NotificationSettingsScreen
import com.nakibul.hassan.habitbuilder.ui.settings.SettingsScreen
import com.nakibul.hassan.habitbuilder.ui.today.TodayScreen
import com.nakibul.hassan.habitbuilder.ui.welcome.WelcomeScreen
import kotlinx.serialization.Serializable

@Serializable
data object MainRoute

/** [id] is 0 for a new habit. */
@Serializable
data class FormRoute(val id: Long = 0, val reminder: Boolean = false, val preset: String = "")

@Serializable
data object WelcomeRoute

@Serializable
data object LibraryRoute

@Serializable
data object NotificationsRoute

@Serializable
data object ManageRoute

private val Tabs = listOf(
    TabItem("Today", AppIcons.Calendar),
    TabItem("Progress", AppIcons.Chart),
    TabItem("Settings", AppIcons.Gear),
)

@Composable
fun AppRoot(skipWelcome: Boolean, onWelcomeDone: () -> Unit) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    val start: Any = remember { if (skipWelcome) MainRoute else WelcomeRoute }
    NavHost(nav, start) {
        composable<WelcomeRoute> {
            WelcomeScreen {
                onWelcomeDone()
                nav.navigate(MainRoute) { popUpTo<WelcomeRoute> { inclusive = true } }
            }
        }
        composable<LibraryRoute> {
            HabitLibraryScreen(back) { name -> nav.navigate(FormRoute(preset = name)) { launchSingleTop = true } }
        }
        composable<MainRoute> {
            MainScreen(
                onForm = { nav.navigate(FormRoute(it)) { launchSingleTop = true } },
                onCreate = { nav.navigate(LibraryRoute) { launchSingleTop = true } },
                onNotifications = { nav.navigate(NotificationsRoute) { launchSingleTop = true } },
                onManage = { nav.navigate(ManageRoute) { launchSingleTop = true } },
            )
        }
        composable<ManageRoute> { ManageHabitsScreen(back, { nav.navigate(FormRoute(it)) { launchSingleTop = true } }) }
        composable<FormRoute> {
            // A new habit goes back to Today, not to the list it was picked from.
            HabitFormScreen(back, onAdded = { nav.popBackStack<MainRoute>(inclusive = false) })
        }
        composable<NotificationsRoute> { NotificationSettingsScreen(back, { nav.navigate(FormRoute(it, reminder = true)) { launchSingleTop = true } }) }
    }
}

@Composable
private fun MainScreen(onForm: (Long) -> Unit, onCreate: () -> Unit, onNotifications: () -> Unit, onManage: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var progressHabit by rememberSaveable { mutableLongStateOf(0L) }
    val padding = PaddingValues(
        start = ScreenPadding, end = ScreenPadding,
        top = 12.dp,
        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp,
    )
    val create = dropUnlessResumed { onCreate() }
    Box(Modifier.fillMaxSize()) {
        when (tab) {
            0 -> TodayScreen(padding, create, { progressHabit = it; tab = 1 })
            1 -> ProgressScreen(padding, progressHabit, { progressHabit = it }, onForm, create)
            else -> SettingsScreen(padding, onNotifications, onManage)
        }
        TabBar(Tabs, tab, { tab = it }, create, Modifier.align(Alignment.BottomCenter))
    }
}
