import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi, beforeEach } from "vitest";
import App from "../App";

describe("App", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it("renders the dashboard title", () => {
    render(<App />);
    expect(screen.getByText("Analytics Dashboard")).toBeInTheDocument();
  });

  it("renders sidebar with all reports", () => {
    render(<App />);
    expect(screen.getByText("Branch Summary")).toBeInTheDocument();
    expect(screen.getByText("Balance History")).toBeInTheDocument();
  });

  it("shows loading state when fetching", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(
      () => new Promise(() => {}),
    );
    render(<App />);
    await userEvent.click(screen.getByText("Load Report"));
    expect(screen.getByText("Loading...")).toBeInTheDocument();
  });

  it("shows error on fetch failure", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: false,
      status: 500,
      statusText: "Server Error",
    } as Response);
    render(<App />);
    await userEvent.click(screen.getByText("Load Report"));
    expect(await screen.findByText(/Report fetch failed/)).toBeInTheDocument();
  });

  it("shows data table on successful fetch", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () =>
        Promise.resolve({
          data: [{ branchId: 1, clientCount: 50, totalBalance: 10000, avgBalance: 200, transactionCount: 100 }],
          query: "SELECT",
          explain: "",
          executionTimeMs: 42,
          alternatives: [],
        }),
    } as Response);
    render(<App />);
    await userEvent.click(screen.getByText("Load Report"));
    expect(await screen.findByText("50")).toBeInTheDocument();
    expect(screen.getByText(/42ms/)).toBeInTheDocument();
  });

  it("switches reports and resets state", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () =>
        Promise.resolve({
          data: [{ branchId: 1, clientCount: 50, totalBalance: 10000, avgBalance: 200, transactionCount: 100 }],
          query: "SELECT",
          explain: "",
          executionTimeMs: 42,
          alternatives: [],
        }),
    } as Response);
    render(<App />);
    await userEvent.click(screen.getByText("Load Report"));
    await screen.findByText("50");

    await userEvent.click(screen.getByText("Top Clients"));
    expect(screen.queryByText("50")).not.toBeInTheDocument();
  });
});
