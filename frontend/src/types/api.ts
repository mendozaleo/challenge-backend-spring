/** Cuerpo de POST /api/v1/calculations. */
export interface CalculationRequest {
  num1: string;
  num2: string;
}

/** Respuesta de POST /api/v1/calculations. */
export interface CalculationResponse {
  num1: number;
  num2: number;
  sum: number;
  /** Porcentaje aplicado: 10 significa 10 %. */
  percentage: number;
  result: number;
}

/** Un registro de GET /api/v1/history. */
export interface CallHistoryEntry {
  id: number;
  /** Fecha ISO 8601 en UTC. */
  date: string;
  method: string;
  endpoint: string;
  parameters: string | null;
  status: number;
  response: string | null;
  error: string | null;
}

/** Página genérica que devuelve el backend. */
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** Estado de GET y PUT /mock/percentage-service. */
export interface MockPercentageState {
  value: number;
  available: boolean;
}

/** Cuerpo de PUT /mock/percentage-service: los campos omitidos no cambian. */
export interface MockPercentageConfig {
  value?: number;
  available?: boolean;
}

/** Formato común de error del @RestControllerAdvice del backend. */
export interface ErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  details: string[];
}
