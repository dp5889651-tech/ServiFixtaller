package com.servifix.app.data

import android.content.Context

/** Guarda el token y los datos básicos del usuario entre aperturas de la app. */
class SessionStore(context: Context) {

    private val prefs = context.getSharedPreferences("servifix_session", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString("token", null)
        set(value) = prefs.edit().putString("token", value).apply()

    fun saveUser(user: UserDto) {
        prefs.edit()
            .putInt("id_usuario", user.idUsuario)
            .putString("usuario", user.usuario)
            .putInt("id_rol", user.idRol)
            .putString("rol", user.rol)
            .putString("nombre", user.nombre)
            .apply()
    }

    fun loadUser(): UserDto? {
        if (token == null) return null
        val usuario = prefs.getString("usuario", null) ?: return null
        return UserDto(
            idUsuario = prefs.getInt("id_usuario", 0),
            usuario = usuario,
            idRol = prefs.getInt("id_rol", 0),
            rol = prefs.getString("rol", null),
            nombre = prefs.getString("nombre", null)
        )
    }

    fun clear() = prefs.edit().clear().apply()
}
