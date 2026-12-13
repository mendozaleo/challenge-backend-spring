# Diagramas de secuencia

Este documento describe cómo fluye una petición dentro de la API, primero a alto nivel (actores y componentes) y luego a bajo nivel (clases y métodos reales del paquete `com.challenge.backend`).

Los diagramas están en [Mermaid](https://mermaid.js.org/), así que GitHub los muestra ya dibujados.

## Índice

- [Alto nivel](#alto-nivel)
  - [1. Cálculo, camino feliz](#1-cálculo-camino-feliz)
  - [2. Cálculo cuando el servicio externo falla](#2-cálculo-cuando-el-servicio-externo-falla)
  - [3. Consulta del historial paginado](#3-consulta-del-historial-paginado)
  - [4. Registro asíncrono del historial](#4-registro-asíncrono-del-historial)
- [Bajo nivel](#bajo-nivel)
  - [1. Cálculo, camino feliz](#1-cálculo-camino-feliz-1)
  - [2. Cálculo cuando el servicio externo falla](#2-cálculo-cuando-el-servicio-externo-falla-1)
  - [3. Consulta del historial paginado](#3-consulta-del-historial-paginado-1)
  - [4. Registro asíncrono del historial](#4-registro-asíncrono-del-historial-1)
- [Notas sobre el comportamiento](#notas-sobre-el-comportamiento)
- [Componentes y responsabilidades](#componentes-y-responsabilidades)

---

## Alto nivel

### 1. Cálculo, camino feliz

El cliente envía `num1` y `num2`. La API suma los números y les aplica el porcentaje vigente. Si el porcentaje en caché tiene menos de 30 minutos se usa tal cual; si expiró, se pide de nuevo al servicio externo y se guarda en la caché. La llamada queda registrada en el historial sin hacer esperar al cliente.

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant API as API (Spring Boot)
    participant Cache as Caché de porcentaje (memoria)
    participant Ext as Servicio de porcentaje (mock)
    participant DB as PostgreSQL

    Cliente->>API: POST /api/v1/calculations {num1, num2}
    API->>Cache: ¿Hay porcentaje vigente?
    alt Porcentaje vigente (menos de 30 min)
        Cache-->>API: porcentaje
    else Sin porcentaje o expirado
        API->>Ext: Obtener porcentaje
        Ext-->>API: porcentaje
        API->>Cache: Guardar porcentaje y hora
    end
    API->>API: result = (num1 + num2) + (num1 + num2) * porcentaje / 100
    API-->>Cliente: 200 OK {num1, num2, sum, percentage, result}
    API-)DB: Guardar llamada en el historial (asíncrono)
```

### 2. Cálculo cuando el servicio externo falla

Si la caché expiró y el servicio externo falla, la API usa el último porcentaje que obtuvo aunque ya haya expirado. Si nunca obtuvo uno, responde `503 Service Unavailable`. En ambos casos la llamada se registra en el historial.

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant API as API (Spring Boot)
    participant Cache as Caché de porcentaje (memoria)
    participant Ext as Servicio de porcentaje (mock)
    participant DB as PostgreSQL

    Cliente->>API: POST /api/v1/calculations {num1, num2}
    API->>Cache: ¿Hay porcentaje vigente?
    Cache-->>API: No (expirado o vacío)
    API->>Ext: Obtener porcentaje
    Ext--xAPI: Error (servicio no disponible)
    alt Hay un porcentaje guardado (aunque expirado)
        Cache-->>API: último porcentaje conocido
        API->>API: Calcular con ese porcentaje
        API-->>Cliente: 200 OK {..., percentage, result}
    else Nunca se obtuvo un porcentaje
        API-->>Cliente: 503 Service Unavailable (ErrorResponse)
    end
    API-)DB: Guardar llamada en el historial (asíncrono)
```

### 3. Consulta del historial paginado

El cliente pide una página del historial. La API valida `page` (desde 0) y `size` (de 1 a 100), consulta la base de datos ordenando de la más reciente a la más antigua y devuelve la página. Las consultas al historial no se registran en el propio historial.

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant API as API (Spring Boot)
    participant DB as PostgreSQL

    Cliente->>API: GET /api/v1/history?page=0&size=20
    alt Parámetros válidos
        API->>DB: SELECT ... ORDER BY created_at DESC, id DESC LIMIT size OFFSET page*size
        DB-->>API: filas + total
        API-->>Cliente: 200 OK {content, page, size, totalElements, totalPages}
    else page menor que 0, o size fuera de 1 a 100
        API-->>Cliente: 400 Bad Request (ErrorResponse)
    end
    Note over API,DB: Esta consulta no se guarda en el historial
```

### 4. Registro asíncrono del historial

Cada llamada a `/api/**` (salvo `/api/v1/history`) se captura al terminar: método, endpoint, parámetros, código de estado y cuerpo de la respuesta. La respuesta se entrega primero al cliente y el guardado ocurre en un hilo aparte, de modo que un fallo de la base de datos nunca afecta la respuesta.

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant API as API (hilo de la petición)
    participant Pool as Pool asíncrono (history-*)
    participant DB as PostgreSQL

    Cliente->>API: Petición a /api/**
    API->>API: Procesar la petición
    API-->>Cliente: Respuesta (éxito o error)
    API-)Pool: Encolar registro de la llamada
    Pool->>DB: INSERT INTO call_history
    alt Guardado correcto
        DB-->>Pool: OK
    else Falla la base de datos
        DB--xPool: Error
        Pool->>Pool: Registrar el error en el log (el cliente no se entera)
    end
```

---

## Bajo nivel

### 1. Cálculo, camino feliz

`CallHistoryFilter` envuelve la petición para poder leer después el cuerpo. `CalculationController` valida el `CalculationRequest` y delega en `CalculationService`, que pide el porcentaje a `PercentageService.getCurrentPercentage()`. Si el valor en `lastKnown` sigue vigente se devuelve sin bloquear; si no, `refresh()` (sincronizado) vuelve a comprobarlo y llama a `MockPercentageClient.fetchPercentage()`.

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant F as CallHistoryFilter
    participant CC as CalculationController
    participant CS as CalculationService
    participant PS as PercentageService
    participant MPC as MockPercentageClient
    participant HS as CallHistoryService

    Cliente->>F: POST /api/v1/calculations
    F->>F: shouldNotFilter() = false (ruta /api/, no es /api/v1/history)
    F->>F: Envolver en ContentCachingRequestWrapper y ContentCachingResponseWrapper
    F->>CC: chain.doFilter()
    CC->>CC: @Valid CalculationRequest (num1 y num2 no nulos)
    CC->>CS: calculate(num1, num2)
    CS->>CS: sum = num1.add(num2)
    CS->>PS: getCurrentPercentage()
    alt lastKnown no es null y isFresh() (menos de cacheTtl)
        PS-->>CS: lastKnown.value()
    else Sin valor o expirado
        PS->>PS: refresh() (synchronized)
        opt Otro hilo ya lo refrescó mientras se esperaba el lock
            PS-->>CS: lastKnown.value()
        end
        PS->>MPC: fetchPercentage()
        MPC-->>PS: value (BigDecimal)
        PS->>PS: lastKnown = new CachedPercentage(value, clock.instant())
        PS-->>CS: value
    end
    CS->>CS: result = sum.add(sum.multiply(percentage).movePointLeft(2))
    CS-->>CC: new CalculationResponse(num1, num2, sum, percentage, result)
    CC-->>F: 200 OK (JSON)
    F->>F: copyBodyToResponse()
    F-->>Cliente: 200 OK CalculationResponse
    F-)HS: recordAsync(new CallRecord(...)) en historyExecutor
```

### 2. Cálculo cuando el servicio externo falla

Cuando `MockPercentageClient` está marcado como no disponible lanza `ExternalServiceException` (también se trata como fallo que devuelva `null`). `PercentageService.refresh()` la captura: si existe un `CachedPercentage` previo lo devuelve aunque esté expirado; si no, lanza `PercentageUnavailableException`, que `GlobalExceptionHandler` convierte en `503`. El caso de petición inválida (`400`) también se muestra al inicio.

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant F as CallHistoryFilter
    participant CC as CalculationController
    participant CS as CalculationService
    participant PS as PercentageService
    participant MPC as MockPercentageClient
    participant GEH as GlobalExceptionHandler
    participant HS as CallHistoryService

    Cliente->>F: POST /api/v1/calculations
    F->>CC: chain.doFilter()
    opt Cuerpo inválido (num1 o num2 nulo, JSON mal formado)
        CC-xGEH: MethodArgumentNotValidException o HttpMessageNotReadableException
        GEH-->>F: 400 Bad Request ErrorResponse
    end
    CC->>CS: calculate(num1, num2)
    CS->>PS: getCurrentPercentage()
    PS->>PS: lastKnown es null o expiró
    PS->>PS: refresh() (synchronized)
    PS->>MPC: fetchPercentage()
    alt available = false
        MPC--xPS: throw ExternalServiceException
    else Devuelve null
        MPC-->>PS: null
        PS->>PS: throw ExternalServiceException("porcentaje vacío")
    end
    PS->>PS: catch (RuntimeException)
    alt cached != null (valor previo, aunque expirado)
        PS->>PS: log.warn("se usa el último porcentaje guardado")
        PS-->>CS: cached.value()
        CS-->>CC: CalculationResponse
        CC-->>F: 200 OK
    else cached == null (nunca hubo valor)
        PS--xCS: throw PercentageUnavailableException
        CS--xCC: se propaga
        CC-xGEH: handlePercentageUnavailable()
        GEH->>GEH: build(SERVICE_UNAVAILABLE, mensaje, request)
        GEH-->>F: 503 ErrorResponse {timestamp, status, error, message, path, details}
    end
    F->>F: copyBodyToResponse()
    F-->>Cliente: 200, 400 o 503
    F-)HS: recordAsync(CallRecord con statusCode y cuerpo)
    Note over HS: Si statusCode >= 400 el cuerpo se guarda en la columna error, si no en response
```

### 3. Consulta del historial paginado

`CallHistoryFilter.shouldNotFilter()` devuelve `true` para `/api/v1/history`, así que esta llamada no se registra. `CallHistoryController` valida `page` y `size` con `@Min`/`@Max`; `CallHistoryService.findAll()` arma un `PageRequest` ordenado por `createdAt` e `id` descendentes y lo convierte a `PageResponse<CallHistoryResponse>`.

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant F as CallHistoryFilter
    participant HC as CallHistoryController
    participant HS as CallHistoryService
    participant R as CallHistoryRepository
    participant DB as PostgreSQL
    participant GEH as GlobalExceptionHandler

    Cliente->>F: GET /api/v1/history?page=0&size=20
    F->>F: shouldNotFilter() = true (no se registra)
    F->>HC: findAll(page, size)
    alt page menor que 0, o size fuera de 1 a 100
        HC-xGEH: HandlerMethodValidationException
        GEH-->>Cliente: 400 "La petición tiene parámetros inválidos" + details
    else Valor no numérico (page=abc)
        HC-xGEH: MethodArgumentTypeMismatchException
        GEH-->>Cliente: 400 "El parámetro 'page' tiene un valor inválido"
    else Parámetros válidos
        HC->>HS: findAll(page, size)
        Note over HS: @Transactional(readOnly = true)
        HS->>HS: PageRequest.of(page, size, Sort DESC createdAt, id)
        HS->>R: findAll(pageRequest)
        R->>DB: SELECT ... FROM call_history ORDER BY created_at DESC, id DESC
        R->>DB: SELECT count(*) FROM call_history
        DB-->>R: filas y total
        R-->>HS: Page de CallHistory
        HS->>HS: PageResponse.from(page, CallHistoryResponse::from)
        HS-->>HC: PageResponse de CallHistoryResponse
        HC-->>Cliente: 200 OK {content, page, size, totalElements, totalPages}
    end
```

### 4. Registro asíncrono del historial

En el bloque `finally` de `doFilterInternal()` el filtro lee el cuerpo de la respuesta, lo devuelve al cliente con `copyBodyToResponse()` y crea un `CallRecord` (cuerpos truncados a 10 000 caracteres y endpoint a 255). `recordAsync()` está anotado con `@Async(AsyncConfig.HISTORY_EXECUTOR)`, así que Spring lo ejecuta en el pool `history-*` (2 a 4 hilos, cola de 500). Ningún error de esta parte llega al cliente.

```mermaid
sequenceDiagram
    autonumber
    participant F as CallHistoryFilter (hilo de la petición)
    participant Proxy as Proxy @Async de Spring
    participant Exec as historyExecutor (ThreadPoolTaskExecutor)
    participant HS as CallHistoryService (hilo history-*)
    participant R as CallHistoryRepository
    participant DB as PostgreSQL

    Note over F: finally de doFilterInternal()
    F->>F: responseBody = asText(cachedResponse.getContentAsByteArray())
    F->>F: cachedResponse.copyBodyToResponse() (el cliente recibe la respuesta)
    F->>F: record(cachedRequest, status, responseBody)
    F->>F: describeParameters() = body, query o "query: ..., body: ..."
    F->>Proxy: historyService.recordAsync(new CallRecord(clock.instant(), method, endpoint, parameters, status, body))
    alt Pool y cola saturados
        Proxy--xF: RejectedExecutionException (RuntimeException)
        F->>F: log.error("No se pudo encolar el historial") y se pierde el registro
    else Tarea encolada
        Proxy->>Exec: submit(tarea)
        Proxy-->>F: retorna de inmediato
        Exec-)HS: recordAsync(call)
        HS->>HS: toEntity(call)
        Note over HS: failed() = statusCode >= 400, el cuerpo va a error si falló, si no a response
        HS->>R: save(new CallHistory(createdAt, httpMethod, endpoint, parameters, statusCode, response, error))
        R->>DB: INSERT INTO call_history (created_at, http_method, endpoint, parameters, status_code, response, error)
        alt INSERT correcto
            DB-->>R: id generado (BIGSERIAL)
        else Falla la base de datos
            DB--xR: error
            R--xHS: RuntimeException
            HS->>HS: log.error("No se pudo guardar el historial")
        end
    end
```

---

## Notas sobre el comportamiento

- **No hay reintentos.** Ni `PercentageService` ni `CallHistoryService` reintentan una llamada fallida. Ante un fallo del servicio externo se usa el último porcentaje guardado como respaldo; ante un fallo al guardar el historial se escribe en el log y el registro se pierde.
- **La caché es en memoria.** El porcentaje se guarda en el campo `volatile lastKnown` de `PercentageService`, por instancia de la aplicación. Su vigencia la define `percentage.cache-ttl` (30 minutos por defecto). No se usa Redis ni otra caché externa, y el valor se pierde al reiniciar.
- **El servicio externo es un mock.** `MockPercentageClient` implementa `PercentageClient`. Su valor y disponibilidad se cambian en caliente con `PUT /mock/percentage-service` (`MockPercentageController`), que vive fuera de `/api` y por eso no se registra en el historial.
- **Qué se guarda en `call_history`:** fecha (`created_at`), método, endpoint, parámetros (cuerpo y/o query string), código de estado y el cuerpo de la respuesta en `response` (si el estado es menor que 400) o en `error` (si es 400 o más).

## Componentes y responsabilidades

| Componente | Paquete | Responsabilidad |
|---|---|---|
| `CallHistoryFilter` | `history` | Filtro (`OncePerRequestFilter`) que captura cada llamada a `/api/**`, excepto `/api/v1/history`, y la entrega a `CallHistoryService.recordAsync()` después de responder. |
| `CalculationController` | `calculation` | Expone `POST /api/v1/calculations` y valida `CalculationRequest`. |
| `CalculationRequest` / `CalculationResponse` | `calculation` | Entrada (`num1`, `num2`) y salida (`num1`, `num2`, `sum`, `percentage`, `result`) del cálculo. |
| `CalculationService` | `calculation` | Suma los números y aplica el porcentaje: `sum + sum * percentage / 100`. |
| `PercentageService` | `percentage` | Entrega el porcentaje vigente: caché en memoria con TTL, refresco sincronizado y respaldo con el último valor si el servicio externo falla. |
| `PercentageClient` | `percentage` | Contrato del servicio externo de porcentaje (`fetchPercentage()`). |
| `MockPercentageClient` | `percentage` | Implementación simulada del servicio externo, con valor y disponibilidad configurables. |
| `MockPercentageController` | `percentage` | `GET`/`PUT /mock/percentage-service` para ver y cambiar el estado del mock. |
| `PercentageProperties` | `percentage` | Configuración `percentage.cache-ttl` y `percentage.mock.*`. |
| `ExternalServiceException` | `percentage` | Fallo del servicio externo (no disponible o respuesta vacía). |
| `PercentageUnavailableException` | `percentage` | El servicio externo falló y no hay porcentaje guardado; termina en `503`. |
| `CallHistoryController` | `history` | Expone `GET /api/v1/history` con `page` (desde 0) y `size` (1 a 100). |
| `CallHistoryService` | `history` | `recordAsync()` guarda una llamada en el pool asíncrono; `findAll()` devuelve el historial paginado. |
| `CallRecord` | `history` | Datos de una llamada terminada, capturados en el hilo de la petición. |
| `CallHistory` | `history` | Entidad JPA de la tabla `call_history`. |
| `CallHistoryRepository` | `history` | Repositorio Spring Data JPA de `CallHistory`. |
| `CallHistoryResponse` | `history` | Representación de una llamada en la respuesta del historial. |
| `PageResponse` | `common` | Página estable (`content`, `page`, `size`, `totalElements`, `totalPages`). |
| `GlobalExceptionHandler` | `common` | Convierte excepciones en `ErrorResponse` con el código HTTP adecuado (400, 404, 405, 415, 503, 500). |
| `ErrorResponse` | `common` | Cuerpo de error: `timestamp`, `status`, `error`, `message`, `path`, `details`. |
| `AsyncConfig` | `config` | Habilita `@Async` y define el pool `historyExecutor` (2 a 4 hilos, cola de 500, prefijo `history-`). |
| `ClockConfig` | `config` | Provee el `Clock` (UTC) usado para fechas y para la vigencia de la caché. |
| PostgreSQL + Flyway | `db/migration` | Persisten el historial; `V1__create_call_history.sql` crea la tabla y el índice por `created_at`. |
