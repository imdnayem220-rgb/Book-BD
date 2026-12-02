package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first

private val Context.bookBdDataStore by preferencesDataStore(name = "bookbd_local_storage")

class LocalPersistenceStore(private val context: Context) : BookBDGateway {

    private val snapshotKey = stringPreferencesKey("bookbd_snapshot_v1")

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(PersistedAppSnapshot::class.java)

    override suspend fun loadPersistedState(): PersistedAppSnapshot {
        val prefs = context.dataStoreOrNull()
        val rawJson = prefs?.get(snapshotKey) ?: return PersistedAppSnapshot()
        return runCatching { adapter.fromJson(rawJson) }.getOrNull() ?: PersistedAppSnapshot()
    }

    override suspend fun saveSnapshot(snapshot: PersistedAppSnapshot) {
        val json = runCatching { adapter.toJson(snapshot) }.getOrNull() ?: return
        context.bookBdDataStore.edit { prefs ->
            prefs[snapshotKey] = json
        }
    }

    private suspend fun Context.dataStoreOrNull() =
        runCatching { bookBdDataStore.data.first() }.getOrNull()
}
