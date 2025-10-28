# CS 501 Individual Assignment Question 2 — Counter++

## Explanation
- Counter++ is a reactive counter built with **ViewModel** and **StateFlow**.  
- It supports **+1**, **-1**, **Reset**, and an **Auto mode** that auto-increments the counter on a timer.  
- A **Settings** screen lets you configure the auto-increment **interval** (1–10 seconds).

## How to Use
1. Run the app.
2. Use **+1 / -1 / Reset** to change the count.
3. Tap **Turn Auto ON** to start auto-incrementing every *N* seconds (default 3).  
   The status shows **“Auto mode: ON/OFF”**.
4. Open **Settings** (top-right) to adjust the **interval**, then **Save**.
5. Return to the counter to see the updated behavior.

## Implementation
- **ViewModel (`CounterViewModel`)**: Holds a `MutableStateFlow<CounterUiState>` and exposes it as a `StateFlow` for unidirectional data flow.
- **Actions**: `increment()`, `decrement()`, `reset()`, `toggleAuto()`, `setInterval(seconds)`.
- **Auto mode**: A coroutine in `viewModelScope` runs a loop with `delay(intervalSec * 1000)` and increments the count until canceled.
- **UI**: Composables collect `StateFlow` via `collectAsState()`; navigation between **Counter** and **Settings** is a simple in-memory screen switch to keep dependencies light.
