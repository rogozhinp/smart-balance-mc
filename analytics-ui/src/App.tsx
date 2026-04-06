import { useState, useCallback } from "react";
import { Layout } from "./components/Layout/Layout";
import { Sidebar } from "./components/Sidebar/Sidebar";
import { Filters } from "./components/Filters/Filters";
import { ReportTable } from "./components/ReportTable/ReportTable";
import {
  branchSummaryColumns, topClientColumns, cohortColumns,
  inactiveClientColumns, accountTurnoverColumns, transactionTrendColumns,
  suspiciousColumns, balanceHistoryColumns,
} from "./components/ReportTable/columns";
import { BranchBarChart } from "./components/Charts/BranchBarChart";
import { TrendLineChart } from "./components/Charts/TrendLineChart";
import { CohortHeatmap } from "./components/Charts/CohortHeatmap";
import { SuspiciousScatter } from "./components/Charts/SuspiciousScatter";
import { BalanceAreaChart } from "./components/Charts/BalanceAreaChart";
import { SqlEditor } from "./components/SqlEditor/SqlEditor";
import { fetchReport } from "./api/analyticsService";
import type { ReportType, ReportResponse } from "./types/reports";
import "./App.css";

type State =
  | { status: "idle" }
  | { status: "loading" }
  | { status: "error"; message: string }
  | { status: "loaded"; report: ReportType; response: ReportResponse<unknown> };

export default function App() {
  const [selected, setSelected] = useState<ReportType>("branch-summary");
  const [state, setState] = useState<State>({ status: "idle" });

  const handleApply = useCallback(
    async (params: Record<string, string>) => {
      setState({ status: "loading" });
      try {
        const response = await fetchReport(selected, params);
        setState({ status: "loaded", report: selected, response });
      } catch (e) {
        setState({ status: "error", message: e instanceof Error ? e.message : "Unknown error" });
      }
    },
    [selected],
  );

  const handleSelect = useCallback((rt: ReportType) => {
    setSelected(rt);
    setState({ status: "idle" });
  }, []);

  return (
    <Layout sidebar={<Sidebar selected={selected} onSelect={handleSelect} />}>
      <h1 className="page-title">Analytics Dashboard</h1>
      <Filters report={selected} onApply={handleApply} />

      {state.status === "loading" && <div className="status-msg">Loading...</div>}
      {state.status === "error" && <div className="status-msg error">{state.message}</div>}

      {state.status === "loaded" && (
        <>
          <div className="meta-bar">
            <span>Rows: {state.response.data.length}</span>
            <span>Execution: {state.response.executionTimeMs}ms</span>
          </div>

          {state.report === "branch-summary" && (
            <>
              <BranchBarChart data={state.response.data as never[]} />
              <ReportTable data={state.response.data as never[]} columns={branchSummaryColumns} />
            </>
          )}
          {state.report === "top-clients" && (
            <ReportTable data={state.response.data as never[]} columns={topClientColumns} />
          )}
          {state.report === "monthly-cohorts" && (
            <>
              <CohortHeatmap data={state.response.data as never[]} />
              <ReportTable data={state.response.data as never[]} columns={cohortColumns} />
            </>
          )}
          {state.report === "inactive-clients" && (
            <ReportTable data={state.response.data as never[]} columns={inactiveClientColumns} />
          )}
          {state.report === "account-turnover" && (
            <ReportTable data={state.response.data as never[]} columns={accountTurnoverColumns} />
          )}
          {state.report === "transaction-trends" && (
            <>
              <TrendLineChart data={state.response.data as never[]} />
              <ReportTable data={state.response.data as never[]} columns={transactionTrendColumns} />
            </>
          )}
          {state.report === "suspicious-transactions" && (
            <>
              <SuspiciousScatter data={state.response.data as never[]} />
              <ReportTable data={state.response.data as never[]} columns={suspiciousColumns} />
            </>
          )}
          {state.report === "balance-history" && (
            <>
              <BalanceAreaChart data={state.response.data as never[]} />
              <ReportTable data={state.response.data as never[]} columns={balanceHistoryColumns} />
            </>
          )}
          <SqlEditor initialSql={state.response.query} />
        </>
      )}

      {state.status === "idle" && <SqlEditor />}
    </Layout>
  );
}
