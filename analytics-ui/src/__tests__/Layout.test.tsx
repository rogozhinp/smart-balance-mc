import { render, screen } from "@testing-library/react";
import { describe, it, expect } from "vitest";
import { Layout } from "../components/Layout/Layout";

describe("Layout", () => {
  it("renders sidebar and children", () => {
    render(
      <Layout sidebar={<div>Sidebar Content</div>}>
        <div>Main Content</div>
      </Layout>,
    );
    expect(screen.getByText("Sidebar Content")).toBeInTheDocument();
    expect(screen.getByText("Main Content")).toBeInTheDocument();
  });
});
