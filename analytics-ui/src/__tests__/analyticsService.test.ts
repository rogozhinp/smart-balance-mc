import { describe, it, expect, vi, beforeEach } from "vitest";
import { fetchReport } from "../api/analyticsService";

describe("analyticsService", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it("fetches report and returns JSON", async () => {
    const mockResponse = { data: [{ branchId: 1 }], query: "SELECT", explain: "", executionTimeMs: 10, alternatives: [] };
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(mockResponse),
    } as Response);

    const result = await fetchReport("branch-summary");
    expect(result.data).toHaveLength(1);
    expect(globalThis.fetch).toHaveBeenCalledWith(expect.stringContaining("/reports/branch-summary"));
  });

  it("passes query params", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve({ data: [], query: "", explain: "", executionTimeMs: 0, alternatives: [] }),
    } as Response);

    await fetchReport("top-clients", { branchId: "5", limit: "20" });
    const url = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls[0]?.[0] as string;
    expect(url).toContain("branchId=5");
    expect(url).toContain("limit=20");
  });

  it("skips empty params", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve({ data: [], query: "", explain: "", executionTimeMs: 0, alternatives: [] }),
    } as Response);

    await fetchReport("branch-summary", { minClients: "" });
    const url = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls[0]?.[0] as string;
    expect(url).not.toContain("minClients");
  });

  it("throws on non-OK response", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: false,
      status: 500,
      statusText: "Internal Server Error",
    } as Response);

    await expect(fetchReport("branch-summary")).rejects.toThrow("Report fetch failed: 500");
  });
});
