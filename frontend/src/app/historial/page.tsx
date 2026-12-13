import type { Metadata } from "next";
import { HistoryTable } from "@/components/history-table";

export const metadata: Metadata = {
  title: "Historial · Challenge Backend",
};

export default function HistoryPage() {
  return <HistoryTable />;
}
