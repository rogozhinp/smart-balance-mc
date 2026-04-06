import { BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid, ResponsiveContainer, Cell } from "recharts";
import type { CohortRow } from "../../types/reports";

function rateColor(rate: number): string {
  if (rate >= 0.8) return "#22c55e";
  if (rate >= 0.5) return "#eab308";
  if (rate >= 0.3) return "#f97316";
  return "#ef4444";
}

export function CohortHeatmap({ data }: { data: CohortRow[] }) {
  return (
    <ResponsiveContainer width="100%" height={300}>
      <BarChart data={data}>
        <CartesianGrid strokeDasharray="3 3" />
        <XAxis dataKey="cohortMonth" />
        <YAxis domain={[0, 1]} tickFormatter={(v: number) => `${(v * 100).toFixed(0)}%`} />
        <Tooltip formatter={(v: number) => `${(v * 100).toFixed(1)}%`} />
        <Bar dataKey="retentionRate" name="Retention">
          {data.map((entry, i) => (
            <Cell key={i} fill={rateColor(entry.retentionRate)} />
          ))}
        </Bar>
      </BarChart>
    </ResponsiveContainer>
  );
}
