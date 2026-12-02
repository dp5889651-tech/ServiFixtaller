package com.servifix.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.servifix.app.data.ApiClient
import com.servifix.app.data.CatalogDto
import com.servifix.app.data.CrudItemDto
import com.servifix.app.data.CrudListDto
import com.servifix.app.data.DashboardDto
import com.servifix.app.data.EstadoRequest
import com.servifix.app.data.FormDto
import com.servifix.app.data.ItemDto
import com.servifix.app.data.LoginRequest
import com.servifix.app.data.NewTicketRequest
import com.servifix.app.data.SessionStore
import com.servifix.app.data.TicketDto
import com.servifix.app.data.UserDto
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val session = SessionStore(app)
    private val api = ApiClient.create(session)

    var user by mutableStateOf<UserDto?>(session.loadUser())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var info by mutableStateOf<String?>(null)
        private set

    var dashboard by mutableStateOf<DashboardDto?>(null)
        private set
    var tickets by mutableStateOf<List<TicketDto>>(emptyList())
        private set
    var catalogo by mutableStateOf<CatalogDto?>(null)
        private set
    var items by mutableStateOf<List<ItemDto>>(emptyList())
        private set
    var crudLista by mutableStateOf<CrudListDto?>(null)
        private set
    var form by mutableStateOf<FormDto?>(null)
        private set

    fun clearMessages() {
        error = null
        info = null
    }

    /** Ejecuta una llamada a la API manejando carga, errores y sesión vencida. */
    private fun lanzar(block: suspend () -> Unit) {
        viewModelScope.launch {
            loading = true
            error = null
            try {
                block()
            } catch (t: Throwable) {
                if (ApiClient.esNoAutorizado(t) && user != null) {
                    cerrarSesion()
                    error = "Tu sesión expiró. Inicia sesión de nuevo."
                } else {
                    error = ApiClient.mensaje(t)
                }
            } finally {
                loading = false
            }
        }
    }

    fun login(usuario: String, password: String, onOk: () -> Unit) = lanzar {
        val r = api.login(LoginRequest(usuario.trim(), password))
        session.token = r.token
        session.saveUser(r.user)
        user = r.user
        onOk()
    }

    fun cerrarSesion() {
        session.clear()
        user = null
        dashboard = null
        tickets = emptyList()
        items = emptyList()
        catalogo = null
        crudLista = null
        form = null
    }

    fun cargarDashboard() = lanzar { dashboard = api.dashboard() }

    fun cargarTickets() = lanzar { tickets = api.tickets().items }

    fun cargarCatalogos() = lanzar { catalogo = api.catalogos() }

    fun cargarLista(recurso: String) = lanzar {
        items = emptyList()
        items = api.lista(recurso).items
    }

    fun crearTicket(req: NewTicketRequest, onOk: () -> Unit) = lanzar {
        val r = api.crearTicket(req)
        info = r.mensaje
        onOk()
    }

    fun cambiarEstado(ticket: TicketDto, estado: String) = lanzar {
        api.cambiarEstado(ticket.idTicket, EstadoRequest(estado))
        tickets = api.tickets().items
        info = "Ticket #${ticket.idTicket} actualizado a $estado"
    }

    // ---- CRUD genérico ----
    fun cargarCrud(key: String, padre: String?) = lanzar {
        crudLista = null
        crudLista = api.crudLista(key, padre)
    }

    fun cargarForm(key: String, id: String?, padre: String?) = lanzar {
        form = null
        form = api.crudForm(key, id, padre)
    }

    fun guardarCrud(
        key: String,
        id: String?,
        padre: String?,
        valores: Map<String, String>,
        onOk: () -> Unit
    ) = lanzar {
        val cuerpo = if (padre != null) valores + ("padre" to padre) else valores
        val r = if (id == null) api.crudCrear(key, cuerpo) else api.crudEditar(key, id, cuerpo)
        info = r.mensaje
        onOk()
    }

    fun cambiarActivo(key: String, padre: String?, item: CrudItemDto, activo: Boolean) = lanzar {
        val r = api.crudActivo(key, item.id, mapOf("activo" to activo))
        info = r.mensaje
        crudLista = api.crudLista(key, padre)
    }

    fun eliminarCrud(key: String, padre: String?, item: CrudItemDto) = lanzar {
        val r = api.crudEliminar(key, item.id)
        info = r.mensaje
        crudLista = api.crudLista(key, padre)
    }
}
