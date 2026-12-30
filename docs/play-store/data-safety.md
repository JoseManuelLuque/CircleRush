# Data Safety - respuestas orientativas (Play Console)

Revisar siempre con la versión más reciente del formulario de Google Play.

## Recolección y compartición de datos
- **ID de usuario anónimo / identificador de cuenta:** sí, recogido. Finalidad: funcionalidad de la app. No compartido con terceros (salvo proveedor de infraestructura Supabase como encargado).
- **Nickname y código de amigo:** sí, recogido. Finalidad: funcionalidad de la app y ranking. Visible para otros usuarios en rankings/amigos.
- **Puntuaciones, partidas, modos de juego e historial:** sí, recogido. Finalidad: funcionalidad de la app y prevención de abuso/fraude.
- **Lista de amigos:** sí, recogido. Finalidad: funcionalidad de la app.
- **Identificador de publicidad / datos del dispositivo para anuncios:** sí, tratado por Google AdMob para publicidad y medición. Marcar según la sección de publicidad y la documentación de Google; en la app se muestra un banner y se usa UMP para consentimiento.
- **Ubicación aproximada:** no solicitada directamente por la app; AdMob puede inferir ubicación aproximada desde IP para publicidad. Responder según la guía de Play sobre datos tratados por SDK de terceros.
- **Email, teléfono, contactos, fotos, archivos, salud, finanzas:** no.

## Seguridad
- Datos cifrados en tránsito: sí (HTTPS/TLS).
- Solicitud de eliminación de datos: sí. La app permite eliminar cuenta y datos desde Perfil → Eliminar cuenta y datos; también hay página web.
- Los datos se transmiten a Supabase (encargado de tratamiento) y Google AdMob; indicar proveedores de servicio y publicidad según el formulario.

## Publicidad
- Sí, la app contiene anuncios.
- Un único banner de AdMob en la pantalla de juego.

## Eliminación de cuenta
- In-app: Perfil → Eliminar cuenta y datos.
- Web: https://pibardoslabs.github.io/PibardosLabsWebsite/circlerush/delete-account.html

## Permisos Android declarados
- `android.permission.INTERNET` (conexión con Supabase y anuncios; el SDK de AdMob añade los permisos estándar de red/AD_ID).
- No se solicita ubicación, cámara, micrófono, contactos ni almacenamiento.
