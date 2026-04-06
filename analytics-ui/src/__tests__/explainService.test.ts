import { describe, it, expect } from "vitest";
import { parseExplainText } from "../api/explainService";

describe("parseExplainText", () => {
  it("parses a simple seq scan", () => {
    const text = "Seq Scan on clients  (cost=0.00..125.50 rows=1000 width=64)";
    const node = parseExplainText(text);
    expect(node.nodeType).toBe("Seq Scan");
    expect(node.cost).toBeCloseTo(125.5);
    expect(node.rows).toBe(1000);
  });

  it("returns unknown for empty input", () => {
    const node = parseExplainText("");
    expect(node.nodeType).toBe("Unknown");
  });

  it("parses nested nodes", () => {
    const text = `Hash Join  (cost=0.00..500.00 rows=2000 width=128)
  ->  Seq Scan on accounts  (cost=0.00..100.00 rows=500 width=64)
  ->  Index Scan on clients  (cost=0.00..50.00 rows=100 width=64)`;
    const node = parseExplainText(text);
    expect(node.nodeType).toBe("Hash Join");
    expect(node.children).toHaveLength(2);
    expect(node.children![0].nodeType).toContain("Seq Scan");
    expect(node.children![1].nodeType).toContain("Index Scan");
  });
});
