package cl.zaror.alertas.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class InMemoryPreferencesDataStore(
    initial: Preferences = emptyPreferences()
) : DataStore<Preferences> {

    private val estado = MutableStateFlow(initial)
    private val mutex = Mutex()

    override val data: Flow<Preferences> = estado

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences
    ): Preferences {
        return mutex.withLock {
            val actualizado = transform(estado.value)
            estado.value = actualizado
            actualizado
        }
    }
}
