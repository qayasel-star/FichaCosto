package com.fichacosto.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val fichas = mutableStateListOf<Ficha>()
    var currentId by mutableStateOf<String?>(null)

    private val prefs = app.getSharedPreferences("ui", Context.MODE_PRIVATE)

    /** "system", "light" o "dark". */
    var themeMode by mutableStateOf(prefs.getString("theme", "system") ?: "system")
        private set

    fun cycleTheme() {
        themeMode = when (themeMode) {
            "system" -> "light"
            "light" -> "dark"
            else -> "system"
        }
        prefs.edit().putString("theme", themeMode).apply()
    }

    init { fichas.addAll(Storage.load(app)) }

    private fun persist() = Storage.save(getApplication(), fichas.toList())

    fun update(f: Ficha) {
        val i = fichas.indexOfFirst { it.id == f.id }
        if (i >= 0) fichas[i] = f else fichas.add(0, f)
        persist()
    }

    fun newFicha() {
        val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        val f = Ficha(date = today)
        fichas.add(0, f)
        currentId = f.id
        persist()
    }

    /** Cierra la ficha abierta; si no tiene datos, la elimina tras la animación de salida. */
    fun closeCurrent() {
        val id = currentId ?: return
        val blank = fichas.firstOrNull { it.id == id }?.isBlank == true
        currentId = null
        if (blank) viewModelScope.launch {
            delay(500)
            fichas.removeAll { it.id == id }
            persist()
        }
    }

    fun duplicate(id: String) {
        val src = fichas.firstOrNull { it.id == id } ?: return
        fichas.add(0, src.cloned())
        persist()
    }

    /** Devuelve cuántas fichas nuevas se añadieron, o -1 si el archivo no es una copia válida. */
    fun importJson(text: String): Int {
        return try {
            val arr = JSONObject(text).optJSONArray("fichas") ?: return -1
            var added = 0
            for (i in 0 until arr.length()) {
                val f = arr.getJSONObject(i).toFicha()
                if (fichas.none { it.id == f.id }) { fichas.add(f); added++ }
            }
            persist()
            added
        } catch (e: Exception) {
            -1
        }
    }

    fun delete(id: String) {
        fichas.removeAll { it.id == id }
        if (currentId == id) currentId = null
        persist()
    }
}
