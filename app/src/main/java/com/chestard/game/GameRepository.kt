package com.chestard.game

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.store by preferencesDataStore("chestard")

class GameRepository(context: Context) {
    private val store = context.applicationContext.store
    private val key = stringPreferencesKey("profile_v1")

    suspend fun read() = store.data.first()[key]?.let(Snapshot::decode) ?: Profile()

    suspend fun write(data: Profile) {
        store.edit { it[key] = Snapshot.encode(data) }
    }
}
