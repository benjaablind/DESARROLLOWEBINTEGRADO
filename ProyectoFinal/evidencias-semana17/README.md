# Evidencias de la semana 17

Las evidencias se generaron el 7 de diciembre de 2026. El Compose se levantó en un **GitHub Codespace** de 4 núcleos y 16 GB, con Docker 29.9 y Compose 5.6. Las capturas se tomaron desde Windows, con el puerto 8088 redirigido a `localhost` mediante `gh codespace ports forward 8088:8088`.

Las secciones de la tabla corresponden a las evidencias mínimas de la sección 16.2 de la guía.

| Evidencia (16.2) | Archivo |
|------------------|---------|
| `mvn clean verify` correcto | `01_mvn_clean_verify.log`: 199 pruebas, 0 fallos, BUILD SUCCESS |
| `npm run build` correcto | `02_npm_run_build.log` |
| `docker compose up --build` | `04_compose_up.log` |
| `docker compose ps` con la base healthy | `11_docker_compose_ps.txt` |
| Login y listado desde `http://localhost:8088` | `06_login.png`, `07_pacientes.png` |
| Peticiones `/api` al mismo origen con `Authorization: Bearer` | `10_red_api_mismo_origen.json`, con el token recortado |
| Usuario sin permiso recibe 403; administrador o recepción sí opera, sin cambio parcial | `03_pruebas_P01_P12.log` (P05 a P07) |
| Recarga de una ruta de la SPA y persistencia tras reiniciar | `08_recarga_F5_pacientes.png`, P08 y P09 en `03_...log`, `05_volumenes_y_subida.log` |
| Diagnóstico de un fallo reproducido | `12_backend_caido_502.png` y la sección de abajo |
| Matriz de la semana 16 ejecutada contra MySQL real | `09_diagnostico_mysql.png` |

La matriz se repite con:

```bash
docker compose up -d --build
bash evidencias-semana17/probar_p01_p12.sh
```

El resultado fue de 17 comprobaciones correctas y 0 fallos.

## Fallos encontrados al desplegar y su solución

1. **`npm ci` fallaba dentro del contenedor** con el error `EUSAGE: Missing @emnapi/core from lock file`.
   - Causa: el `package-lock.json` se generó con npm 11.6 en Windows y no incluía dos paquetes opcionales que solo pide Linux. La imagen `node:24-alpine` usa npm 11.21, que es más estricto.
   - Solución: se regeneró el lock con el mismo npm del contenedor.
2. **Las fechas salían en UTC.** La página de diagnóstico mostraba `Etc/UTC`, y desde las 19:00 de Lima `LocalDate.now()` ya devolvía el día siguiente, lo que afecta a las citas de "hoy" y a las fechas que no pueden ser futuras.
   - Solución: se puso `TZ: America/Lima` en el backend y en MySQL.
3. **Con el backend caído, Nginx respondía 504 tras 60 s en vez de 502.**
   - Causa: Nginx guardaba la IP del backend del arranque, y al recrear el contenedor esa IP quedaba muerta.
   - Solución: Nginx resuelve `backend` con el DNS de Docker y corta la conexión a los 3 s. Además, cualquier 502, 503 o 504 propio de Nginx se devuelve como 502 con el contrato de errores: `{"estado":502,"codigo":"SERVICIO_NO_DISPONIBLE","mensaje":...}`.
   - Resultado: Angular muestra "El servidor de la aplicación no responde" con un botón "Reintentar" (`12_backend_caido_502.png`).
4. **La tabla de casos cortaba la columna "Obtenido" a 1366 px.**
   - Solución: la columna de la solicitud se parte en varias líneas.

## Pruebas adicionales

- Se subió un archivo clínico de 5 MB a través de Nginx y respondió 201. Sin `client_max_body_size 12m`, Nginx lo habría rechazado con 413.
- Se ejecutó `docker compose down` sin `-v` y luego `up`, lo que crea contenedores nuevos sobre los mismos volúmenes. Los pagos y el archivo subido siguen ahí, y los datos de ejemplo no se duplican.
- Se reconstruyó solo el frontend (`docker compose build frontend` y `up -d frontend`) sin tocar MySQL, como pide el desafío 16.1.
