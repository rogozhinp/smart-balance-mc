import { REPORT_LABELS, type ReportType } from "../../types/reports";
import "./Sidebar.css";

interface SidebarProps {
  selected: ReportType;
  onSelect: (report: ReportType) => void;
}

const REPORT_TYPES = Object.keys(REPORT_LABELS) as ReportType[];

export function Sidebar({ selected, onSelect }: SidebarProps) {
  return (
    <nav className="sidebar" role="navigation" aria-label="Report navigation">
      <h2 className="sidebar-title">Reports</h2>
      <ul className="sidebar-list">
        {REPORT_TYPES.map((rt) => (
          <li key={rt}>
            <button
              className={`sidebar-item ${rt === selected ? "active" : ""}`}
              onClick={() => onSelect(rt)}
              aria-current={rt === selected ? "page" : undefined}
            >
              {REPORT_LABELS[rt]}
            </button>
          </li>
        ))}
      </ul>
    </nav>
  );
}
