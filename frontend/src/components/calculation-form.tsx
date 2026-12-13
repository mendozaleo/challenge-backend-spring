"use client";

import { useActionState, useState } from "react";
import { ErrorAlert } from "@/components/error-alert";
import { calculate, isValidDecimal } from "@/lib/api";
import type { CalculationResponse } from "@/types/api";

type State =
  | { kind: "idle" }
  | { kind: "success"; data: CalculationResponse }
  | { kind: "error"; error: unknown };

const format = new Intl.NumberFormat("es-MX", { maximumFractionDigits: 10 });

export function CalculationForm() {
  const [num1, setNum1] = useState("5");
  const [num2, setNum2] = useState("5");

  const [state, submit, pending] = useActionState<State>(async () => {
    try {
      return { kind: "success", data: await calculate({ num1, num2 }) };
    } catch (error) {
      return { kind: "error", error };
    }
  }, { kind: "idle" });

  const invalid1 = num1 !== "" && !isValidDecimal(num1);
  const invalid2 = num2 !== "" && !isValidDecimal(num2);

  return (
    <section className="rounded-2xl border border-border bg-card p-6 shadow-sm">
      <h2 className="text-lg font-semibold">Calcular</h2>
      <p className="mt-1 text-sm text-muted">
        Suma <code className="font-mono">num1 + num2</code> y aplica el porcentaje que entrega el servicio externo.
      </p>

      <form action={submit} className="mt-6 grid gap-4 sm:grid-cols-[1fr_1fr_auto] sm:items-end">
        <NumberField label="num1" value={num1} onChange={setNum1} invalid={invalid1} />
        <NumberField label="num2" value={num2} onChange={setNum2} invalid={invalid2} />
        <button
          type="submit"
          disabled={pending || !num1 || !num2 || invalid1 || invalid2}
          className="h-11 rounded-full bg-accent px-6 font-medium text-accent-foreground transition-opacity hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {pending ? "Calculando…" : "Calcular"}
        </button>
      </form>

      <div className="mt-6" aria-live="polite">
        {state.kind === "error" && <ErrorAlert error={state.error} />}
        {state.kind === "success" && <Result data={state.data} />}
      </div>
    </section>
  );
}

function NumberField({
  label,
  value,
  onChange,
  invalid,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  invalid: boolean;
}) {
  return (
    <label className="flex flex-col gap-1.5 text-sm font-medium">
      {label}
      <input
        name={label}
        inputMode="decimal"
        autoComplete="off"
        required
        value={value}
        onChange={(event) => onChange(event.target.value)}
        aria-invalid={invalid}
        placeholder="0"
        className="h-11 rounded-xl border border-border bg-background px-3 font-mono outline-none focus:border-accent focus:ring-2 focus:ring-accent/30 aria-invalid:border-red-500"
      />
      {invalid && <span className="text-xs font-normal text-red-600">Escribe un número, por ejemplo 12.5 o -3</span>}
    </label>
  );
}

function Result({ data }: { data: CalculationResponse }) {
  return (
    <div className="grid gap-3 sm:grid-cols-3">
      <Stat label="Suma" value={format.format(data.sum)} hint={`${format.format(data.num1)} + ${format.format(data.num2)}`} />
      <Stat label="Porcentaje aplicado" value={`${format.format(data.percentage)} %`} hint="Del servicio externo o de la caché" />
      <Stat label="Resultado" value={format.format(data.result)} hint="suma + suma × porcentaje / 100" highlight />
    </div>
  );
}

function Stat({ label, value, hint, highlight }: { label: string; value: string; hint: string; highlight?: boolean }) {
  return (
    <div className={`rounded-xl border p-4 ${highlight ? "border-accent bg-accent/10" : "border-border"}`}>
      <p className="text-xs uppercase tracking-wide text-muted">{label}</p>
      <p className="mt-1 font-mono text-2xl font-semibold">{value}</p>
      <p className="mt-1 text-xs text-muted">{hint}</p>
    </div>
  );
}
