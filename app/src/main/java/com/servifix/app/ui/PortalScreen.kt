package com.servifix.app.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavHostController

/**
 * LABORATORIO N.º 1 – Unidad 3: Navegadores móviles vs. WebView.
 *
 * Este archivo contiene las dos estrategias que se comparan en la guía:
 *   1) Navegador externo del sistema  -> [abrirEnNavegadorExterno] (Intent ACTION_VIEW)
 *   2) Motor embebido                 -> [PortalScreen] (AndroidView + WebView dentro de Compose)
 */

/**
 * Registro del laboratorio. Cada mensaje se escribe en dos sitios:
 *  1) Logcat de Android Studio con la etiqueta LAB_WEBVIEW  (filtro:  tag:LAB_WEBVIEW)  -> evidencia que pide la guía
 *  2) Una lista en memoria que se muestra dentro de la app (panel "Registro" del Portal Integrado)
 * La lista NO se guarda en disco: se borra al cerrar la app. Logcat tampoco es permanente (buffer circular del sistema).
 */
object LabLog {
    private const val TAG = "LAB_WEBVIEW"
    private val formato = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
    val lineas = mutableStateListOf<String>()

    private fun agregar(nivel: String, msg: String) {
        lineas.add("${formato.format(java.util.Date())} $nivel $msg")
        while (lineas.size > 200) lineas.removeAt(0)
    }

    fun d(msg: String) { Log.d(TAG, msg); agregar("D", msg) }
    fun w(msg: String) { Log.w(TAG, msg); agregar("W", msg) }
    fun e(msg: String, t: Throwable? = null) { Log.e(TAG, msg, t); agregar("E", msg) }
    fun limpiar() = lineas.clear()
}

object WebLab {
    /** Recurso HTML local empaquetado en app/src/main/assets/. */
    const val URL_LOCAL = "file:///android_asset/portal_movil.html"

    /**
     * Sitio externo HTTPS de información: documentación oficial de Android que explica qué es un WebView,
     * cómo funciona y cuándo usarlo. Es el mismo destino para el navegador externo (Intent)
     * y para la pestaña "Web externa" del Portal Integrado, así se comparan las dos estrategias con el mismo contenido.
     */
    const val URL_EXTERNA = "https://developer.android.com/develop/ui/views/layout/webapps/webview?hl=es-419"

    val urlExterna: String get() = URL_EXTERNA
}

// ----------------------------------------------------------------------
// Fase 1 (Paso 1.3): delegar al navegador del sistema con un Intent
// ----------------------------------------------------------------------
fun abrirEnNavegadorExterno(context: Context, url: String = WebLab.urlExterna) {
    LabLog.d("Intent ACTION_VIEW -> $url")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        LabLog.e("No hay navegador instalado para abrir $url", e)
        Toast.makeText(context, "No se encontró un navegador en este dispositivo", Toast.LENGTH_LONG).show()
    }
}

