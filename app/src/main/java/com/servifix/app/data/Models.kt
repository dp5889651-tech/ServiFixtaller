package com.servifix.app.data

import com.google.gson.annotations.SerializedName

data class LoginRequest(val usuario: String, val password: String)

data class UserDto(
    @SerializedName("id_usuario") val idUsuario: Int,
    val usuario: String,
    @SerializedName("id_rol") val idRol: Int,
    val rol: String?,
    val nombre: String?
)

data class LoginResponse(val token: String, val user: UserDto)

data class CardDto(val label: String, val value: Int)

data class DashboardDto(val cards: List<CardDto>, val prioridades: List<CardDto>)

data class TicketDto(
    @SerializedName("id_ticket") val idTicket: Int,
    val titulo: String,
    val descripcion: String?,
    val estado: String,
    val prioridad: String,
    @SerializedName("fecha_creacion") val fechaCreacion: String?,
    @SerializedName("fecha_cierre") val fechaCierre: String?,
    @SerializedName("id_tecnico") val idTecnico: Int,
    val equipo: String?,
    val empleado: String?,
    val tecnico: String?
)

data class TicketsResponse(val items: List<TicketDto>)

data class NewTicketRequest(
    val titulo: String,
    val descripcion: String,
    val prioridad: String,
    @SerializedName("id_equipo") val idEquipo: Int,
    @SerializedName("id_empleado") val idEmpleado: Int,
    @SerializedName("id_tecnico") val idTecnico: Int
)

data class EstadoRequest(val estado: String)

data class OptionDto(val id: Int, val nombre: String)

data class CatalogDto(
    val equipos: List<OptionDto>,
    val empleados: List<OptionDto>,
    val tecnicos: List<OptionDto>
)

data class ItemDto(val id: String?, val title: String?, val subtitle: String?, val extra: String?)

data class ItemsResponse(val items: List<ItemDto>)

data class MessageResponse(val ok: Boolean?, val mensaje: String?, val error: String?)

// ---- CRUD genérico (formularios descritos por la API) ----
data class OpcionDto(val id: String, val nombre: String)

data class CampoDto(
    val name: String,
    val label: String,
    val tipo: String,
    val requerido: Boolean,
    val ayuda: String?,
    val valor: String?,
    val opciones: List<OpcionDto>?
)

data class FormDto(val titulo: String, val campos: List<CampoDto>)

data class CrudItemDto(
    val id: String,
    val title: String?,
    val subtitle: String?,
    val extra: String?,
    val activo: Boolean?
)

data class HijoDto(val key: String, val label: String)

data class CrudListDto(
    val titulo: String,
    val singular: String,
    @SerializedName("tiene_activo") val tieneActivo: Boolean,
    @SerializedName("puede_eliminar") val puedeEliminar: Boolean,
    val hijos: List<HijoDto>?,
    val items: List<CrudItemDto>
)
