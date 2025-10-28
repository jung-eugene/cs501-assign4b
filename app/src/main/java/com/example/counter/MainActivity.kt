package com.example.counter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.counter.ui.theme.CounterTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CounterUiState(
    val count: Int = 0,
    val autoOn: Boolean = false,
    val intervalSec: Int = 3 // default 3s
)

class CounterViewModel : ViewModel() {

    // Single source of truth for UI (unidirectional data flow)
    private val _uiState = MutableStateFlow(CounterUiState())
    val uiState: StateFlow<CounterUiState> = _uiState.asStateFlow()

    // Keeps reference to the auto-increment coroutine so we can cancel/restart it
    private var autoJob: Job? = null

    fun increment() = _uiState.update { it.copy(count = it.count + 1) }
    fun decrement() = _uiState.update { it.copy(count = it.count - 1) }
    fun reset()     = _uiState.update { it.copy(count = 0) }

    fun toggleAuto() {
        val nowOn = !_uiState.value.autoOn
        _uiState.update { it.copy(autoOn = nowOn) }
        restartAutoIfNeeded()
    }

    fun setInterval(seconds: Int) {
        // Clamp interval to a sane range to avoid extreme delays
        val clamped = seconds.coerceIn(1, 10)
        _uiState.update { it.copy(intervalSec = clamped) }
        // Apply new interval immediately if Auto is on
        if (_uiState.value.autoOn) restartAutoIfNeeded()
    }

    private fun restartAutoIfNeeded() {
        // Always cancel old job before starting a new one
        autoJob?.cancel()
        if (_uiState.value.autoOn) {
            autoJob = viewModelScope.launch {
                while (true) {
                    delay(_uiState.value.intervalSec * 1000L)
                    // Periodic tick → increment count
                    _uiState.update { it.copy(count = it.count + 1) }
                }
            }
        }
    }

    // Tiny helper so we don't import kotlinx.coroutines.flow.update
    private inline fun <T> MutableStateFlow<T>.update(transform: (T) -> T) {
        value = transform(value)
    }
}

private enum class Screen { Counter, Settings }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CounterTheme {
                AppRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class) // fix TopAppBar error
@Composable
fun AppRoot(vm: CounterViewModel = viewModel()) {
    var screen by remember { mutableStateOf(Screen.Counter) }
    // Collect StateFlow as State for Compose
    val state by vm.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (screen == Screen.Counter) "Counter++" else "Settings") },
                actions = {
                    // Simple 2-screen swap to avoid extra nav dependencies
                    if (screen == Screen.Counter) {
                        TextButton(onClick = { screen = Screen.Settings }) { Text("Settings") }
                    } else {
                        TextButton(onClick = { screen = Screen.Counter }) { Text("Done") }
                    }
                }
            )
        }
    ) { inner ->
        Box(Modifier.padding(inner).fillMaxSize()) {
            when (screen) {
                Screen.Counter  -> CounterScreen(state, vm)
                Screen.Settings -> SettingsScreen(state, vm)
            }
        }
    }
}

@Composable
private fun CounterScreen(state: CounterUiState, vm: CounterViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Count: ${state.count}", style = MaterialTheme.typography.headlineMedium)
        Text(text = "Auto mode: ${if (state.autoOn) "ON" else "OFF"}")

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = vm::decrement) { Text("-1") }
            Button(onClick = vm::increment) { Text("+1") }
            OutlinedButton(onClick = vm::reset) { Text("Reset") }
        }

        Spacer(Modifier.height(16.dp))

        // Toggles background auto-increment coroutine
        Button(onClick = vm::toggleAuto) {
            Text(if (state.autoOn) "Turn Auto OFF" else "Turn Auto ON")
        }

        Spacer(Modifier.height(24.dp))
        Text("Interval: every ${state.intervalSec} second(s)")
    }
}

@Composable
private fun SettingsScreen(state: CounterUiState, vm: CounterViewModel) {
    // Local slider state mirrors the current interval; saved on "Save"
    var tmp by remember(state.intervalSec) { mutableStateOf(state.intervalSec.toFloat()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Auto-increment interval", style = MaterialTheme.typography.titleMedium)
        Text("Every ${tmp.toInt()} second(s)")
        Slider(
            value = tmp,
            onValueChange = { tmp = it },
            valueRange = 1f..10f,
            steps = 8
        )
        Button(onClick = { vm.setInterval(tmp.toInt()) }) { Text("Save") }
        Text(
            "Tip: When Auto mode is ON, the counter will increment every ${state.intervalSec} second(s).",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewCounter() {
    CounterTheme {
        AppRoot()
    }
}
