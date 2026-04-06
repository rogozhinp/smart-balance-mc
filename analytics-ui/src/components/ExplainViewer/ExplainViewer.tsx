import type { ExplainNode } from "../../api/explainService";
import "./ExplainViewer.css";

interface ExplainViewerProps {
  node: ExplainNode;
}

function nodeClass(nodeType: string): string {
  const lower = nodeType.toLowerCase();
  if (lower.includes("seq scan")) return "seq-scan";
  if (lower.includes("index")) return "index-scan";
  if (lower.includes("hash join") || lower.includes("hash")) return "hash-join";
  if (lower.includes("nested loop")) return "nested-loop";
  if (lower.includes("sort")) return "sort";
  if (lower.includes("aggregate") || lower.includes("group")) return "aggregate";
  return "";
}

function ExplainNodeView({ node }: { node: ExplainNode }) {
  const cls = nodeClass(node.nodeType);

  return (
    <div className={`explain-node ${cls}`}>
      <div className="node-header">
        {node.nodeType}
        {node.relation && <span> on {node.relation}</span>}
      </div>
      <div className="node-details">
        cost: {node.cost.toFixed(2)} | rows: {node.rows}
        {node.actualTime != null && ` | time: ${node.actualTime.toFixed(2)}ms`}
        {node.buffers && ` | buffers: ${node.buffers}`}
      </div>
      {node.children && (
        <div className="node-children">
          {node.children.map((child, i) => (
            <ExplainNodeView key={i} node={child} />
          ))}
        </div>
      )}
    </div>
  );
}

export function ExplainViewer({ node }: ExplainViewerProps) {
  return (
    <div className="explain-viewer">
      <h3>Query Plan</h3>
      <div className="explain-tree">
        <ExplainNodeView node={node} />
      </div>
    </div>
  );
}
