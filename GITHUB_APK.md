# Publicar el APK en GitHub (descargable desde cualquier lugar)

## 1. Subir el proyecto a GitHub (una sola vez)
1. En github.com crea un repositorio nuevo (ej. `ServiFixAndroid`). Público si quieres que cualquiera descargue el APK.
2. En esta carpeta (donde está `settings.gradle.kts`):
   ```
   git init
   git add .
   git commit -m "ServiFix Android"
   git branch -M main
   git remote add origin https://github.com/TU_USUARIO/ServiFixAndroid.git
   git push -u origin main
   ```

## 2. Dile a la app dónde está tu servidor en la nube
En GitHub: **Settings > Secrets and variables > Actions > pestaña Variables > New repository variable**
- Name: `API_URL`
- Value: `https://TU-SERVIDOR.up.railway.app/`  (la URL pública HTTPS de tu API; ver `DESPLIEGUE_NUBE.md`)

## 3. (Recomendado) Firmar el APK con tu propia llave
Sin esto el APK funciona, pero cada versión nueva quedaría firmada distinto y habría que desinstalar la anterior.
1. Crea la llave una sola vez (guarda el archivo y las contraseñas, no se pueden recuperar):
   ```
   keytool -genkeypair -v -keystore servifix.jks -alias servifix -keyalg RSA -keysize 2048 -validity 10000
   ```
   (`keytool` viene con Android Studio: `C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe`)
2. Conviértela a texto (PowerShell): 
   `[Convert]::ToBase64String([IO.File]::ReadAllBytes("servifix.jks")) | Set-Clipboard`
3. En **Settings > Secrets and variables > Actions > Secrets** crea:
   `KEYSTORE_BASE64` (lo copiado), `KEYSTORE_PASSWORD`, `KEY_ALIAS` (servifix) y `KEY_PASSWORD`.
4. **Nunca subas `servifix.jks` al repositorio.**

## 4. Publicar una versión
```
git tag v1.0.0
git push origin v1.0.0
```
GitHub Actions compila el APK (pestaña **Actions**, tarda ~5 min) y lo adjunta en **Releases**.
Cualquiera puede abrir esa página desde el celular, descargar `ServiFix-v1.0.0.apk` e instalarlo
(Android pedirá permitir "instalar apps desconocidas" la primera vez).
Para la siguiente versión: `git tag v1.0.1` y `git push origin v1.0.1`.

## Compilar a mano en Android Studio (sin GitHub)
*Build > Generate Signed App Bundle / APK > APK*. Para apuntar a la nube sin editar código:
`gradle assembleRelease -PapiUrl=https://TU-SERVIDOR.up.railway.app/`
