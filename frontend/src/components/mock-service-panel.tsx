"use client";

import { useEffect, useState, useTransition } from "react";
import { ErrorAlert } from "@/components/error-alert";
import { configureMockPercentage, getMockPercentage, isValidDecimal } from "@/lib/api";
import type { MockPercentageConfig, MockPercentageState } from "@/types/api";

/** Controla el servicio externo simulado para probar la caché y el error 503. */
export function MockServicePanel() {
  const [state, setState] = useState<MockPercentageState | null>(null);
  const [value, setValue] = useState("");
  const [error, setError] = useState<unknown>(null);
  const [pending, startTransition] = useTransition();

  useEffect(() => {
    getMockPercentage()
      .then((current) => {
        setState(current);
        setValue(String(current.value));
      })
      .catch(setError);
  }, []);

  function update(config: MockPercentageConfig) {
    startTransition(async () => {
      try {
        const next = await configureMockPercentage(config);
        setState(next);
        setValue(String(next.value));
        setError(null);
      } catch (cause) {
        setError(cause);
      }
    });
  }

  const validValue = isValidDecimal(value) && Number(value) >= 0;

  return (
    <section className="rounded-2xl border border-border bg-card p-6 shadow-sm">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-lg font-semibold">Servicio externo simulado</h2>
          <p className="mt-1 text-sm text-muted">
            Cambia el porcentaje o apaga el servicio para ver la caché de 30 minutos y el error 503.
          </p>
        </div>
        {state && (
          <span
            className={`rounded-full px-3 py-1 text-xs font-semibold ${
              state.available
                ? "bg-emerald-100 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-300"
                : "bg-red-100 text-red-800 dark:bg-red-950 dark:text-red-300"
            }`}
          >
            {state.available ? "Disponible" : "Caído"}
          </span>
        )}
      </div>

      {state && (
        <div className="mt-6 flex flex-wrap items-end gap-3">
          <form
            className="flex items-end gap-3"
            onSubmit={(event) => {
              event.preventDefault();
              if (validValue) update({ value: Number(value) });
            }}
          >
            <label className="flex flex-col gap-1.5 text-sm font-medium">
              Porcentaje
              <input
                inputMode="decimal"
                value={value}
                onChange={(event) => setValue(event.target.value)}
                aria-invalid={!validValue}
                className="h-10 w-28 rounded-xl border border-border bg-background px-3 font-mono outline-none focus:border-accent focus:ring-2 focus:ring-accent/30 aria-invalid:border-red-500"
              />
            </label>
            <button
              type="submit"
              disabled={pending || !validValue}
              className="h-10 rounded-full border border-border px-4 text-sm font-medium hover:bg-background disabled:opacity-50"
            >
              Guardar
            </button>
          </form>
          <button
            type="button"
            disabled={pending}
            onClick={() => update({ available: !state.available })}
            className="h-10 rounded-full border border-border px-4 text-sm font-medium hover:bg-background disabled:opacity-50"
          >
            {state.available ? "Simular caída" : "Volver a encender"}
          </button>
        </div>
      )}

      {!state && !error && <p className="mt-6 text-sm text-muted">Cargando estado…</p>}
      {error != null && (
        <div className="mt-6">
          <ErrorAlert error={error} />
        </div>
      )}
    </section>
  );
}
