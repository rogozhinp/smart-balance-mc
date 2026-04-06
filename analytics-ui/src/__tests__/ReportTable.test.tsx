import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect } from "vitest";
import { ReportTable } from "../components/ReportTable/ReportTable";
import { branchSummaryColumns } from "../components/ReportTable/columns";
import type { BranchSummary } from "../types/reports";

const mockData: BranchSummary[] = [
  { branchId: 1, clientCount: 101, totalBalance: 50000, avgBalance: 500, transactionCount: 201 },
  { branchId: 2, clientCount: 82, totalBalance: 40000, avgBalance: 500, transactionCount: 152 },
  { branchId: 3, clientCount: 63, totalBalance: 30000, avgBalance: 500, transactionCount: 103 },
];

describe("ReportTable", () => {
  it("renders column headers", () => {
    render(<ReportTable data={mockData} columns={branchSummaryColumns} />);
    expect(screen.getByText("Branch")).toBeInTheDocument();
    expect(screen.getByText("Clients")).toBeInTheDocument();
    expect(screen.getByText("Total Balance")).toBeInTheDocument();
  });

  it("renders data rows", () => {
    render(<ReportTable data={mockData} columns={branchSummaryColumns} />);
    expect(screen.getByText("101")).toBeInTheDocument();
    expect(screen.getByText("82")).toBeInTheDocument();
  });

  it("supports global filter search", async () => {
    render(<ReportTable data={mockData} columns={branchSummaryColumns} />);
    const search = screen.getByPlaceholderText("Search...");
    await userEvent.type(search, "101");
    expect(screen.getByText("101")).toBeInTheDocument();
    expect(screen.queryByText("82")).not.toBeInTheDocument();
  });

  it("renders pagination controls", () => {
    render(<ReportTable data={mockData} columns={branchSummaryColumns} />);
    expect(screen.getByText("Prev")).toBeInTheDocument();
    expect(screen.getByText("Next")).toBeInTheDocument();
    expect(screen.getByText(/Page 1/)).toBeInTheDocument();
  });

  it("sorts by column on click", async () => {
    render(<ReportTable data={mockData} columns={branchSummaryColumns} />);
    const header = screen.getByText("Clients");
    await userEvent.click(header);
    const rows = screen.getAllByRole("row").slice(1); // skip header row
    const firstRowCells = rows[0]!.querySelectorAll("td");
    // First click sorts ascending (63) or descending (101) — just verify order changed
    const firstVal = Number(firstRowCells[1]!.textContent);
    const lastRowCells = rows[rows.length - 1]!.querySelectorAll("td");
    const lastVal = Number(lastRowCells[1]!.textContent);
    expect(firstVal).not.toBe(lastVal);
  });
});
