@file:OptIn(ExperimentalMaterial3Api::class)

package com.servifix.app.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.servifix.app.R
import com.servifix.app.data.CrudItemDto
import com.servifix.app.data.FormDto
import com.servifix.app.data.NewTicketRequest
import com.servifix.app.data.TicketDto

private val ESTADOS = listOf("Abierto", "En proceso", "Cerrado")
private val PRIORIDADES = listOf("Baja", "Media", "Alta")

/** Módulos de solo lectura: (recurso de la API, título, roles que lo ven). 1=Admin, 3=Técnico. */
private data class Modulo(val recurso: String, val titulo: String, val roles: List<Int>)

private val MODULOS = listOf(
    Modulo("solicitudes", "Solicitudes de clientes", listOf(1, 3)),
    Modulo("log_acceso", "Registro de accesos", listOf(1))
)

/** Módulos con crear / editar / activar / eliminar (solo Administrador, igual que la web). */
private val CRUD_MODULOS = listOf(
    "empresas" to "Clientes / Empresas",
    "usuarios_sistema" to "Usuarios del sistema",
    "empleados" to "Empleados",
    "usuarios_cliente" to "Usuarios cliente",
    "tecnicos" to "Técnicos",
    "equipos" to "Equipos",
    "switches" to "Switches",
    "servidores" to "Servidores",
    "vlans" to "VLANs",
    "escaneos" to "Escaneos de seguridad",
    "mantenimientos" to "Mantenimientos"
)

// ----------------------------------------------------------------------
// Navegación
// ----------------------------------------------------------------------
@Composable
fun ServiFixApp(vm: AppViewModel = viewModel()) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF0B5CAD))) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val nav = rememberNavController()
            val start = if (vm.user != null) "home" else "login"

            // Si la sesión se cierra (botón Salir o token vencido) vuelve al login.
            LaunchedEffect(vm.user) {
                val actual = nav.currentDestination?.route
                if (vm.user == null && actual != null && actual != "login") {
                    nav.navigate("login") { popUpTo(nav.graph.id) { inclusive = true } }
                }
            }

            NavHost(navController = nav, startDestination = start) {
                composable("login") {
                    LoginScreen(vm) {
                        nav.navigate("home") { popUpTo("login") { inclusive = true } }
                    }
                }
                composable("home") { HomeScreen(vm, nav) }
                composable("tickets") { TicketsScreen(vm, nav) }
                composable("portal") { PortalScreen(nav) }  // Lab 1: WebView embebido
                composable("ticket_nuevo") { NuevoTicketScreen(vm, nav) }
                composable("crud/{key}/{padre}") { entry ->
                    val key = entry.arguments?.getString("key").orEmpty()
                    val padre = entry.arguments?.getString("padre")?.takeIf { it != "-" }
                    CrudListScreen(vm, nav, key, padre)
                }
                composable("crudform/{key}/{padre}/{id}") { entry ->
                    val key = entry.arguments?.getString("key").orEmpty()
                    val padre = entry.arguments?.getString("padre")?.takeIf { it != "-" }
                    val id = entry.arguments?.getString("id")?.takeIf { it != "-" }
                    CrudFormScreen(vm, nav, key, padre, id)
                }
                composable("lista/{recurso}") { entry ->
                    val recurso = entry.arguments?.getString("recurso").orEmpty()
                    ListaScreen(vm, nav, recurso)
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Componentes comunes
// ----------------------------------------------------------------------
@Composable
private fun Banner(vm: AppViewModel) {
    vm.error?.let {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFDE7E7)),
            modifier = Modifier.fillMaxWidth()
        ) { Text(it, color = Color(0xFF9B1C1C), modifier = Modifier.padding(12.dp)) }
    }
    vm.info?.let {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE6F4EA)),
            modifier = Modifier.fillMaxWidth()
        ) { Text(it, color = Color(0xFF1E6B34), modifier = Modifier.padding(12.dp)) }
    }
}

@Composable
private fun <T> Picker(
    label: String,
    selected: String?,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (selected == null) label else "$label: $selected")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion.second) },
                    onClick = {
                        onSelect(opcion.first)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun colorEstado(estado: String) = when (estado) {
    "Abierto" -> Color(0xFFB45309)
    "En proceso" -> Color(0xFF1D4ED8)
    else -> Color(0xFF15803D)
}

// ----------------------------------------------------------------------
// Login
// ----------------------------------------------------------------------
@Composable
fun LoginScreen(vm: AppViewModel, onLoggedIn: () -> Unit) {
    var usuario by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_servifix),
            contentDescription = "Logo de ServiFix",
            modifier = Modifier.size(110.dp)
        )
        Text("ServiFix", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Soporte técnico y gestión de redes", modifier = Modifier.padding(bottom = 24.dp))

        OutlinedTextField(
            value = usuario,
            onValueChange = { usuario = it },
            label = { Text("Correo o usuario") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )

        Column(modifier = Modifier.padding(vertical = 12.dp)) { Banner(vm) }

        Button(
            onClick = { vm.login(usuario, password, onLoggedIn) },
            enabled = !vm.loading && usuario.isNotBlank() && password.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (vm.loading) CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
            else Text("Ingresar")
        }
    }
}

