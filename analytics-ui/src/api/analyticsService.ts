import type { ReportResponse, ReportType } from "../types/reports";

const BASE_URL = "/reports";

export async function fetchReport<T>(
  report: ReportType,
  params?: Record<string, string>,
): Promise<ReportResponse<T>> {
  const url = new URL(`${BASE_URL}/${report}`, window.location.origin);
  if (params) {
    Object.entries(params).forEach(([k, v]) => {
      if (v) url.searchParams.set(k, v);
    });
  }
  const res = await fetch(url.toString());
  if (!res.ok) {
    throw new Error(`Report fetch failed: ${res.status} ${res.statusText}`);
  }
  return res.json() as Promise<ReportResponse<T>>;
}
