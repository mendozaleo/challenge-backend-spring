import type {
  CalculationRequest,
  CalculationResponse,
  CallHistoryEntry,
  ErrorResponse,
  MockPercentageConfig,
  MockPercentageState,
  PageResponse,
} from "@/types/api";

/**
 * URL base del backend. El navegador llama directo a la API, por eso el backend
 * habilita CORS para el origen del frontend. Se fija al compilar (NEXT_PUBLIC_).
 */
export const API_URL = (
  process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080"
).replace(/\/+$/, "");

/** Error de una llamada a la API, con el cuerpo de error del backend si lo hubo. */
export class ApiError extends Error {
  constructor(
    message: string,
    /** Código HTTP; 0 si no hubo respuesta (backend apagado, CORS, red). */
    readonly status: number,
    readonly details: string[] = [],
  ) {
    super(message);
    this.name = "ApiError";
  }
}

/** Número decimal con signo opcional, como lo acepta BigDecimal en el backend. */
const DECIMAL = /^-?\d+(\.\d+)?$/;

export function isValidDecimal(value: string): boolean {
  return DECIMAL.test(value.trim());
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      ...init,
      headers: { "Content-Type": "application/json", ...init?.headers },
      cache: "no-store",
    });
  } catch {
    throw new ApiError(
      `No se pudo conectar con la API en ${API_URL}. Revisa que el backend esté levantado y que permita este origen (CORS).`,
      0,
    );
  }

  if (!response.ok) {
    const body = await readJson<Partial<ErrorResponse>>(response);
    throw new ApiError(
      body?.message ?? `La API respondió ${response.status} ${response.statusText}`,
      response.status,
      body?.details ?? [],
    );
  }
  return (await response.json()) as T;
}

async function readJson<T>(response: Response): Promise<T | null> {
  try {
    return (await response.json()) as T;
  } catch {
    return null;
  }
}

/**
 * POST /api/v1/calculations. Los números viajan como literales JSON escritos a mano
 * para no perder precisión al pasar por el tipo number de JavaScript.
 */
export function calculate({ num1, num2 }: CalculationRequest) {
  if (!isValidDecimal(num1) || !isValidDecimal(num2)) {
    throw new ApiError("num1 y num2 deben ser números", 400);
  }
  return request<CalculationResponse>("/api/v1/calculations", {
    method: "POST",
    body: `{"num1":${num1.trim()},"num2":${num2.trim()}}`,
  });
}

/** GET /api/v1/history, con page desde 0 y size de 1 a 100. */
export function getHistory(page: number, size: number) {
  const query = new URLSearchParams({ page: String(page), size: String(size) });
  return request<PageResponse<CallHistoryEntry>>(`/api/v1/history?${query}`);
}

/** GET /mock/percentage-service. */
export function getMockPercentage() {
  return request<MockPercentageState>("/mock/percentage-service");
}

/** PUT /mock/percentage-service. */
export function configureMockPercentage(config: MockPercentageConfig) {
  return request<MockPercentageState>("/mock/percentage-service", {
    method: "PUT",
    body: JSON.stringify(config),
  });
}
