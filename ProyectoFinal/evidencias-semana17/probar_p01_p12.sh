#!/usr/bin/env bash
# Matriz de aceptacion P01-P12 (semana 17) contra http://localhost:8088.
# Uso, desde ProyectoFinal/ con "docker compose up -d" ya levantado:
#   bash evidencias-semana17/probar_p01_p12.sh | tee evidencias-semana17/03_pruebas_P01_P12.log
set -u
BASE=http://localhost:8088
OK=0; FALLO=0
py() { python -c "import json,sys; d=json.load(sys.stdin); print($1)"; }
estado() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
check() { # check ID descripcion esperado obtenido
  if [ "$3" = "$4" ]; then OK=$((OK+1)); printf 'OK    %-4s %-55s esperado=%s obtenido=%s\n' "$1" "$2" "$3" "$4";
  else FALLO=$((FALLO+1)); printf 'FALLO %-4s %-55s esperado=%s obtenido=%s\n' "$1" "$2" "$3" "$4"; fi; }
login() { curl -s -X POST "$BASE/api/auth/login" -H 'Content-Type: application/json' \
  -d "{\"usuario\":\"$1\",\"password\":\"$2\"}"; }
esperar_backend() { for _ in $(seq 1 60); do
  [ "$(estado "$BASE/api/pacientes")" = "401" ] && return 0; sleep 3; done; return 1; }

echo "== Matriz P01-P12  $(date '+%Y-%m-%d %H:%M:%S')"
docker compose ps --format 'table {{.Service}}\t{{.State}}\t{{.Status}}\t{{.Ports}}'
echo

# P01 - la SPA en el puerto 8088
html=$(curl -s "$BASE/"); check P01 "GET / sirve Angular" "200+app-root" \
  "$(estado "$BASE/")$(grep -q '<app-root' <<<"$html" && echo +app-root)"

# P02 - sin JWT
check P02 "GET /api/pacientes sin JWT" 401 "$(estado "$BASE/api/pacientes")"

# P03 - login valido
resp=$(login admin admin123); ADMIN=$(py "d.get('accessToken','')" <<<"$resp")
check P03 "login admin devuelve token firmado (3 partes)" 3 "$(awk -F. '{print NF}' <<<"$ADMIN")"

# P04 - asistente lista pacientes
ASIS=$(login jpalma jpalma123 | py "d['accessToken']")
check P04 "jpalma (ASISTENTE) lista pacientes" 200 \
  "$(estado -H "Authorization: Bearer $ASIS" "$BASE/api/pacientes")"

# P05 - asistente intenta escribir
antes=$(curl -s -H "Authorization: Bearer $ADMIN" "$BASE/api/pacientes" | py "len(d) if isinstance(d,list) else d.get('totalElements', len(d.get('content',[])))")
nuevo='{"dni":"77665544","nombres":"Prueba","apellidos":"Despliegue","fechaNacimiento":"1990-05-10","sexo":"F"}'
check P05 "jpalma intenta registrar un paciente" 403 \
  "$(estado -X POST -H "Authorization: Bearer $ASIS" -H 'Content-Type: application/json' -d "$nuevo" "$BASE/api/pacientes")"
despues=$(curl -s -H "Authorization: Bearer $ADMIN" "$BASE/api/pacientes" | py "len(d) if isinstance(d,list) else d.get('totalElements', len(d.get('content',[])))")
check P05b "...y no se escribio nada" "$antes" "$despues"

# P06 - recepcion registra un pago valido y el saldo baja
TRAT=$(curl -s -H "Authorization: Bearer $ADMIN" "$BASE/api/tratamientos" | \
  py "next((t['id'] for t in (d if isinstance(d,list) else d.get('content',[])) if float(t.get('saldoPendiente') or 0) > 5), '')")
