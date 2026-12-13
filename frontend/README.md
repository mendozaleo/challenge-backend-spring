# Frontend del Challenge Backend

Interfaz web para la API de Spring Boot de este repositorio, hecha con **Next.js 16 (App Router), React 19, TypeScript 5 y Tailwind CSS 4**, compilada con Turbopack.

## Páginas

| Ruta | Qué hace | Endpoints que usa |
|------|----------|-------------------|
| `/` | Formulario de cálculo (`num1`, `num2`) con suma, porcentaje aplicado y resultado. Panel para cambiar el porcentaje del servicio simulado o simular su caída. | `POST /api/v1/calculations`, `GET` y `PUT /mock/percentage-service` |
| `/historial` | Tabla paginada del historial, con tamaño de página (10 a 100) y detalle de parámetros, respuesta o error de cada llamada. | `GET /api/v1/history?page=&size=` |

Los errores del backend (400, 503 y el resto) se muestran con el mensaje y los detalles que devuelve el `@RestControllerAdvice`. Si la API no responde, se avisa que no hay conexión.

## Cómo se conecta con la API

El navegador llama directo al backend, así que el backend habilita CORS para el origen del frontend (`CORS_ALLOWED_ORIGINS`, por defecto `http://localhost:3000`).

La URL del backend se configura con `NEXT_PUBLIC_API_URL` (por defecto `http://localhost:8080`). Como es una variable `NEXT_PUBLIC_`, queda fija en el bundle al compilar: si cambia, hay que volver a compilar.

Los números se envían al backend como literales JSON tal como se escribieron, sin pasar por `number`, para no perder precisión con decimales.

## Desarrollo

Requisitos: Node.js 20.9 o superior y la API corriendo en `http://localhost:8080`.

```bash
cd frontend
npm install
npm run dev      # http://localhost:3000
npm run lint
npm run build
```

Para apuntar a otra API, copia `.env.example` a `.env.local` y cambia `NEXT_PUBLIC_API_URL`.

## Estructura

```
src/
├── app/            Rutas del App Router: / y /historial
├── components/     Formulario de cálculo, panel del mock, tabla del historial y alertas de error
├── lib/api.ts      Cliente de la API: fetch, manejo de errores y validación de decimales
└── types/api.ts    Tipos de las peticiones y respuestas del backend
```
