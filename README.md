# Challenge Backend: API REST en Spring Boot

API REST en **Spring Boot 4.2 y Java 21** que:

1. Suma `num1` y `num2` y aplica un porcentaje adicional que entrega un servicio externo (simulado con un mock).
2. Guarda ese porcentaje en memoria durante **30 minutos**. Si el servicio externo falla, usa el último valor guardado; si nunca hubo uno, responde **503**.
3. Registra cada llamada (fecha, endpoint, parámetros, respuesta o error) en **PostgreSQL** de forma **asíncrona**, y la expone en un endpoint **paginado**.

Incluye un frontend en [`frontend/`](frontend/README.md) hecho con **Next.js 16, React 19, TypeScript y Tailwind CSS 4** para hacer cálculos, ver el historial y controlar el servicio externo simulado.

## Cómo ejecutarlo

### Con Docker Compose (recomendado)

Requisitos: Docker y Docker Compose.

```bash
docker compose up --build
```

Esto levanta PostgreSQL 16, la API y el frontend. Cuando arrancan:

- Frontend: http://localhost:3000
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI (JSON): http://localhost:8080/v3/api-docs
- Health check: http://localhost:8080/actuator/health

Para detenerlo: `docker compose down` (agrega `-v` para borrar también los datos del historial).

### En local, sin Docker para la API

Requisitos: Java 21 y una base PostgreSQL. Puedes levantar solo la base con Compose:

```bash
docker compose up -d postgres
./mvnw spring-boot:run
```

Y en otra terminal, el frontend (necesita Node.js 20.9 o superior):

```bash
cd frontend
npm install
npm run dev
```

### Tests

```bash
./mvnw test
```

Los tests no necesitan base de datos ni Docker.

## Endpoints

### `POST /api/v1/calculations`

Suma los dos números y aplica el porcentaje: `resultado = (num1 + num2) + (num1 + num2) * porcentaje / 100`.

```bash
curl -X POST http://localhost:8080/api/v1/calculations \
  -H "Content-Type: application/json" \
  -d '{"num1": 5, "num2": 5}'
```

```json
{ "num1": 5, "num2": 5, "sum": 10, "percentage": 10, "result": 11.00 }
```

| Código | Cuándo |
|--------|--------|
| 200 | Cálculo realizado (con el porcentaje del servicio externo o el guardado en caché). |
| 400 | Falta `num1` o `num2`, o el cuerpo no es un JSON válido. |
| 503 | El servicio externo falló y no hay ningún porcentaje guardado. |

Los números se manejan con `BigDecimal`, así que no hay errores de redondeo con decimales.

### `GET /api/v1/history?page=0&size=20`

Devuelve las llamadas registradas, de la más reciente a la más antigua. `page` empieza en 0 y `size` va de 1 a 100 (por defecto 20).

```json
{
  "content": [
    {
      "id": 3,
      "date": "2026-12-11T07:02:43.263094Z",
      "method": "POST",
      "endpoint": "/api/v1/calculations",
      "parameters": "{\"num1\":100,\"num2\":0}",
      "status": 200,
      "response": "{\"num1\":100,\"num2\":0,\"sum\":100,\"percentage\":10,\"result\":110.00}",
      "error": null
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

Si la llamada falló, el cuerpo del error queda en `error` y `response` queda vacío. Las consultas al propio historial no se registran, para que el historial no crezca con cada consulta.

### Servicio externo simulado: `GET` y `PUT /mock/percentage-service`

El reto permite que el servicio externo sea un mock. Este endpoint permite cambiar su valor o apagarlo sin reiniciar la API, para probar la caché y los fallos:

```bash
# Simular que el servicio externo se cae
curl -X PUT http://localhost:8080/mock/percentage-service \
  -H "Content-Type: application/json" -d '{"available": false}'

# Cambiar el porcentaje que devuelve
curl -X PUT http://localhost:8080/mock/percentage-service \
  -H "Content-Type: application/json" -d '{"value": 15, "available": true}'
