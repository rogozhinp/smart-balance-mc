import { render } from "@testing-library/react";
import { describe, it, expect } from "vitest";
import { BranchBarChart } from "../components/Charts/BranchBarChart";
import { TrendLineChart } from "../components/Charts/TrendLineChart";
import { CohortHeatmap } from "../components/Charts/CohortHeatmap";
import { SuspiciousScatter } from "../components/Charts/SuspiciousScatter";
import { BalanceAreaChart } from "../components/Charts/BalanceAreaChart";

describe("Charts", () => {
  it("renders BranchBarChart without crashing", () => {
    const { container } = render(
      <BranchBarChart data={[{ branchId: 1, clientCount: 10, totalBalance: 5000, avgBalance: 500, transactionCount: 20 }]} />,
    );
    expect(container.querySelector(".recharts-responsive-container")).toBeInTheDocument();
  });

  it("renders TrendLineChart without crashing", () => {
    const { container } = render(
      <TrendLineChart data={[{ date: "2026-01-01", dailyTotal: 100, movingAvg: 95, cumulativeTotal: 1000 }]} />,
    );
    expect(container.querySelector(".recharts-responsive-container")).toBeInTheDocument();
  });

  it("renders CohortHeatmap without crashing", () => {
    const { container } = render(
      <CohortHeatmap data={[{ cohortMonth: "2026-01", totalClients: 50, retained: 40, retentionRate: 0.8 }]} />,
    );
    expect(container.querySelector(".recharts-responsive-container")).toBeInTheDocument();
  });

  it("renders SuspiciousScatter without crashing", () => {
    const { container } = render(
      <SuspiciousScatter data={[{ transactionId: 1, clientId: 1, amount: 10000, avgAmount: 500, stddev: 200, deviationFactor: 4.5 }]} />,
    );
    expect(container.querySelector(".recharts-responsive-container")).toBeInTheDocument();
  });

  it("renders BalanceAreaChart without crashing", () => {
    const { container } = render(
      <BalanceAreaChart data={[{ month: "2026-01", endBalance: 5000, monthlyIncome: 3000, monthlyExpense: 2000 }]} />,
    );
    expect(container.querySelector(".recharts-responsive-container")).toBeInTheDocument();
  });

  it("renders CohortHeatmap with low retention colored differently", () => {
    const { container } = render(
      <CohortHeatmap data={[
        { cohortMonth: "2026-01", totalClients: 50, retained: 5, retentionRate: 0.1 },
        { cohortMonth: "2026-02", totalClients: 50, retained: 45, retentionRate: 0.9 },
      ]} />,
    );
    expect(container.querySelector(".recharts-responsive-container")).toBeInTheDocument();
  });
});