// ----------------------------------------------------------------------
// Fase 2: pantalla "Portal Integrado" (WebView embebido)
// ----------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PortalScreen(nav: NavHostController) {
    val context = LocalContext.current

    // Estado visible para la UI.
    var mostrandoLocal by remember { mutableStateOf(true) }
    var cargando by remember { mutableStateOf(true) }
    var errorCarga by remember { mutableStateOf<String?>(null) }
    var verUserAgent by remember { mutableStateOf(false) }
    var verRegistro by remember { mutableStateOf(true) }

    // Paso 2.3: WebViewClient propio. Evita que los enlaces salten al navegador externo
    // y deja la trazabilidad en Logcat (inicio, fin con tiempo, error con código).
    val cliente = remember {
        object : WebViewClient() {
            private var inicioMs = 0L

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                LabLog.d("Navegación interna -> ${request.url}")
                return false // false = el propio WebView carga el enlace (no se abre el navegador externo)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                inicioMs = System.currentTimeMillis()
                cargando = true
                errorCarga = null
                LabLog.d("onPageStarted  url=$url")
            }

            override fun onPageFinished(view: WebView, url: String?) {
                val ms = System.currentTimeMillis() - inicioMs
                cargando = false
                LabLog.d("onPageFinished url=$url  tiempo=${ms}ms  canGoBack=${view.canGoBack()}")
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                // Solo interesa el error de la página principal (no el de imágenes o scripts sueltos).
                val principal = request.isForMainFrame
                LabLog.e(
                    "onReceivedError principal=$principal url=${request.url} " +
                        "codigo=${error.errorCode} descripcion=${error.description}"
                )
                if (principal) {
                    errorCarga = "No se pudo cargar la página (código ${error.errorCode}): ${error.description}"
                }
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse
            ) {
                LabLog.w("onReceivedHttpError url=${request.url} estado=${errorResponse.statusCode}")
            }
        }
    }

    // Paso 2.1 / 2.2: el WebView se crea una sola vez y se configura con webView.settings.
    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true      // necesario para el JS del portal (RIESGO: solo con orígenes de confianza)
            settings.domStorageEnabled = true      // localStorage / sessionStorage
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = cliente
            // Prueba B: el User-Agent del motor embebido queda registrado en Logcat.
            LabLog.d("User-Agent WebView: ${settings.userAgentString}")
            // Paso 2.4: carga inicial del recurso local.
            loadUrl(WebLab.URL_LOCAL)
        }
    }

    // Liberar el motor al salir de la pantalla.
    DisposableEffect(Unit) {
        onDispose {
            LabLog.d("WebView destruido")
            webView.stopLoading()
            webView.destroy()
        }
    }

    // Paso 2.5: botón/gesto Atrás -> primero retrocede en el historial web; si no hay, cierra la pantalla.
    BackHandler {
        if (webView.canGoBack()) {
            LabLog.d("BackHandler: retrocede en el historial web")
            webView.goBack()
        } else {
            LabLog.d("BackHandler: sin historial web, se cierra la pantalla nativa")
            nav.popBackStack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Portal Integrado") },
                navigationIcon = { TextButton(onClick = { nav.popBackStack() }) { Text("Atrás") } },
                actions = {
                    TextButton(onClick = { verRegistro = !verRegistro }) { Text("Registro") }
                    TextButton(onClick = { verUserAgent = true }) { Text("UA") }
                    TextButton(onClick = { webView.reload() }) { Text("Recargar") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {

            // Paso 2.4: selector para alternar entre el recurso local y una URL externa HTTPS.
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val alternar = { local: Boolean ->
                    mostrandoLocal = local
                    webView.loadUrl(if (local) WebLab.URL_LOCAL else WebLab.urlExterna)
                }
                if (mostrandoLocal) {
                    Button(onClick = { alternar(true) }, modifier = Modifier.weight(1f)) { Text("Portal local") }
                    OutlinedButton(onClick = { alternar(false) }, modifier = Modifier.weight(1f)) { Text("Web externa") }
                } else {
                    OutlinedButton(onClick = { alternar(true) }, modifier = Modifier.weight(1f)) { Text("Portal local") }
                    Button(onClick = { alternar(false) }, modifier = Modifier.weight(1f)) { Text("Web externa") }
                }
            }

            if (cargando) {
                CircularProgressIndicator(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 4.dp))
            }

            // Aviso cuando falla la carga (Prueba C: Modo Avión).
            errorCarga?.let { msg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFDECEA)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(msg, color = Color(0xFFA12622), fontSize = 13.sp)
                        TextButton(onClick = { webView.reload() }) { Text("Reintentar") }
                    }
                }
            }

            // Paso 2.1: AndroidView es el puente entre Compose y las vistas clásicas (android.view.View).
            AndroidView(
                factory = { webView },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )

            // Panel con el mismo registro que se ve en Logcat (tag LAB_WEBVIEW).
            if (verRegistro) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                    modifier = Modifier.fillMaxWidth().height(170.dp).padding(8.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Registro LAB_WEBVIEW (${LabLog.lineas.size})", color = Color.White, fontSize = 12.sp)
                            TextButton(onClick = { LabLog.limpiar() }) { Text("Limpiar", fontSize = 12.sp) }
                        }
                        LazyColumn(reverseLayout = true, modifier = Modifier.fillMaxSize()) {
                            items(LabLog.lineas.asReversed()) { l ->
                                Text(l, color = Color(0xFFB5E8B5), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (verUserAgent) {
        AlertDialog(
            onDismissRequest = { verUserAgent = false },
            title = { Text("User-Agent del WebView") },
            text = { Text(webView.settings.userAgentString, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) },
            confirmButton = { TextButton(onClick = { verUserAgent = false }) { Text("Cerrar") } }
        )
    }
}
