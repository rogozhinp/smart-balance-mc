import type { ReactNode } from "react";
import "./Layout.css";

export function Layout({ sidebar, children }: { sidebar: ReactNode; children: ReactNode }) {
  return (
    <div className="layout">
      {sidebar}
      <main className="layout-main">{children}</main>
    </div>
  );
}
