import { describe, it, expect } from "vitest";
import {
  branchSummaryColumns, topClientColumns, cohortColumns,
  inactiveClientColumns, accountTurnoverColumns, transactionTrendColumns,
  suspiciousColumns, balanceHistoryColumns,
} from "../components/ReportTable/columns";

describe("Column definitions", () => {
  it("branchSummaryColumns has 5 columns", () => {
    expect(branchSummaryColumns).toHaveLength(5);
  });

  it("topClientColumns has 5 columns", () => {
    expect(topClientColumns).toHaveLength(5);
  });

  it("cohortColumns has 4 columns", () => {
    expect(cohortColumns).toHaveLength(4);
  });

  it("inactiveClientColumns has 4 columns", () => {
    expect(inactiveClientColumns).toHaveLength(4);
  });

  it("accountTurnoverColumns has 6 columns", () => {
    expect(accountTurnoverColumns).toHaveLength(6);
  });

  it("transactionTrendColumns has 4 columns", () => {
    expect(transactionTrendColumns).toHaveLength(4);
  });

  it("suspiciousColumns has 5 columns", () => {
    expect(suspiciousColumns).toHaveLength(5);
  });

  it("balanceHistoryColumns has 4 columns", () => {
    expect(balanceHistoryColumns).toHaveLength(4);
  });
});
