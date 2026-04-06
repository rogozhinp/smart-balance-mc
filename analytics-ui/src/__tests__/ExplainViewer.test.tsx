import { render, screen } from "@testing-library/react";
import { describe, it, expect } from "vitest";
import { ExplainViewer } from "../components/ExplainViewer/ExplainViewer";
import type { ExplainNode } from "../api/explainService";

describe("ExplainViewer", () => {
  it("renders a simple node", () => {
    const node: ExplainNode = {
      nodeType: "Seq Scan",
      relation: "clients",
      cost: 125.5,
      rows: 1000,
    };
    render(<ExplainViewer node={node} />);
    expect(screen.getByText("Query Plan")).toBeTruthy();
    expect(screen.getByText(/Seq Scan/)).toBeTruthy();
    expect(screen.getByText(/clients/)).toBeTruthy();
  });

  it("renders nested children", () => {
    const node: ExplainNode = {
      nodeType: "Hash Join",
      cost: 500,
      rows: 2000,
      children: [
        { nodeType: "Seq Scan", relation: "accounts", cost: 100, rows: 500 },
        {
          nodeType: "Index Scan",
          relation: "clients",
          cost: 50,
          rows: 100,
        },
      ],
    };
    render(<ExplainViewer node={node} />);
    expect(screen.getByText(/Hash Join/)).toBeTruthy();
    expect(screen.getByText(/Seq Scan/)).toBeTruthy();
    expect(screen.getByText(/Index Scan/)).toBeTruthy();
  });

  it("shows actual time and buffers when present", () => {
    const node: ExplainNode = {
      nodeType: "Index Scan",
      cost: 10,
      rows: 1,
      actualTime: 0.05,
      buffers: "shared hit=3",
    };
    render(<ExplainViewer node={node} />);
    expect(screen.getByText(/0\.05ms/)).toBeTruthy();
    expect(screen.getByText(/shared hit=3/)).toBeTruthy();
  });
});
