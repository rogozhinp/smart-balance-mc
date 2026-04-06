export interface ExplainNode {
  nodeType: string;
  relation?: string;
  cost: number;
  actualTime?: number;
  rows: number;
  buffers?: string;
  children?: ExplainNode[];
}

export interface ExplainResponse {
  plan: ExplainNode;
  executionTimeMs: number;
  rawExplain: string;
}

export async function runExplain(sql: string): Promise<ExplainResponse> {
  const res = await fetch("/reports/explain", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ query: sql }),
  });
  if (!res.ok) {
    throw new Error(`EXPLAIN failed: ${res.status} ${res.statusText}`);
  }
  return res.json() as Promise<ExplainResponse>;
}

export function parseExplainText(text: string): ExplainNode {
  const lines = text.split("\n").filter((l) => l.trim());
  if (lines.length === 0) {
    return { nodeType: "Unknown", cost: 0, rows: 0 };
  }
  return parseNode(lines, 0).node;
}

function parseNode(
  lines: string[],
  index: number,
): { node: ExplainNode; nextIndex: number } {
  const line = lines[index] || "";
  const match = line.match(
    /(?:->)?\s*(.+?)(?:\s+on\s+(\S+))?\s+\(cost=[\d.]+\.\.([\d.]+)\s+rows=(\d+)/i,
  );

  const parts = line.trim().split("(");
  const fallbackType = (parts[0] ?? "").replace("->", "").trim() || "Node";
  const node: ExplainNode = {
    nodeType: match ? (match[1]?.trim() || fallbackType) : fallbackType,
    relation: match?.[2],
    cost: match ? parseFloat(match[3] || "0") : 0,
    rows: match ? parseInt(match[4] || "0") : 0,
    children: [],
  };

  const children = node.children as ExplainNode[];
  const currentIndent = line.search(/\S/);
  let i = index + 1;
  while (i < lines.length) {
    const nextLine = lines[i] as string;
    const nextIndent = nextLine.search(/\S/);
    if (nextIndent <= currentIndent) break;
    if (nextLine.includes("->") || nextLine.match(/^\s+\w+\s+\w*Scan/)) {
      const child = parseNode(lines, i);
      children.push(child.node);
      i = child.nextIndex;
    } else {
      const timeMatch = nextLine.match(/actual time=([\d.]+)/);
      if (timeMatch?.[1]) node.actualTime = parseFloat(timeMatch[1]);
      const bufMatch = nextLine.match(/Buffers:\s*(.*)/);
      if (bufMatch?.[1]) node.buffers = bufMatch[1].trim();
      i++;
    }
  }

  if (children.length === 0) delete node.children;
  return { node, nextIndex: i };
}
