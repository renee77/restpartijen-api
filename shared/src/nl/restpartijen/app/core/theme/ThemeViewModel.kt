package nl.restpartijen.app.core.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.io.IOException

/** Holds the theme choice for the whole app (US-15). */
class ThemeViewModel(private val store: ThemeStore) : ViewModel() {
    private val _themeMode = MutableStateFlow<ThemeMode?>(null)

    /** The current choice, or null as long as it has not been read yet. */
    val themeMode: StateFlow<ThemeMode?> = _themeMode.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = store.themeMode.first()
            // Only when still null: a choice made while the file was being read wins.
            _themeMode.compareAndSet(null, saved)
        }
    }

    /** Applies [mode] at once and saves it for the next start. */
    fun choose(mode: ThemeMode) {
        _themeMode.value = mode
        viewModelScope.launch {
            try {
                store.save(mode)
            } catch (_: IOException) {
                // Not saved, for example because the disk is full. The choice still holds until the app closes.
            }
        }
    }
}
