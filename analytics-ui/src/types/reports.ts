export interface Alternative {
  name: string;
  query: string;
  description: string;
}

export interface ReportResponse<T> {
  data: T[];
  query: string;
  explain: string;
  executionTimeMs: number;
  alternatives: Alternative[];
}

export interface BranchSummary {
  branchId: number;
  clientCount: number;
  totalBalance: number;
  avgBalance: number;
  transactionCount: number;
}

export interface TopClient {
  rank: number;
  clientId: number;
  username: string;
  totalTurnover: number;
  accountCount: number;
}

export interface CohortRow {
  cohortMonth: string;
  totalClients: number;
  retained: number;
  retentionRate: number;
}

export interface InactiveClient {
  clientId: number;
  username: string;
  lastTransactionDate: string;
  daysSinceLastTransaction: number;
}

export interface AccountTurnover {
  accountId: number;
  clientId: number;
  accountType: string;
  totalIncome: number;
  totalExpense: number;
  netFlow: number;
}

export interface TransactionTrend {
  date: string;
  dailyTotal: number;
  movingAvg: number;
  cumulativeTotal: number;
}

export interface SuspiciousTransaction {
  transactionId: number;
  clientId: number;
  amount: number;
  avgAmount: number;
  stddev: number;
  deviationFactor: number;
}

export interface BalancePoint {
  month: string;
  endBalance: number;
  monthlyIncome: number;
  monthlyExpense: number;
}

export type ReportType =
  | "branch-summary"
  | "top-clients"
  | "monthly-cohorts"
  | "inactive-clients"
  | "account-turnover"
  | "transaction-trends"
  | "suspicious-transactions"
  | "balance-history";

export const REPORT_LABELS: Record<ReportType, string> = {
  "branch-summary": "Branch Summary",
  "top-clients": "Top Clients",
  "monthly-cohorts": "Monthly Cohorts",
  "inactive-clients": "Inactive Clients",
  "account-turnover": "Account Turnover",
  "transaction-trends": "Transaction Trends",
  "suspicious-transactions": "Suspicious Transactions",
  "balance-history": "Balance History",
};
