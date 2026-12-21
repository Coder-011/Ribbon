package app.ribbon

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.ribbon.ui.BottomNav
import app.ribbon.ui.CalendarScreen
import app.ribbon.ui.EditorScreen
import app.ribbon.ui.FavoritesScreen
import app.ribbon.ui.JournalScreen
import app.ribbon.ui.LocalTheme
import app.ribbon.ui.LockScreen
import app.ribbon.ui.MemoriesScreen
import app.ribbon.ui.ReaderScreen
import app.ribbon.ui.RecoveryScreen
import app.ribbon.ui.RibbonTheme
import app.ribbon.ui.SearchScreen
import app.ribbon.ui.SetupScreen

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Hide in recents and block screenshots.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent { RibbonTheme { Root(vm) } }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Auto-lock after 1 minute in the background.
        if (stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > 60_000L) vm.lock()
    }
}

@Composable
private fun Root(vm: AppViewModel) {
    val t = LocalTheme.current
    val stage = vm.stage
    val showsNav = stage == Stage.Unlocked && vm.dest == null
    BackHandler(enabled = vm.dest != null) { vm.back() }
    Box(
        Modifier.fillMaxSize().background(t.background).statusBarsPadding()
            .then(if (showsNav) Modifier else Modifier.navigationBarsPadding()).imePadding()
    ) {
        when (stage) {
            Stage.Setup -> SetupScreen(vm)
            Stage.Lock -> LockScreen(vm)
            is Stage.RecoveryKey -> RecoveryScreen(vm, stage.key)
            Stage.Unlocked -> when (val d = vm.dest) {
                is Dest.Reader -> ReaderScreen(vm, d.id)
                is Dest.Editor -> EditorScreen(vm, d.id, d.date)
                Dest.Favorites -> FavoritesScreen(vm)
                null -> Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                        when (vm.tab) {
                            0 -> JournalScreen(vm)
                            1 -> CalendarScreen(vm)
                            2 -> MemoriesScreen(vm)
                            else -> SearchScreen(vm)
                        }
                    }
                    BottomNav(vm.tab) { vm.tab = it }
                }
            }
        }
    }
}
