package ru.nickzhirnoff2.bulbapp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import ru.nickzhirnoff2.bulbapp.models.Avatar
import ru.nickzhirnoff2.bulbapp.models.AvatarColor
import ru.nickzhirnoff2.bulbapp.models.AvatarIcon

private val Context.avatarDataStore by preferencesDataStore(name = "avatar")

/**
 * Local avatar storage — the icon and the color live in DataStore and never
 * reach the backend (the API has no avatar endpoint for them yet).
 */
class AvatarStore(context: Context, private val scope: CoroutineScope) {

    private val dataStore = context.applicationContext.avatarDataStore

    private val _avatar = MutableStateFlow(Avatar.DEFAULT)
    val avatar: StateFlow<Avatar> = _avatar.asStateFlow()

    init {
        scope.launch {
            val prefs = dataStore.data.first()
            val icon = prefs[ICON_KEY]?.let {
                runCatching { AvatarIcon.valueOf(it) }.getOrNull()
            }
            val color = prefs[COLOR_KEY]?.let {
                runCatching { AvatarColor.valueOf(it) }.getOrNull()
            }
            if (icon != null || color != null) {
                _avatar.value = Avatar(icon ?: Avatar.DEFAULT.icon, color ?: Avatar.DEFAULT.color)
            }
        }
    }

    fun save(value: Avatar) {
        _avatar.value = value
        scope.launch {
            dataStore.edit {
                it[ICON_KEY] = value.icon.name
                it[COLOR_KEY] = value.color.name
            }
        }
    }

    private companion object {
        val ICON_KEY = stringPreferencesKey("avatar.icon")
        val COLOR_KEY = stringPreferencesKey("avatar.color")
    }
}
