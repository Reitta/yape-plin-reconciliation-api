# Yape / Plin Reconciliation API

API REST de conciliación para comercios que reciben pagos por Yape, Plin o POS. El comercio registra cuánto espera cobrar y reporta el pago mediante un webhook firmado. La API cruza la orden con el pago, registra diferencias y conserva un historial para el cierre diario.

El motor usa `operationCode` como clave idempotente, con un bloqueo transaccional antes de la consulta y un índice único en base de datos. Un reenvío devuelve el ID de la transacción original y registra el intento en la auditoría. El webhook modela un contrato de integración para el portafolio. Los ejemplos simulan al emisor.

Java 21 · Spring Boot 3.4 · Spring Security · Spring Data JPA · Flyway · PostgreSQL 16 · H2 · JUnit 5 · Mockito

## Arquitectura

```mermaid
flowchart LR
    POS["Comercio / POS"] -->|"JWT Bearer"| API["API Órdenes"]
    WEB["Webhook Yape / Plin"] --> HMAC["Validación HMAC-SHA256"]
    HMAC --> ENGINE["Motor idempotente de conciliación"]
    API --> DB[("PostgreSQL")]
    ENGINE --> DB
    MIG["Flyway · migraciones SQL"] --> DB
```

| Resultado | Efecto |
| --- | --- |
| `MATCHED` | El monto coincide y la orden pendiente queda `PAID`. |
| `DUPLICATE` | El código ya fue procesado y la respuesta incluye `idempotentReplay: true`. |
| `AMOUNT_MISMATCH` | Si la orden estaba pendiente, queda `DISCREPANCY`. Este resultado también se usa cuando el estado de la orden impide conciliarla automáticamente. |
| `ORPHAN` | El pago se registra sin una orden vinculada. |

## Ejecutar

### Local con H2

Con Java 21 y Maven 3.9, ejecuta desde la raíz:

```sh
mvn spring-boot:run
```

El perfil `dev` se activa por defecto, Flyway aplica las migraciones y se crea el comercio de demostración. Su RUC es `20601234567` y su clave API y secreto del webhook son `dev-webhook-secret`. H2 almacena los datos en memoria durante la ejecución.

Swagger UI está en [localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html).

### Pruebas

```sh
mvn test
```

La suite usa Mockito para probar el motor y MockMvc con H2 y Flyway para recorrer login, acceso con JWT, webhook firmado, conciliación, reenvío y persistencia de discrepancias.

### Docker con PostgreSQL

Con Docker y el complemento Compose:

```sh
docker compose up --build
```

Compose espera el healthcheck de PostgreSQL, inicia la API con el perfil `prod` y conserva los datos en un volumen. La API queda disponible en `http://localhost:8080`. Para personalizar las variables de Compose, copia `.env.example` a `.env`. Usa credenciales de base de datos y un `JWT_SECRET` aleatorio de al menos 32 bytes en despliegues fuera de la máquina local. El perfil `prod` exige que el secreto se inyecte en el entorno.

Para recorrer los ejemplos con Docker, registra el comercio de demostración desde Bash después de que la API termine de arrancar.

```bash
docker compose exec -T db sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
CREATE EXTENSION IF NOT EXISTS pgcrypto;
INSERT INTO merchants (business_name, ruc, api_key_hash, webhook_secret, created_at)
VALUES ('Comercio Demo SAC', '20601234567', crypt('dev-webhook-secret', gen_salt('bf', 10)),
        'dev-webhook-secret', CURRENT_TIMESTAMP)
ON CONFLICT (ruc) DO NOTHING;
SQL
```

## Endpoints

Todas las rutas de la tabla llevan el prefijo `/api/v1`.

| Área | Método y ruta | Acceso | Uso |
| --- | --- | --- | --- |
| Auth | `POST /auth/login` | RUC y clave API | Emitir JWT Bearer. |
| Orders | `POST /orders` | JWT | Crear una orden pendiente. |
| Orders | `GET /orders`, `GET /orders/{orderCode}` | JWT | Listar órdenes con filtro `status` o consultar una orden. |
| Webhooks | `POST /webhooks/payments` | HMAC-SHA256 | Recibir y conciliar un pago. |
| Transactions | `GET /transactions` | JWT | Listar pagos con filtro `reconciliationStatus`. |
| Reconciliations | `GET /reconciliations/logs` | JWT | Consultar la auditoría de conciliación. |
| Reconciliations Summary | `GET /reconciliations/summary` | JWT | Consultar el cierre diario con `date=YYYY-MM-DD`. |

El resumen usa la fecha de creación de órdenes y registros de auditoría, y la fecha declarada del pago para los importes de transacciones. Si se omite `date`, toma la fecha local del servidor.

## Flujo de ejemplo con curl

Ejecuta los bloques en la misma sesión de Bash con `curl`, `jq` y OpenSSL.

### Obtener el token y crear una orden

```bash
BASE=http://localhost:8080/api/v1
TOKEN=$(curl -fsS "$BASE/auth/login" \
  -H 'Content-Type: application/json' \
  --data '{"ruc":"20601234567","apiKey":"dev-webhook-secret"}' | jq -er '.token')

ORDER_CODE=$(curl -fsS "$BASE/orders" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  --data '{"merchantRuc":"20601234567","customerName":"Cliente Demo","expectedAmount":25.50,"currency":"PEN"}' |
  jq -er '.orderCode')

curl -fsS "$BASE/orders?status=PENDING" -H "Authorization: Bearer $TOKEN"
```

### Firmar y enviar el pago

Genera la firma hexadecimal HMAC-SHA256 con el secreto del webhook del comercio. Firma los mismos bytes que envía `curl`, incluidos espacios y saltos de línea.

```bash
WEBHOOK_SECRET=dev-webhook-secret
PAYMENT=$(jq -cn --arg order "$ORDER_CODE" --arg op "YAPE-$(openssl rand -hex 12)" \
  --arg date "$(date '+%Y-%m-%dT%H:%M:%S')" \
  '{operationCode:$op, provider:"YAPE", amount:25.50, senderName:"Cliente Demo",
    orderCode:$order, transactionDate:$date}')
SIGNATURE=$(printf '%s' "$PAYMENT" | openssl dgst -sha256 -hmac "$WEBHOOK_SECRET" | awk '{print $NF}')

send_payment() {
  curl -fsS "$BASE/webhooks/payments" \
    -H 'Content-Type: application/json' \
    -H 'X-Merchant-Ruc: 20601234567' \
    -H "X-Webhook-Signature: $SIGNATURE" \
    --data-binary "$PAYMENT"
  printf '\n'
}

send_payment # HTTP 200, MATCHED
send_payment # HTTP 200, DUPLICATE e idempotentReplay=true
```

### Consultar orden, pagos y cierre diario

```bash
curl -fsS "$BASE/orders/$ORDER_CODE" -H "Authorization: Bearer $TOKEN"
curl -fsS "$BASE/transactions?reconciliationStatus=MATCHED" -H "Authorization: Bearer $TOKEN"
curl -fsS "$BASE/reconciliations/logs" -H "Authorization: Bearer $TOKEN"
curl -fsS "$BASE/reconciliations/summary?date=$(date +%F)" -H "Authorization: Bearer $TOKEN"
```
