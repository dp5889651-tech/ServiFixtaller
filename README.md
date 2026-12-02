# ServiFix Android

App Android nativa (Kotlin + Jetpack Compose + Retrofit) que consume la API REST de ServiFix Manager.

## Pasos
1. Arranca MySQL y Flask (`python run.py`, ver `API_ANDROID.md` del proyecto Flask).
2. Abre esta carpeta en Android Studio (File > Open) y espera el *Gradle Sync*.
3. **Emulador**: no cambies nada (`10.0.2.2` = tu PC).
   **Servidor en la nube**: compila con `-PapiUrl=https://TU-SERVIDOR/` o define la variable `API_URL` (ver `GITHUB_APK.md`).
   La app solo permite HTTP hacia el emulador; para el resto exige HTTPS.
4. Ejecuta (▶). Ingresa con el correo del empleado o el usuario (ej. `admin`) y la contraseña.

## Estructura
- `data/` Modelos, `ApiService` (Retrofit), `ApiClient` (OkHttp + token), `SessionStore` (sesión guardada)
- `ui/AppViewModel.kt` estado y llamadas a la API
- `ui/Screens.kt` Login, Inicio (dashboard + menú por rol), Tickets, Nuevo ticket, Listados
- `ui/PortalScreen.kt` **Lab 1 – Web móvil**: pantalla "Portal Integrado" (AndroidView + WebView) e Intent al navegador externo
- `assets/portal_movil.html` Página web local con 4 controles táctiles (texto, lista, casilla, botón)

## Módulo web (Guía de laboratorio N.º 1 – Unidad 3)
Desde **Inicio > Centro de ayuda** (todos los roles):
| Botón | Qué hace | Dónde está el código |
|---|---|---|
| Abrir en navegador externo | `Intent.ACTION_VIEW` con URL HTTPS → Chrome/Firefox/Edge | `abrirEnNavegadorExterno()` |
| Portal Integrado (WebView) | WebView dentro de la app; carga `file:///android_asset/portal_movil.html` y permite alternar a una URL HTTPS | `PortalScreen()` |

- Registro: cada evento se escribe en Logcat (`tag:LAB_WEBVIEW`) **y** en un panel dentro del Portal Integrado (botón **Registro**; en memoria, se borra al cerrar la app). Logcat: filtra por `tag:LAB_WEBVIEW` (onPageStarted, onPageFinished con tiempo, onReceivedError con código, User-Agent).
- Botón Atrás: retrocede en el historial web y, si no hay, cierra la pantalla (`BackHandler`).
- Botón **UA** (barra superior): muestra el User-Agent del WebView (Prueba B).
- URL externa (`WebLab.URL_EXTERNA`): documentación oficial de Android sobre WebView (información sobre qué es y cuándo usarlo). Se usa en el Intent y en la pestaña "Web externa".
- Permiso `INTERNET` ya declarado en `AndroidManifest.xml`.

## Módulos (solo Administrador)
Clientes (con sedes), usuarios del sistema, empleados, usuarios cliente, técnicos, equipos, switches,
servidores, VLANs, escaneos y mantenimientos: crear, editar, activar/desactivar y eliminar donde la web lo permite.
Además: Tickets (todos los roles 1 y 3), Solicitudes y Registro de accesos (solo lectura).
Los formularios los describe la API, así que un campo nuevo en el servidor aparece sin tocar la app.
