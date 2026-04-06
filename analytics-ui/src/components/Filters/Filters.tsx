import { useState } from "react";
import type { ReportType } from "../../types/reports";
import "./Filters.css";

interface FiltersProps {
  report: ReportType;
  onApply: (params: Record<string, string>) => void;
}

export function Filters({ report, onApply }: FiltersProps) {
  const [values, setValues] = useState<Record<string, string>>({});

  const set = (key: string, val: string) =>
    setValues((prev) => ({ ...prev, [key]: val }));

  const handleApply = () => onApply(values);

  return (
    <div className="filters" role="search">
      {report === "branch-summary" && (
        <label>
          Min clients
          <input
            type="number"
            value={values["minClients"] ?? ""}
            onChange={(e) => set("minClients", e.target.value)}
          />
        </label>
      )}
      {report === "top-clients" && (
        <>
          <label>
            Branch ID
            <input
              type="number"
              value={values["branchId"] ?? ""}
              onChange={(e) => set("branchId", e.target.value)}
            />
          </label>
          <label>
            Limit
            <input
              type="number"
              value={values["limit"] ?? "10"}
              onChange={(e) => set("limit", e.target.value)}
            />
          </label>
        </>
      )}
      {report === "monthly-cohorts" && (
        <label>
          Months
          <input
            type="number"
            value={values["months"] ?? "12"}
            onChange={(e) => set("months", e.target.value)}
          />
        </label>
      )}
      {report === "inactive-clients" && (
        <label>
          Days inactive
          <input
            type="number"
            value={values["days"] ?? "90"}
            onChange={(e) => set("days", e.target.value)}
          />
        </label>
      )}
      {report === "account-turnover" && (
        <label>
          Month (YYYY-MM)
          <input
            type="month"
            value={values["month"] ?? ""}
            onChange={(e) => set("month", e.target.value)}
          />
        </label>
      )}
      {report === "transaction-trends" && (
        <>
          <label>
            Account ID
            <input
              type="number"
              value={values["accountId"] ?? "1"}
              onChange={(e) => set("accountId", e.target.value)}
            />
          </label>
          <label>
            Window (days)
            <input
              type="number"
              value={values["windowDays"] ?? "30"}
              onChange={(e) => set("windowDays", e.target.value)}
            />
          </label>
        </>
      )}
      {report === "suspicious-transactions" && (
        <label>
          Stddev threshold
          <input
            type="number"
            step="0.5"
            value={values["stddevThreshold"] ?? "3"}
            onChange={(e) => set("stddevThreshold", e.target.value)}
          />
        </label>
      )}
      {report === "balance-history" && (
        <>
          <label>
            Account ID
            <input
              type="number"
              value={values["account_id"] ?? "1"}
              onChange={(e) => set("account_id", e.target.value)}
            />
          </label>
          <label>
            Year
            <input
              type="number"
              value={values["year"] ?? new Date().getFullYear().toString()}
              onChange={(e) => set("year", e.target.value)}
            />
          </label>
        </>
      )}
      <button className="filters-apply" onClick={handleApply}>
        Load Report
      </button>
    </div>
  );
}