```

## Formato de errores

Todos los errores salen de un `@RestControllerAdvice` con el mismo formato:

```json
{
  "timestamp": "2026-12-11T07:02:43.291Z",
  "status": 400,
  "error": "Bad Request",
  "message": "La petición tiene campos inválidos",
  "path": "/api/v1/calculations",
  "details": ["num2: num2 es obligatorio"]
}
```

## Configuración

| Variable | Por defecto | Uso |
|----------|-------------|-----|
| `DB_URL` | `jdbc:postgresql://localhost:5432/challenge` | URL de PostgreSQL |
| `DB_USERNAME` / `DB_PASSWORD` | `challenge` / `challenge` | Credenciales de la base |
| `PERCENTAGE_CACHE_TTL` | `30m` | Vigencia del porcentaje en caché |
| `PERCENTAGE_MOCK_VALUE` | `10` | Porcentaje inicial del mock |
| `PERCENTAGE_MOCK_AVAILABLE` | `true` | Si el mock arranca disponible |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000` | Orígenes que pueden llamar a la API desde el navegador, separados por comas |

Para ver el respaldo de la caché en segundos en vez de 30 minutos, arranca con `PERCENTAGE_CACHE_TTL=10s`, haz un cálculo, apaga el mock con el `PUT` de arriba y vuelve a calcular pasados 10 segundos: la respuesta sigue usando el último porcentaje.

## Diseño

```
com.challenge.backend
├── calculation   Controller y Service del cálculo
├── percentage    Cliente del servicio externo (interfaz + mock) y PercentageService con la caché
├── history       Entidad, Repository, Service, Controller y el filtro que captura cada llamada
├── common        Manejo global de errores y DTOs compartidos
└── config        Executor asíncrono, Clock, OpenAPI y CORS
```

- **Caché del porcentaje.** `PercentageService` guarda el último valor y la hora en que se obtuvo. Mientras tenga menos de 30 minutos lo devuelve sin llamar al servicio. Al expirar intenta refrescarlo; si el servicio falla devuelve el último valor conocido, y si no hay ninguno lanza `PercentageUnavailableException` (503). El refresco está sincronizado para que muchas peticiones simultáneas no llamen todas al servicio externo. La hora viene de un `Clock` inyectado, lo que permite probar la expiración sin esperar.
- **Historial asíncrono.** `CallHistoryFilter` captura método, ruta, parámetros (cuerpo y query string), código de estado y cuerpo de la respuesta de cada llamada bajo `/api/`, incluidas las que terminan en error. Después entrega el registro a `CallHistoryService.recordAsync`, que corre en un pool propio (`historyExecutor`) con `@Async`. Si la base falla o el pool se satura, el error se registra en el log y la respuesta al cliente no se ve afectada.
- **Base de datos.** PostgreSQL solo guarda el historial. El esquema lo crea Flyway (`src/main/resources/db/migration`) y Hibernate solo lo valida.
- **CORS.** `CorsConfig` permite que el frontend llame a `/api/**` y `/mock/**` desde otro origen. Las peticiones preflight (`OPTIONS`) no se guardan en el historial.
- **Servicio externo.** `PercentageClient` es una interfaz; `MockPercentageClient` es la implementación actual. Conectar un servicio real consiste en agregar otra implementación.

## Tests

Hay tests unitarios con JUnit 5 y Mockito, y tests de la capa web con `@WebMvcTest`:

- `PercentageServiceTest`: primer valor, uso de la caché dentro de los 30 minutos, refresco al expirar, respaldo al último valor cuando el servicio falla, error cuando falla sin valor guardado y respuesta vacía del servicio.
- `CalculationServiceTest`: el cálculo con enteros, decimales, negativos y porcentaje cero, y la propagación del error.
- `CalculationControllerTest` y `CallHistoryControllerTest`: códigos HTTP (200, 400, 405, 503), formato de errores, paginación y que cada llamada, exitosa o fallida, se envía al historial.
- `CorsConfigTest`: el origen del frontend pasa el preflight, otro origen recibe 403 y el preflight no se registra en el historial.
- `CallHistoryServiceTest`: qué se guarda en `response` y en `error`, orden del historial y que un fallo de la base no se propaga.
