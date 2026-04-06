import { LineChart, Line, XAxis, YAxis, Tooltip, CartesianGrid, ResponsiveContainer } from "recharts";
import type { TransactionTrend } from "../../types/reports";

export function TrendLineChart({ data }: { data: TransactionTrend[] }) {
  return (
    <ResponsiveContainer width="100%" height={300}>
      <LineChart data={data}>
        <CartesianGrid strokeDasharray="3 3" />
        <XAxis dataKey="date" />
        <YAxis />
        <Tooltip />
        <Line type="monotone" dataKey="dailyTotal" stroke="#3b82f6" name="Daily Total" dot={false} />
        <Line type="monotone" dataKey="movingAvg" stroke="#ef4444" name="Moving Avg" dot={false} strokeDasharray="5 5" />
      </LineChart>
    </ResponsiveContainer>
  );
}
