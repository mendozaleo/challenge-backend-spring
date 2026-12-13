import { ApiError } from "@/lib/api";

/** Muestra un error de la API con un título según el código HTTP. */
export function ErrorAlert({ error }: { error: unknown }) {
  const apiError = error instanceof ApiError ? error : null;
  const status = apiError?.status ?? 0;
  const title =
    status === 503
      ? "Servicio de porcentaje no disponible (503)"
      : status === 400
        ? "Datos inválidos (400)"
        : status === 0
          ? "Sin conexión con la API"
          : `Error ${status}`;
  const message = error instanceof Error ? error.message : "Ocurrió un error inesperado";

  return (
    <div role="alert" className="rounded-xl border border-red-300 bg-red-50 p-4 text-sm text-red-800 dark:border-red-900 dark:bg-red-950/40 dark:text-red-200">
      <p className="font-semibold">{title}</p>
      <p className="mt-1">{message}</p>
      {status === 503 && (
        <p className="mt-1">
          El servicio externo falló y la API no tiene ningún porcentaje guardado. Vuelve a encenderlo en el panel del servicio simulado.
        </p>
      )}
      {apiError && apiError.details.length > 0 && (
        <ul className="mt-2 list-disc pl-5">
          {apiError.details.map((detail) => (
            <li key={detail}>{detail}</li>
          ))}
        </ul>
      )}
    </div>
  );
}
