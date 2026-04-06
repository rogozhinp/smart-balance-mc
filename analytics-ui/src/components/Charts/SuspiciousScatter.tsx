import { ScatterChart, Scatter, XAxis, YAxis, Tooltip, CartesianGrid, ResponsiveContainer, ZAxis } from "recharts";
import type { SuspiciousTransaction } from "../../types/reports";

export function SuspiciousScatter({ data }: { data: SuspiciousTransaction[] }) {
  return (
    <ResponsiveContainer width="100%" height={300}>
      <ScatterChart>
        <CartesianGrid strokeDasharray="3 3" />
        <XAxis dataKey="avgAmount" name="Avg Amount" type="number" />
        <YAxis dataKey="amount" name="Amount" type="number" />
        <ZAxis dataKey="deviationFactor" name="Deviation" range={[40, 400]} />
        <Tooltip cursor={{ strokeDasharray: "3 3" }} />
        <Scatter data={data} fill="#ef4444" name="Suspicious" />
      </ScatterChart>
    </ResponsiveContainer>
  );
}
