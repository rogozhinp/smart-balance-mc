import { AreaChart, Area, XAxis, YAxis, Tooltip, CartesianGrid, ResponsiveContainer } from "recharts";
import type { BalancePoint } from "../../types/reports";

export function BalanceAreaChart({ data }: { data: BalancePoint[] }) {
  return (
    <ResponsiveContainer width="100%" height={300}>
      <AreaChart data={data}>
        <CartesianGrid strokeDasharray="3 3" />
        <XAxis dataKey="month" />
        <YAxis />
        <Tooltip />
        <Area type="monotone" dataKey="endBalance" stroke="#3b82f6" fill="#93c5fd" name="Balance" />
        <Area type="monotone" dataKey="monthlyIncome" stroke="#22c55e" fill="#bbf7d0" name="Income" />
        <Area type="monotone" dataKey="monthlyExpense" stroke="#ef4444" fill="#fecaca" name="Expense" />
      </AreaChart>
    </ResponsiveContainer>
  );
}
