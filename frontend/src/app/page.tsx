import { CalculationForm } from "@/components/calculation-form";
import { MockServicePanel } from "@/components/mock-service-panel";

export default function Home() {
  return (
    <div className="flex flex-col gap-6">
      <CalculationForm />
      <MockServicePanel />
    </div>
  );
}
