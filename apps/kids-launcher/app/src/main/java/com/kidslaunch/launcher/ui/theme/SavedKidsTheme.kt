package com.kidslaunch.launcher.ui.theme

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.launcherAppearance by preferencesDataStore(name = "launcher_appearance")
private val darkThemeKey = booleanPreferencesKey("dark_theme")

@Composable
fun SavedKidsTheme(content: @Composable (onToggleTheme: () -> Unit) -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = context.launcherAppearance
    val savedMode = remember(store) {
        store.data.catch { failure ->
            if (failure is IOException) emit(emptyPreferences()) else throw failure
        }.map { it[darkThemeKey] ?: true }
    }
    val dark by savedMode.collectAsStateWithLifecycle(initialValue = true)
    val scope = rememberCoroutineScope()
    KidsTheme(dark = dark) {
        content {
            scope.launch {
                try {
                    store.edit { it[darkThemeKey] = !(it[darkThemeKey] ?: true) }
                } catch (_: IOException) {
                    Toast.makeText(context, "Mode tampilan belum bisa disimpan", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
