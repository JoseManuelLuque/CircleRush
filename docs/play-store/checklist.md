# Checklist de publicación en Google Play

## 1. Antes de compilar
- [ ] Crear la app en AdMob con el package `com.pibardoslabs.circlerush`.
- [ ] Copiar `ADMOB_APP_ID` y `ADMOB_BANNER_UNIT_ID` reales a `local.properties` (no subirlos a Git si contienen datos privados; el App ID y el banner ID son públicos pero se mantienen fuera del repo igualmente).
- [ ] Configurar el mensaje de consentimiento UMP en AdMob (UE/Reino Unido) y probar con un dispositivo de prueba.
- [ ] Activar GitHub Pages en el repo de CircleRush: Settings → Pages → Source `Deploy from a branch`, branch `main`, folder `/docs`.
- [ ] Comprobar que cargan:
  - https://pibardoslabs.github.io/PibardosLabsWebsite/circlerush/privacy-policy.html
  - https://pibardoslabs.github.io/PibardosLabsWebsite/circlerush/terms.html
  - https://pibardoslabs.github.io/PibardosLabsWebsite/circlerush/delete-account.html
- [ ] Guardar una copia de seguridad de `C:\Users\josem\keystores\circlerush-release.jks` y de `keystore.properties` en un lugar seguro. **Sin ellos no se podrán publicar actualizaciones.**
- [ ] Verificar que `keystore.properties` y `*.jks` no aparecen en `git status`.

## 2. Compilar release
```bash
./gradlew clean testDebugUnitTest
./gradlew bundleRelease
```
- AAB firmado: `app/build/outputs/bundle/release/app-release.aab`
- Verificar firma:
```bash
"C:/Users/josem/AppData/Local/Programs/Android Studio/jbr/bin/jarsigner.exe" -verify -verbose app/build/outputs/bundle/release/app-release.aab
```
- Probar también `./gradlew assembleRelease` e instalar el APK release en un dispositivo físico (no solo debug).

## 3. Play Console
- [ ] Crear app: nombre `CircleRush: reto del círculo`, idioma predeterminado español (España), app gratuita.
- [ ] Subir el AAB a **Producción interna** primero (o Prueba interna).
- [ ] Pegar textos de `docs/play-store/listing-es.md`.
- [ ] Subir `icon-512.png` y `feature-graphic-1024x500.png`.
- [ ] Capturar y subir 4–6 capturas de móvil (1080×1920 aprox.) de Jugar, Ranking Global, Ranking Semanal, Amigos y Perfil.
- [ ] Configurar **Política de privacidad** con la URL de privacidad.
- [ ] Completar **Seguridad de los datos** siguiendo `docs/play-store/data-safety.md`.
- [ ] Completar **Clasificación de contenido** (PEGI 3 / Todos).
- [ ] Declarar **Anuncios: sí** y que la app no está dirigida a niños.
- [ ] Configurar acceso a la app: no hay login, acceso anónimo automático.
- [ ] Añadir correo de contacto: `pibardoslabs@gmail.com`.
- [ ] Revisar países/regiones y precio (gratis).
- [ ] Enviar a revisión.

## 4. Cuenta de desarrollador nueva
- [ ] Las cuentas personales nuevas pueden exigir **prueba cerrada con 12 testers durante 14 días** antes de habilitar producción. Reclutar testers y subir el AAB a ese canal.

## 5. Después de publicar
- [ ] Para cada actualización: subir `versionCode` y `versionName` en `app/build.gradle.kts`.
- [ ] Mantener `targetSdk` actualizado según requisitos de Google Play.
- [ ] Revisar el informe de Android vitals / crashes.