saldo() { curl -s -H "Authorization: Bearer $ADMIN" "$BASE/api/tratamientos/$TRAT" | py "d['saldoPendiente']"; }
RECE=$(login rdiaz rdiaz123 | py "d['accessToken']")
s0=$(saldo)
check P06 "rdiaz registra pago de 1.00 (tratamiento $TRAT)" 201 \
  "$(estado -X POST -H "Authorization: Bearer $RECE" -H 'Content-Type: application/json' \
     -d "{\"tratamientoId\":$TRAT,\"monto\":1.00,\"metodo\":\"EFECTIVO\"}" "$BASE/api/pagos")"
s1=$(saldo)
check P06b "...el saldo baja en 1.00 ($s0 -> $s1)" si "$(python -c "print('si' if abs(float('$s0')-float('$s1')-1)<0.001 else 'no')")"

# P07 - pago mayor al saldo: error de negocio, sin cambio parcial
cuerpo=$(curl -s -w '|%{http_code}' -X POST -H "Authorization: Bearer $RECE" -H 'Content-Type: application/json' \
  -d "{\"tratamientoId\":$TRAT,\"monto\":999999.00,\"metodo\":\"EFECTIVO\"}" "$BASE/api/pagos")
check P07 "pago mayor al saldo" "400 REGLA_NEGOCIO" \
  "${cuerpo##*|} $(py "d.get('codigo')" <<<"${cuerpo%|*}")"
check P07b "...el saldo no cambia" "$s1" "$(saldo)"

# P08 - recarga de una ruta interna de Angular
check P08 "GET /pacientes (F5 en ruta interna)" "200+app-root" \
  "$(estado "$BASE/pacientes")$(curl -s "$BASE/pacientes" | grep -q '<app-root' && echo +app-root)"

# P10 - el bundle no conoce localhost:8080
# apiUrl queda en un chunk compartido, no siempre en main: se revisan todos los .js.
js=$(for f in $(grep -oE '(main|chunk)-[A-Z0-9]+\.js' <<<"$html" | sort -u); do curl -s "$BASE/$f"; done)
check P10 "los .js usan /api y no localhost:8080" "si" \
  "$( (grep -q 'apiUrl:"/api"' <<<"$js" && ! grep -q 'localhost:8080' <<<"$js") && echo si || echo no)"

# P09 - reinicio del backend: los datos siguen en MySQL
pagos0=$(curl -s -H "Authorization: Bearer $ADMIN" "$BASE/api/pagos" | py "len(d) if isinstance(d,list) else d.get('totalElements')")
docker compose restart backend >/dev/null 2>&1; esperar_backend
ADMIN=$(login admin admin123 | py "d['accessToken']")
pagos1=$(curl -s -H "Authorization: Bearer $ADMIN" "$BASE/api/pagos" | py "len(d) if isinstance(d,list) else d.get('totalElements')")
check P09 "tras reiniciar el backend, los pagos siguen ($pagos0)" "$pagos0" "$pagos1"

# P11 - backend fuera de servicio
docker compose stop backend >/dev/null 2>&1
cuerpo=$(curl -s -w '|%{http_code}' "$BASE/api/pacientes")
check P11 "backend detenido: Nginx responde con el contrato" "502 SERVICIO_NO_DISPONIBLE" \
  "${cuerpo##*|} $(py "d.get('codigo')" <<<"${cuerpo%|*}")"
check P11b "...y la SPA sigue cargando" 200 "$(estado "$BASE/")"
docker compose start backend >/dev/null 2>&1; esperar_backend

# P12 - JWT alterado
ALTERADO="${ADMIN%?}x"
check P12 "JWT alterado" 401 "$(estado -H "Authorization: Bearer $ALTERADO" "$BASE/api/pacientes")"
check P12b "JWT alterado no puede escribir" 401 \
  "$(estado -X POST -H "Authorization: Bearer $ALTERADO" -H 'Content-Type: application/json' -d "$nuevo" "$BASE/api/pacientes")"

echo
echo "Resultado: $OK correctas, $FALLO con fallo"
[ "$FALLO" = 0 ]
