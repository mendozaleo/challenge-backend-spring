"use client";

import { Fragment, useEffect, useState } from "react";
import { ErrorAlert } from "@/components/error-alert";
import { getHistory } from "@/lib/api";
import type { CallHistoryEntry, PageResponse } from "@/types/api";

const PAGE_SIZES = [10, 20, 50, 100];
const dateFormat = new Intl.DateTimeFormat("es-MX", { dateStyle: "short", timeStyle: "medium" });

export function HistoryTable() {
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [data, setData] = useState<PageResponse<CallHistoryEntry> | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [expanded, setExpanded] = useState<number | null>(null);
  const [reload, setReload] = useState(0);
  // La consulta en curso; loading se deriva de si su respuesta ya llegó.
  const requestKey = `${page}:${size}:${reload}`;
  const [loadedKey, setLoadedKey] = useState<string | null>(null);
  const loading = loadedKey !== requestKey;

  useEffect(() => {
    let cancelled = false;
    getHistory(page, size)
      .then((result) => {
        if (cancelled) return;
        setData(result);
        setError(null);
      })
      .catch((cause) => {
        if (!cancelled) setError(cause);
      })
      .finally(() => {
        if (!cancelled) setLoadedKey(requestKey);
      });
    return () => {
      cancelled = true;
    };
  }, [page, size, requestKey]);

  const totalPages = data?.totalPages ?? 0;

  return (
    <section className="rounded-2xl border border-border bg-card p-6 shadow-sm">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-semibold">Historial de llamadas</h2>
          <p className="mt-1 text-sm text-muted">
            Cada llamada a la API, de la más reciente a la más antigua. El registro es asíncrono: una llamada recién hecha puede tardar un instante en aparecer.
          </p>
        </div>
        <div className="flex items-center gap-3 text-sm">
          <label className="flex items-center gap-2">
            Por página
            <select
              value={size}
              onChange={(event) => {
                setSize(Number(event.target.value));
                setPage(0);
              }}
              className="h-9 rounded-lg border border-border bg-background px-2"
            >
              {PAGE_SIZES.map((option) => (
                <option key={option} value={option}>{option}</option>
              ))}
            </select>
          </label>
          <button
            type="button"
            onClick={() => setReload((n) => n + 1)}
            disabled={loading}
            className="h-9 rounded-full bg-accent px-4 font-medium text-accent-foreground hover:opacity-90 disabled:opacity-50"
          >
            {loading ? "Cargando…" : "Actualizar"}
          </button>
        </div>
      </div>

      {error != null && (
        <div className="mt-6">
          <ErrorAlert error={error} />
        </div>
      )}

      {data && (
        <div className="mt-6 overflow-x-auto">
          <table className="w-full min-w-[640px] text-left text-sm">
            <thead className="border-b border-border text-xs uppercase tracking-wide text-muted">
              <tr>
                <th className="py-2 pr-3 font-medium">#</th>
                <th className="py-2 pr-3 font-medium">Fecha</th>
                <th className="py-2 pr-3 font-medium">Llamada</th>
                <th className="py-2 pr-3 font-medium">Parámetros</th>
                <th className="py-2 pr-3 font-medium">Estado</th>
                <th className="py-2 font-medium"><span className="sr-only">Detalle</span></th>
              </tr>
            </thead>
            <tbody>
              {data.content.length === 0 && (
                <tr>
                  <td colSpan={6} className="py-8 text-center text-muted">
                    Todavía no hay llamadas registradas. Haz un cálculo y vuelve aquí.
                  </td>
                </tr>
              )}
              {data.content.map((entry) => (
                <Fragment key={entry.id}>
                  <tr className="border-b border-border/60 align-top">
                    <td className="py-3 pr-3 font-mono text-muted">{entry.id}</td>
                    <td className="py-3 pr-3 whitespace-nowrap">{dateFormat.format(new Date(entry.date))}</td>
                    <td className="py-3 pr-3 font-mono">
                      <span className="font-semibold">{entry.method}</span> {entry.endpoint}
                    </td>
                    <td className="max-w-56 truncate py-3 pr-3 font-mono text-muted" title={entry.parameters ?? ""}>
                      {entry.parameters ?? "—"}
                    </td>
                    <td className="py-3 pr-3"><StatusBadge status={entry.status} /></td>
                    <td className="py-3 text-right">
                      <button
                        type="button"
                        onClick={() => setExpanded(expanded === entry.id ? null : entry.id)}
                        aria-expanded={expanded === entry.id}
                        className="text-accent hover:underline"
                      >
                        {expanded === entry.id ? "Ocultar" : "Ver"}
                      </button>
                    </td>
                  </tr>
                  {expanded === entry.id && (
                    <tr className="border-b border-border/60">
                      <td colSpan={6} className="pb-4">
                        <Detail entry={entry} />
                      </td>
                    </tr>
                  )}
                </Fragment>
              ))}
            </tbody>
          </table>

          <div className="mt-4 flex flex-wrap items-center justify-between gap-3 text-sm">
            <span className="text-muted">
              {data.totalElements} {data.totalElements === 1 ? "llamada" : "llamadas"} en total
            </span>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setPage((p) => p - 1)}
                disabled={loading || page === 0}
                className="h-9 rounded-full border border-border px-4 disabled:opacity-40"
              >
                Anterior
              </button>
              <span className="px-2">
                Página {totalPages === 0 ? 0 : page + 1} de {totalPages}
              </span>
              <button
                type="button"
                onClick={() => setPage((p) => p + 1)}
                disabled={loading || page + 1 >= totalPages}
                className="h-9 rounded-full border border-border px-4 disabled:opacity-40"
              >
                Siguiente
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}

function StatusBadge({ status }: { status: number }) {
  const color =
    status < 300
      ? "bg-emerald-100 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-300"
      : status < 500
        ? "bg-amber-100 text-amber-800 dark:bg-amber-950 dark:text-amber-300"
        : "bg-red-100 text-red-800 dark:bg-red-950 dark:text-red-300";
  return <span className={`rounded-full px-2.5 py-0.5 font-mono text-xs font-semibold ${color}`}>{status}</span>;
}

function Detail({ entry }: { entry: CallHistoryEntry }) {
  return (
    <div className="grid gap-3 rounded-xl bg-background p-4 md:grid-cols-2">
      <JsonBlock title="Parámetros" text={entry.parameters} />
      {entry.error ? (
        <JsonBlock title="Error" text={entry.error} danger />
      ) : (
        <JsonBlock title="Respuesta" text={entry.response} />
      )}
    </div>
  );
}

function JsonBlock({ title, text, danger }: { title: string; text: string | null; danger?: boolean }) {
  return (
    <div>
      <p className={`text-xs font-semibold uppercase tracking-wide ${danger ? "text-red-600" : "text-muted"}`}>{title}</p>
      <pre className="mt-1 overflow-x-auto whitespace-pre-wrap break-all font-mono text-xs">{pretty(text)}</pre>
    </div>
  );
}

function pretty(text: string | null): string {
  if (!text) return "—";
  try {
    return JSON.stringify(JSON.parse(text), null, 2);
  } catch {
    return text;
  }
}
