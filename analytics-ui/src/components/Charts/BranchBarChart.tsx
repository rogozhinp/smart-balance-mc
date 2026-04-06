import { BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid, ResponsiveContainer } from "recharts";
import type { BranchSummary } from "../../types/reports";

export function BranchBarChart({ data }: { data: BranchSummary[] }) {
  return (
    <ResponsiveContainer width="100%" height={300}>
      <BarChart data={data}>
        <CartesianGrid strokeDasharray="3 3" />
        <XAxis dataKey="branchId" label={{ value: "Branch", position: "insideBottom", offset: -5 }} />
        <YAxis />
        <Tooltip />
        <Bar dataKey="totalBalance" fill="#3b82f6" name="Total Balance" />
        <Bar dataKey="transactionCount" fill="#10b981" name="Transactions" />
      </BarChart>
    </ResponsiveContainer>
  );
}
