package com.deliverynotes.app

import android.app.Application
import com.deliverynotes.app.data.NoteRepository
import com.deliverynotes.app.data.SettingsStore

class DeliveryNotesApp : Application() {
    val repository: NoteRepository by lazy { NoteRepository.from(this) }
    val settings: SettingsStore by lazy { SettingsStore(this) }
}