// ----------------------------------------------------------------------
// Inicio (dashboard + menú por rol)
// ----------------------------------------------------------------------
@Composable
fun HomeScreen(vm: AppViewModel, nav: NavHostController) {
    val rol = vm.user?.idRol ?: 0
    val puedeVerPanel = rol == 1 || rol == 3
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        vm.clearMessages()
        if (puedeVerPanel) vm.cargarDashboard()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_servifix),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Text("  ServiFix")
                    }
                },
                actions = { TextButton(onClick = { vm.cerrarSesion() }) { Text("Salir") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Hola, ${vm.user?.nombre ?: vm.user?.usuario ?: ""}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Rol: ${vm.user?.rol ?: "-"}")
            }
            item { Banner(vm) }

            // Lab 1 – Web móvil: las dos formas de mostrar contenido web (visible para todos los roles).
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Centro de ayuda", fontWeight = FontWeight.Bold)
                        Text("Abre el portal de soporte dentro de la app o en el navegador del sistema.", fontSize = 13.sp)
                        Button(onClick = { nav.navigate("portal") }, modifier = Modifier.fillMaxWidth()) {
                            Text("Portal Integrado (WebView)")
                        }
                        OutlinedButton(
                            onClick = { abrirEnNavegadorExterno(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Abrir en navegador externo") }
                    }
                }
            }

            if (!puedeVerPanel) {
                item {
                    Text("Tu rol todavía no tiene módulos habilitados en la app móvil. Usa la versión web.")
                }
                return@LazyColumn
            }

            if (vm.loading && vm.dashboard == null) {
                item { CircularProgressIndicator() }
            }

            vm.dashboard?.let { d ->
                items(d.cards.chunked(2)) { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        fila.forEach { c ->
                            Card(modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(c.value.toString(), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                    Text(c.label, fontSize = 12.sp)
                                }
                            }
                        }
                        if (fila.size == 1) Column(modifier = Modifier.weight(1f)) {}
                    }
                }
                if (d.prioridades.isNotEmpty()) {
                    item {
                        Text(
                            "Tickets por prioridad: " + d.prioridades.joinToString(" · ") { "${it.label} ${it.value}" },
                            fontSize = 13.sp
                        )
                    }
                }
            }

            item { Text("Módulos", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
            item {
                Button(onClick = { nav.navigate("tickets") }, modifier = Modifier.fillMaxWidth()) { Text("Tickets") }
            }
            if (rol == 1) {
                items(CRUD_MODULOS) { m ->
                    OutlinedButton(
                        onClick = { nav.navigate("crud/${m.first}/-") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(m.second) }
                }
            }
            items(MODULOS.filter { rol in it.roles }) { m ->
                OutlinedButton(
                    onClick = { nav.navigate("lista/${m.recurso}") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(m.titulo) }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Tickets
// ----------------------------------------------------------------------
@Composable
fun TicketsScreen(vm: AppViewModel, nav: NavHostController) {
    LaunchedEffect(Unit) { vm.cargarTickets() }
    val esAdmin = vm.user?.idRol == 1

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tickets") },
                navigationIcon = { TextButton(onClick = { nav.popBackStack() }) { Text("Atrás") } },
                actions = { TextButton(onClick = { vm.cargarTickets() }) { Text("Actualizar") } }
            )
        },
        floatingActionButton = {
            if (esAdmin) {
                ExtendedFloatingActionButton(onClick = { nav.navigate("ticket_nuevo") }) { Text("Nuevo ticket") }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Banner(vm) }
            if (vm.loading && vm.tickets.isEmpty()) item { CircularProgressIndicator() }
            if (!vm.loading && vm.tickets.isEmpty() && vm.error == null) {
                item { Text("No hay tickets registrados.") }
            }
            items(vm.tickets) { t -> TicketCard(t) { nuevo -> vm.cambiarEstado(t, nuevo) } }
        }
    }
}

@Composable
private fun TicketCard(t: TicketDto, onEstado: (String) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("#${t.idTicket} · ${t.titulo}", fontWeight = FontWeight.Bold)
            if (!t.descripcion.isNullOrBlank()) Text(t.descripcion, fontSize = 13.sp)
            Text("Equipo: ${t.equipo ?: "-"}  |  Reporta: ${t.empleado ?: "-"}", fontSize = 12.sp)
            Text("Técnico: ${t.tecnico ?: "-"}  |  Prioridad: ${t.prioridad}", fontSize = 12.sp)
            Text("Creado: ${t.fechaCreacion ?: "-"}" + (t.fechaCierre?.let { "  |  Cierre: $it" } ?: ""), fontSize = 12.sp)

            Column {
                TextButton(onClick = { menu = true }) {
                    Text("Estado: ${t.estado} ▾", color = colorEstado(t.estado), fontWeight = FontWeight.Bold)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    ESTADOS.forEach { e ->
                        DropdownMenuItem(
                            text = { Text(e) },
                            onClick = {
                                menu = false
                                if (e != t.estado) onEstado(e)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NuevoTicketScreen(vm: AppViewModel, nav: NavHostController) {
    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var prioridad by remember { mutableStateOf<String?>(null) }
    var equipo by remember { mutableStateOf<Int?>(null) }
    var empleado by remember { mutableStateOf<Int?>(null) }
    var tecnico by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        vm.clearMessages()
        vm.cargarCatalogos()
    }
    val cat = vm.catalogo

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo ticket") },
                navigationIcon = { TextButton(onClick = { nav.popBackStack() }) { Text("Atrás") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Banner(vm)

            OutlinedTextField(
                value = titulo, onValueChange = { titulo = it },
                label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = descripcion, onValueChange = { descripcion = it },
                label = { Text("Descripción") }, minLines = 3, modifier = Modifier.fillMaxWidth()
            )

            Picker("Prioridad", prioridad, PRIORIDADES.map { it to it }) { prioridad = it }

            if (cat == null) {
                CircularProgressIndicator()
            } else {
                Picker("Equipo", cat.equipos.firstOrNull { it.id == equipo }?.nombre,
                    cat.equipos.map { it.id to it.nombre }) { equipo = it }
                Picker("Empleado que reporta", cat.empleados.firstOrNull { it.id == empleado }?.nombre,
                    cat.empleados.map { it.id to it.nombre }) { empleado = it }
                Picker("Técnico asignado", cat.tecnicos.firstOrNull { it.id == tecnico }?.nombre,
                    cat.tecnicos.map { it.id to it.nombre }) { tecnico = it }
            }

            val listo = titulo.isNotBlank() && descripcion.isNotBlank() && prioridad != null &&
                equipo != null && empleado != null && tecnico != null

            Button(
                onClick = {
                    vm.crearTicket(
                        NewTicketRequest(
                            titulo = titulo.trim(),
                            descripcion = descripcion.trim(),
                            prioridad = prioridad!!,
                            idEquipo = equipo!!,
                            idEmpleado = empleado!!,
                            idTecnico = tecnico!!
                        )
                    ) { nav.popBackStack() }
                },
                enabled = listo && !vm.loading,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Registrar ticket") }
        }
    }
}

// ----------------------------------------------------------------------
// Listados genéricos (equipos, servidores, VLAN, ...)
// ----------------------------------------------------------------------
@Composable
fun ListaScreen(vm: AppViewModel, nav: NavHostController, recurso: String) {
    val titulo = MODULOS.firstOrNull { it.recurso == recurso }?.titulo ?: recurso
    LaunchedEffect(recurso) { vm.cargarLista(recurso) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = { TextButton(onClick = { nav.popBackStack() }) { Text("Atrás") } },
                actions = { TextButton(onClick = { vm.cargarLista(recurso) }) { Text("Actualizar") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Banner(vm) }
            if (vm.loading && vm.items.isEmpty()) item { CircularProgressIndicator() }
            if (!vm.loading && vm.items.isEmpty() && vm.error == null) item { Text("Sin registros.") }
            items(vm.items) { it ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(it.title.orEmpty(), fontWeight = FontWeight.Bold)
                        if (!it.subtitle.isNullOrBlank()) Text(it.subtitle, fontSize = 13.sp)
                        if (!it.extra.isNullOrBlank()) Text(it.extra, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}


// ----------------------------------------------------------------------
// CRUD genérico: listado con acciones + formulario descrito por la API
// ----------------------------------------------------------------------
@Composable
fun CrudListScreen(vm: AppViewModel, nav: NavHostController, key: String, padre: String?) {
    LaunchedEffect(key, padre) { vm.cargarCrud(key, padre) }
    val lista = vm.crudLista
    var aEliminar by remember { mutableStateOf<CrudItemDto?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(lista?.titulo ?: "Cargando...") },
                navigationIcon = { TextButton(onClick = { nav.popBackStack() }) { Text("Atrás") } },
                actions = { TextButton(onClick = { vm.cargarCrud(key, padre) }) { Text("Actualizar") } }
            )
        },
        floatingActionButton = {
            if (lista != null) {
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate("crudform/$key/${padre?.let { Uri.encode(it) } ?: "-"}/-") }
                ) { Text("Nuevo") }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Banner(vm) }
            if (lista == null && vm.loading) item { CircularProgressIndicator() }
            if (lista != null) {
                if (lista.items.isEmpty()) item { Text("Sin registros. Pulsa «Nuevo» para agregar.") }
                items(lista.items) { reg ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(reg.title.orEmpty(), fontWeight = FontWeight.Bold)
                            if (!reg.subtitle.isNullOrBlank()) Text(reg.subtitle, fontSize = 13.sp)
                            if (!reg.extra.isNullOrBlank()) Text(reg.extra, fontSize = 12.sp)
                            if (reg.activo != null) {
                                Text(
                                    if (reg.activo) "Activo" else "Inactivo",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (reg.activo) Color(0xFF15803D) else Color(0xFF9B1C1C)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        nav.navigate(
                                            "crudform/$key/${padre?.let { Uri.encode(it) } ?: "-"}/${Uri.encode(reg.id)}"
                                        )
                                    }
                                ) { Text("Editar") }
                                lista.hijos?.forEach { h ->
                                    TextButton(onClick = { nav.navigate("crud/${h.key}/${Uri.encode(reg.id)}") }) {
                                        Text(h.label)
                                    }
                                }
                                if (lista.tieneActivo && reg.activo != null) {
                                    TextButton(onClick = { vm.cambiarActivo(key, padre, reg, !reg.activo) }) {
                                        Text(if (reg.activo) "Desactivar" else "Activar")
                                    }
                                }
                                if (lista.puedeEliminar) {
                                    TextButton(onClick = { aEliminar = reg }) {
                                        Text("Eliminar", color = Color(0xFF9B1C1C))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    aEliminar?.let { objetivo ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            title = { Text("Eliminar") },
            text = { Text("¿Eliminar «${objetivo.title.orEmpty()}»? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    aEliminar = null
                    vm.eliminarCrud(key, padre, objetivo)
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { aEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun CrudFormScreen(vm: AppViewModel, nav: NavHostController, key: String, padre: String?, id: String?) {
    LaunchedEffect(key, padre, id) {
        vm.clearMessages()
        vm.cargarForm(key, id, padre)
    }
    val form = vm.form

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(form?.titulo ?: "Formulario") },
                navigationIcon = { TextButton(onClick = { nav.popBackStack() }) { Text("Atrás") } }
            )
        }
    ) { padding ->
        if (form == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Banner(vm)
                if (vm.loading) CircularProgressIndicator()
            }
        } else {
            CrudFormBody(vm, nav, form, key, padre, id, Modifier.padding(padding))
        }
    }
}

@Composable
private fun CrudFormBody(
    vm: AppViewModel,
    nav: NavHostController,
    form: FormDto,
    key: String,
    padre: String?,
    id: String?,
    modifier: Modifier
) {
    val valores = remember(form) {
        mutableStateMapOf<String, String>().also { m ->
            form.campos.forEach { m[it.name] = it.valor.orEmpty() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Banner(vm)

        form.campos.forEach { c ->
            val etiqueta = if (c.requerido) c.label + " *" else c.label
            if (c.tipo == "select") {
                val opciones = c.opciones ?: emptyList()
                Picker(
                    etiqueta,
                    opciones.firstOrNull { it.id == valores[c.name] }?.nombre,
                    opciones.map { it.id to it.nombre }
                ) { valores[c.name] = it }
            } else {
                val teclado = when (c.tipo) {
                    "email" -> KeyboardType.Email
                    "phone" -> KeyboardType.Phone
                    "number" -> KeyboardType.Number
                    "password" -> KeyboardType.Password
                    else -> KeyboardType.Text
                }
                OutlinedTextField(
                    value = valores[c.name].orEmpty(),
                    onValueChange = { valores[c.name] = it },
                    label = { Text(etiqueta) },
                    singleLine = c.tipo != "multiline",
                    minLines = if (c.tipo == "multiline") 3 else 1,
                    keyboardOptions = KeyboardOptions(keyboardType = teclado),
                    visualTransformation = if (c.tipo == "password") PasswordVisualTransformation() else VisualTransformation.None,
                    supportingText = if (c.ayuda != null) {
                        { Text(c.ayuda) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        val completo = form.campos.all { !it.requerido || valores[it.name].orEmpty().isNotBlank() }

        Button(
            onClick = { vm.guardarCrud(key, id, padre, valores.toMap()) { nav.popBackStack() } },
            enabled = completo && !vm.loading,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (id == null) "Guardar" else "Guardar cambios") }
    }
}
