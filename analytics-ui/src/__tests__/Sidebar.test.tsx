import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi } from "vitest";
import { Sidebar } from "../components/Sidebar/Sidebar";
import { REPORT_LABELS, type ReportType } from "../types/reports";

describe("Sidebar", () => {
  it("renders all 8 report items", () => {
    render(<Sidebar selected="branch-summary" onSelect={vi.fn()} />);
    Object.values(REPORT_LABELS).forEach((label) => {
      expect(screen.getByText(label)).toBeInTheDocument();
    });
  });

  it("marks selected item as active", () => {
    render(<Sidebar selected="top-clients" onSelect={vi.fn()} />);
    expect(screen.getByText("Top Clients")).toHaveClass("active");
    expect(screen.getByText("Branch Summary")).not.toHaveClass("active");
  });

  it("calls onSelect when clicking an item", async () => {
    const onSelect = vi.fn();
    render(<Sidebar selected="branch-summary" onSelect={onSelect} />);
    await userEvent.click(screen.getByText("Inactive Clients"));
    expect(onSelect).toHaveBeenCalledWith("inactive-clients" satisfies ReportType);
  });

  it("sets aria-current on selected item", () => {
    render(<Sidebar selected="monthly-cohorts" onSelect={vi.fn()} />);
    expect(screen.getByText("Monthly Cohorts")).toHaveAttribute("aria-current", "page");
    expect(screen.getByText("Branch Summary")).not.toHaveAttribute("aria-current");
  });
});
