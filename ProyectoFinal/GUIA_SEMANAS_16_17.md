# Semanas 16 y 17: integración y despliegue

Este documento explica cómo el Sistema de Gestión Odontológica aplica dos guías del curso:

- La semana 16, comunicación frontend-backend: CORS, contrato de errores, fechas ISO y diagnóstico.
- La semana 17, despliegue con Docker: Nginx, Spring Boot y MySQL.

## Qué hizo cada integrante

| Integrante | Semana | Aporte |
|------------|--------|--------|
| yeffdx | 16 y 17 | Se cambió `CorsConfig` para leer los orígenes permitidos de la variable `CORS_ORIGENES` y limitar los métodos y cabeceras. Los datos de demostración pasaron al perfil `lab`, con `@Profile("lab")` en `DatosIniciales`. Además se agregó `CorsTest`. |
| Angelo | 16 | Ahora `ErrorResponse` incluye un `codigo` (`VALIDACION`, `JSON_INVALIDO`, `NO_ENCONTRADO`...). Los errores 403, 404, 405, 415 y 500 salen con el mismo formato. Una fecha mal escrita recibe un mensaje claro. El frontend conserva el código, y un fallo de red llega como `SIN_CONEXION`. Además se agregó `ContratoErroresTest`. |
| Benjamin | 16 | `GET /api/diagnostico/estado` informa el estado de la API y la base. `POST /api/diagnostico/validar` sirve para probar validaciones y fechas. Ambos son solo para el administrador. Además se agregó `DiagnosticoControllerTest`. |
| Jeaneli | 16 | Se agregó la página **Diagnóstico** en Angular. Muestra el estado del sistema, tiene un formulario de prueba y una tabla que ejecuta los casos T05 a T10 y compara el resultado obtenido con el esperado. |
| Leonardo | 16 y 17 | El interceptor `registroErroresInterceptor` reintenta una vez los GET que fallaron por red o por 502, 503 o 504, y nunca un POST. Registra el método, la ruta y el estado, sin el token ni el cuerpo. En producción `environment.ts` usa `apiUrl: '/api'`. |
| Marco | 17 | Escribió los `Dockerfile` del backend y del frontend, el `nginx.conf`, el `compose.yaml`, el `.env.example` y esta guía. |

## Semana 16: cómo se comunican Angular y Spring Boot

```
Angular (ApiService + interceptores)  --HTTP JSON + Authorization: Bearer-->  Spring Boot (/api/**)
             ^                                                                       |
             +------ 200 con datos, o ErrorResponse {estado, codigo, mensaje, ruta} -+
```

- **Fechas.** El navegador envía `"2026-10-01"` (ISO `yyyy-MM-dd`) y Java la lee como `LocalDate`. En el sentido contrario no hay conversión de zona horaria. Un `"01/10/2026"` responde 400 `JSON_INVALIDO` con el formato correcto en el mensaje.
- **Montos.** Viajan como número JSON y en Java son `BigDecimal`. Se validan con `@DecimalMin("0.01")` y `@Digits(integer = 10, fraction = 2)`.
- **CORS.** Solo importa en desarrollo, cuando Angular corre en `localhost:4200` y la API en `localhost:8080`. Detrás de Nginx hay un solo origen y el navegador no hace preflight.

### Matriz de pruebas T01 a T15

| Caso | Prueba | Esperado | Dónde se comprueba |
|------|--------|----------|--------------------|
| T01 | Backend detenido, Angular hace un GET | Estado 0, `SIN_CONEXION`, "No se pudo conectar con el servidor" | `api.service.spec.ts`, `registro-errores.interceptor.spec.ts` |
| T02 | `GET /api/diagnostico/estado` con JWT de administrador | 200, `OPERATIVO`, base `CONECTADA` | `DiagnosticoControllerTest` y la página Diagnóstico |
| T03 | El mismo GET sin JWT | 401 | `DiagnosticoControllerTest` |
| T04 | JWT alterado o vencido | 401 | `SeguridadTest` |
| T05 | POST válido con fecha ISO | 200 y los mismos datos de vuelta | `DiagnosticoControllerTest` y la tabla de casos |
| T06 | Nombre de 1 carácter | 400 `VALIDACION` | ídem |
| T07 | Monto negativo | 400 `VALIDACION` | ídem |
| T08 | Fecha `dd/MM/yyyy` | 400 `JSON_INVALIDO` | ídem y `ContratoErroresTest` |
| T09 | Sin monto | 400 `VALIDACION` | ídem |
| T10 | URL mal escrita `/api/diagnosticos/estado` | 404 `NO_ENCONTRADO` | ídem y `ContratoErroresTest` |
| T11 | Un rol que no es administrador pide el diagnóstico | 403 `SIN_PERMISO` | `DiagnosticoControllerTest` |
| T12 | Preflight desde un origen no permitido | 403, sin cabeceras CORS | `CorsTest` |
| T13 | Preflight desde `http://localhost:4200` | `Access-Control-Allow-Origin` y métodos permitidos | `CorsTest` |
| T14 | Pruebas automatizadas de Angular | `npx ng test --watch=false` sin fallos | 32 archivos, 290 pruebas |
| T15 | Compilación de producción | `npx ng build` correcto, con `apiUrl:"/api"` en el bundle | `dist/frontend/browser` |

Resultados del 6 de diciembre de 2026:

