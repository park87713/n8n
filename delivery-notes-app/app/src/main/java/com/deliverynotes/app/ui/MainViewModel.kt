package com.deliverynotes.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deliverynotes.app.DeliveryNotesApp
import com.deliverynotes.app.data.DeliveryNote
import com.deliverynotes.app.data.SettingsStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as DeliveryNotesApp).repository
    private val settings = (app as DeliveryNotesApp).settings

    val notes = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var radius: Float
        get() = settings.matchRadiusMeters
        set(value) { settings.matchRadiusMeters = value }

    var voiceEnabled: Boolean
        get() = settings.voiceEnabled
        set(value) { settings.voiceEnabled = value }

    fun delete(note: DeliveryNote) = viewModelScope.launch { repo.delete(note) }

    fun save(note: DeliveryNote) = viewModelScope.launch { repo.upsert(note) }

    fun exportTo(uri: Uri, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = runCatching {
            val json = repo.exportToJson()
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
                it.write(json.toByteArray())
            }
        }.isSuccess
        onDone(ok)
    }

    fun importFrom(uri: Uri, onDone: (Int?) -> Unit) = viewModelScope.launch {
        val count = runCatching {
            val json = getApplication<Application>().contentResolver.openInputStream(uri)
                ?.bufferedReader()?.use { it.readText() } ?: error("empty")
            repo.importFromJson(json)
        }.getOrNull()
        onDone(count)
    }

    companion object {
        const val DEFAULT_RADIUS = SettingsStore.DEFAULT_RADIUS
    }
}
