package com.example.movillogin.ui.theme

import androidx.compose.runtime.mutableStateOf

object ThemeManager {
    var isDark = mutableStateOf(false)

    fun toggleTheme() {
        isDark.value = !isDark.value
    }
}