- Backend: `.\mvnw.cmd test` pasó 199 pruebas sin fallos.
- Frontend: 290 pruebas sin fallos.
- La compilación de producción terminó correctamente.

## Semana 17: despliegue con Docker Compose

```
Navegador -> http://localhost:8088 -> [frontend: Nginx]
                                         | /            -> archivos de Angular (index.html para rutas internas)
                                         | /api/...     -> [backend: Spring Boot :8080] -> [db: MySQL 8.4 :3306]
```

Solo el frontend publica un puerto, y únicamente en `127.0.0.1`. El backend y MySQL quedan en la red interna de Docker.

| Archivo | Para qué sirve |
|---------|----------------|
| `backend/Dockerfile` | Compila con el JDK 25 y el Maven Wrapper. Ejecuta con el JRE 25 y un usuario sin privilegios. |
| `frontend/Dockerfile` | Compila Angular con Node 24 y sirve los archivos con Nginx 1.28. |
| `frontend/nginx.conf` | Envía `/api/` al backend y cualquier otra ruta a `index.html`. Acepta subidas de hasta 12 MB. Si el backend no responde, devuelve un 502 en formato JSON. |
| `compose.yaml` | Define los servicios `db`, `backend` y `frontend`, con los volúmenes `mysql_data` (las tablas) y `archivos_data` (radiografías y documentos). |
| `.env.example` | Plantilla de las claves. El archivo `.env` real no se sube a Git. |

### Dónde correrlo

Hay dos formas de correrlo.

- **GitHub Codespaces (la que usamos).** Trae Docker instalado y no necesita nada en la PC.
  1. En el repositorio, ir a *Code → Codespaces → Create codespace* sobre la rama.
  2. Usar los mismos comandos de abajo en la terminal del Codespace. Allí se usa `openssl rand -base64 32` para la clave JWT.
  3. Para ver la aplicación, abrir la pestaña *Ports* (puerto 8088) o ejecutar `gh codespace ports forward 8088:8088` en la PC.
- **Docker Desktop en Windows.** Necesita WSL 2 y el hipervisor de Windows activo (`bcdedit /set hypervisorlaunchtype auto` y reiniciar). Ese cambio puede afectar a emuladores o a versiones antiguas de VirtualBox.

### Levantar el sistema

Desde `ProyectoFinal/`:

```powershell
Copy-Item .env.example .env
# Generar la clave JWT y pegarla en .env como JWT_SECRET_BASE64:
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
# Cambiar tambien DB_PASSWORD y DB_ROOT_PASSWORD en .env

docker compose config --quiet     # valida el archivo y las variables
docker compose up -d --build      # la primera vez descarga las imagenes y compila (varios minutos)
docker compose ps                 # db debe quedar "healthy"
docker compose logs -f backend    # esperar "Started OdontologiaApplication"
```

Luego se abre `http://localhost:8088` y se inicia sesión con `admin` / `admin123`. El perfil `lab` carga la clínica de ejemplo en el primer arranque.

Comandos útiles:

```powershell
docker compose restart backend    # P09: los datos siguen en MySQL
docker compose stop backend       # P11: Nginx responde 502
docker compose down               # detiene todo y conserva los volumenes
docker compose down -v            # borra tambien la base y los archivos (cuidado)
```

### Matriz de aceptación P01 a P12

Los casos de la guía están adaptados a la clínica:

- Los productos de la guía son aquí pacientes.
- La salida de inventario es aquí un pago.

| Caso | Prueba | Esperado |
|------|--------|----------|
| P01 | Abrir `http://localhost:8088/` | 200 y la aplicación Angular |
| P02 | `GET /api/pacientes` sin JWT | 401 |
| P03 | `POST /api/auth/login` con `admin` / `admin123` | 200 y un token firmado |
| P04 | `jpalma` (asistente) lista pacientes | 200 y JSON |
| P05 | `jpalma` intenta registrar un paciente | 403, sin escritura |
| P06 | `rdiaz` (recepción) registra un pago válido | 201 y el saldo del tratamiento baja |
| P07 | Un pago mayor que el saldo | 400 `REGLA_NEGOCIO`, sin cambio parcial |
| P08 | Recargar con F5 en `/pacientes` | Se ve la aplicación, sin 404 de Nginx |
| P09 | `docker compose restart backend` | Los datos siguen ahí |
| P10 | Pestaña Red del navegador | Peticiones a `/api/...`, nunca a `localhost:8080` |
| P11 | `docker compose stop backend` | 502 y un mensaje de error en pantalla |
| P12 | JWT alterado o vencido | 401 y nada cambia |

`bash evidencias-semana17/probar_p01_p12.sh` ejecuta la matriz completa. El 7 de diciembre de 2026, en un Codespace, dio **17 comprobaciones correctas y 0 fallos**. Las evidencias de la sección 16.2, el registro de cada prueba y los cuatro fallos encontrados al desplegar, con su solución, están en [evidencias-semana17/](evidencias-semana17/README.md).

Con el backend caído, Nginx responde `502` con el mismo contrato de errores de la API (`codigo: SERVICIO_NO_DISPONIBLE`), y Angular muestra "El servidor de la aplicación no responde".

## Qué faltaría para un servidor público

- Usar el perfil `prod` sin datos de demostración, porque `lab` crea usuarios con contraseñas conocidas.
- Servir el sitio con HTTPS: un dominio y un certificado en Nginx.
- Reemplazar `ddl-auto=update` por migraciones con Flyway y programar copias de seguridad del volumen `mysql_data`.
