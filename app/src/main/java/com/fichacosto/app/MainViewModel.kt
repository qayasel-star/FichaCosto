package com.fichacosto.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val fichas = mutableStateListOf<Ficha>()
    var currentId by mutableStateOf<String?>(null)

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

    fun duplicate(id: String) {
        val src = fichas.firstOrNull { it.id == id } ?: return
        fichas.add(0, src.copy(
            id = UUID.randomUUID().toString(),
            product = src.product + " (copia)",
            materials = src.materials.map { it.copy(id = UUID.randomUUID().toString()) },
            labor = src.labor.map { it.copy(id = UUID.randomUUID().toString()) },
            otherDirect = src.otherDirect.map { it.copy(id = UUID.randomUUID().toString()) },
            associated = src.associated.map { it.copy(id = UUID.randomUUID().toString()) }
        ))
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
