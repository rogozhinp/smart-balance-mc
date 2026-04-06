import { createColumnHelper } from "@tanstack/react-table";
import type * as T from "../../types/reports";

const fmt = (n: number) => n.toLocaleString("en-US", { maximumFractionDigits: 2 });

const bs = createColumnHelper<T.BranchSummary>();
export const branchSummaryColumns = [
  bs.accessor("branchId", { header: "Branch" }),
  bs.accessor("clientCount", { header: "Clients" }),
  bs.accessor("totalBalance", { header: "Total Balance", cell: (i) => fmt(i.getValue()) }),
  bs.accessor("avgBalance", { header: "Avg Balance", cell: (i) => fmt(i.getValue()) }),
  bs.accessor("transactionCount", { header: "Transactions" }),
];

const tc = createColumnHelper<T.TopClient>();
export const topClientColumns = [
  tc.accessor("rank", { header: "#" }),
  tc.accessor("clientId", { header: "Client ID" }),
  tc.accessor("username", { header: "Username" }),
  tc.accessor("totalTurnover", { header: "Turnover", cell: (i) => fmt(i.getValue()) }),
  tc.accessor("accountCount", { header: "Accounts" }),
];

const cr = createColumnHelper<T.CohortRow>();
export const cohortColumns = [
  cr.accessor("cohortMonth", { header: "Cohort" }),
  cr.accessor("totalClients", { header: "Total" }),
  cr.accessor("retained", { header: "Retained" }),
  cr.accessor("retentionRate", { header: "Retention %", cell: (i) => `${(i.getValue() * 100).toFixed(1)}%` }),
];

const ic = createColumnHelper<T.InactiveClient>();
export const inactiveClientColumns = [
  ic.accessor("clientId", { header: "Client ID" }),
  ic.accessor("username", { header: "Username" }),
  ic.accessor("lastTransactionDate", { header: "Last Transaction" }),
  ic.accessor("daysSinceLastTransaction", { header: "Days Inactive" }),
];

const at = createColumnHelper<T.AccountTurnover>();
export const accountTurnoverColumns = [
  at.accessor("accountId", { header: "Account" }),
  at.accessor("clientId", { header: "Client" }),
  at.accessor("accountType", { header: "Type" }),
  at.accessor("totalIncome", { header: "Income", cell: (i) => fmt(i.getValue()) }),
  at.accessor("totalExpense", { header: "Expense", cell: (i) => fmt(i.getValue()) }),
  at.accessor("netFlow", { header: "Net Flow", cell: (i) => fmt(i.getValue()) }),
];

const tt = createColumnHelper<T.TransactionTrend>();
export const transactionTrendColumns = [
  tt.accessor("date", { header: "Date" }),
  tt.accessor("dailyTotal", { header: "Daily Total", cell: (i) => fmt(i.getValue()) }),
  tt.accessor("movingAvg", { header: "Moving Avg", cell: (i) => fmt(i.getValue()) }),
  tt.accessor("cumulativeTotal", { header: "Cumulative", cell: (i) => fmt(i.getValue()) }),
];

const st = createColumnHelper<T.SuspiciousTransaction>();
export const suspiciousColumns = [
  st.accessor("transactionId", { header: "Tx ID" }),
  st.accessor("clientId", { header: "Client" }),
  st.accessor("amount", { header: "Amount", cell: (i) => fmt(i.getValue()) }),
  st.accessor("avgAmount", { header: "Avg Amount", cell: (i) => fmt(i.getValue()) }),
  st.accessor("deviationFactor", { header: "Deviation", cell: (i) => `${i.getValue().toFixed(1)}x` }),
];

const bp = createColumnHelper<T.BalancePoint>();
export const balanceHistoryColumns = [
  bp.accessor("month", { header: "Month" }),
  bp.accessor("endBalance", { header: "End Balance", cell: (i) => fmt(i.getValue()) }),
  bp.accessor("monthlyIncome", { header: "Income", cell: (i) => fmt(i.getValue()) }),
  bp.accessor("monthlyExpense", { header: "Expense", cell: (i) => fmt(i.getValue()) }),
];
