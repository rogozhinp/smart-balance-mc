import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi } from "vitest";
import { Filters } from "../components/Filters/Filters";

describe("Filters", () => {
  it("renders min clients input for branch-summary", () => {
    render(<Filters report="branch-summary" onApply={vi.fn()} />);
    expect(screen.getByLabelText(/min clients/i)).toBeInTheDocument();
  });

  it("renders branchId and limit for top-clients", () => {
    render(<Filters report="top-clients" onApply={vi.fn()} />);
    expect(screen.getByLabelText(/branch id/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/limit/i)).toBeInTheDocument();
  });

  it("renders months input for monthly-cohorts", () => {
    render(<Filters report="monthly-cohorts" onApply={vi.fn()} />);
    expect(screen.getByLabelText(/months/i)).toBeInTheDocument();
  });

  it("renders days input for inactive-clients", () => {
    render(<Filters report="inactive-clients" onApply={vi.fn()} />);
    expect(screen.getByLabelText(/days inactive/i)).toBeInTheDocument();
  });

  it("renders month picker for account-turnover", () => {
    render(<Filters report="account-turnover" onApply={vi.fn()} />);
    expect(screen.getByLabelText(/month/i)).toBeInTheDocument();
  });

  it("renders accountId and window for transaction-trends", () => {
    render(<Filters report="transaction-trends" onApply={vi.fn()} />);
    expect(screen.getByLabelText(/account id/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/window/i)).toBeInTheDocument();
  });

  it("renders stddev input for suspicious-transactions", () => {
    render(<Filters report="suspicious-transactions" onApply={vi.fn()} />);
    expect(screen.getByLabelText(/stddev/i)).toBeInTheDocument();
  });

  it("renders accountId and year for balance-history", () => {
    render(<Filters report="balance-history" onApply={vi.fn()} />);
    expect(screen.getByLabelText(/account id/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/year/i)).toBeInTheDocument();
  });

  it("calls onApply with entered values", async () => {
    const onApply = vi.fn();
    render(<Filters report="branch-summary" onApply={onApply} />);
    await userEvent.type(screen.getByLabelText(/min clients/i), "5");
    await userEvent.click(screen.getByText("Load Report"));
    expect(onApply).toHaveBeenCalledWith(expect.objectContaining({ minClients: "5" }));
  });
});
