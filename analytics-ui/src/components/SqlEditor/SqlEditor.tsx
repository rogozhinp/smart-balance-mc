import { useRef, useEffect, useCallback, useState } from "react";
import { EditorState } from "@codemirror/state";
import { EditorView, keymap } from "@codemirror/view";
import { sql, PostgreSQL } from "@codemirror/lang-sql";
import { oneDark } from "@codemirror/theme-one-dark";
import { defaultKeymap } from "@codemirror/commands";
import { ExplainViewer } from "../ExplainViewer/ExplainViewer";
import {
  runExplain,
  parseExplainText,
  type ExplainNode,
} from "../../api/explainService";
import "./SqlEditor.css";

interface SqlEditorProps {
  initialSql?: string;
}

function CodeMirrorEditor({
  value,
  onChange,
}: {
  value: string;
  onChange: (v: string) => void;
}) {
  const ref = useRef<HTMLDivElement>(null);
  const viewRef = useRef<EditorView>();

  useEffect(() => {
    if (!ref.current) return;

    const state = EditorState.create({
      doc: value,
      extensions: [
        keymap.of(defaultKeymap),
        sql({ dialect: PostgreSQL }),
        oneDark,
        EditorView.updateListener.of((update) => {
          if (update.docChanged) {
            onChange(update.state.doc.toString());
          }
        }),
      ],
    });

    const view = new EditorView({ state, parent: ref.current });
    viewRef.current = view;

    return () => view.destroy();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return <div ref={ref} className="editor-wrapper" />;
}

type ExplainState =
  | { status: "idle" }
  | { status: "loading" }
  | { status: "error"; message: string }
  | { status: "done"; node: ExplainNode; timeMs: number };

export function SqlEditor({ initialSql = "" }: SqlEditorProps) {
  const [sqlText, setSqlText] = useState(initialSql);
  const [compareSql, setCompareSql] = useState("");
  const [compareMode, setCompareMode] = useState(false);
  const [result, setResult] = useState<ExplainState>({ status: "idle" });
  const [compareResult, setCompareResult] = useState<ExplainState>({
    status: "idle",
  });

  const handleRun = useCallback(async () => {
    if (!sqlText.trim()) return;
    setResult({ status: "loading" });
    try {
      const res = await runExplain(sqlText);
      setResult({
        status: "done",
        node: res.plan ?? parseExplainText(res.rawExplain),
        timeMs: res.executionTimeMs,
      });
    } catch (e) {
      setResult({
        status: "error",
        message: e instanceof Error ? e.message : "Unknown error",
      });
    }
  }, [sqlText]);

  const handleRunCompare = useCallback(async () => {
    if (!compareSql.trim()) return;
    setCompareResult({ status: "loading" });
    try {
      const res = await runExplain(compareSql);
      setCompareResult({
        status: "done",
        node: res.plan ?? parseExplainText(res.rawExplain),
        timeMs: res.executionTimeMs,
      });
    } catch (e) {
      setCompareResult({
        status: "error",
        message: e instanceof Error ? e.message : "Unknown error",
      });
    }
  }, [compareSql]);

  if (compareMode) {
    return (
      <div className="sql-editor-panel">
        <h3>SQL Compare</h3>
        <div className="editor-actions">
          <button className="btn-compare" onClick={() => setCompareMode(false)}>
            Exit Compare
          </button>
        </div>
        <div className="compare-layout">
          <div className="compare-side">
            <h4>Query A</h4>
            <CodeMirrorEditor value={sqlText} onChange={setSqlText} />
            <div className="editor-actions">
              <button
                className="btn-run"
                onClick={handleRun}
                disabled={result.status === "loading"}
              >
                Run A
              </button>
            </div>
            {result.status === "done" && (
              <>
                <div className="node-details">
                  Execution: {result.timeMs}ms
                </div>
                <ExplainViewer node={result.node} />
              </>
            )}
            {result.status === "error" && (
              <div className="status-msg error">{result.message}</div>
            )}
          </div>
          <div className="compare-side">
            <h4>Query B</h4>
            <CodeMirrorEditor value={compareSql} onChange={setCompareSql} />
            <div className="editor-actions">
              <button
                className="btn-run"
                onClick={handleRunCompare}
                disabled={compareResult.status === "loading"}
              >
                Run B
              </button>
            </div>
            {compareResult.status === "done" && (
              <>
                <div className="node-details">
                  Execution: {compareResult.timeMs}ms
                </div>
                <ExplainViewer node={compareResult.node} />
              </>
            )}
            {compareResult.status === "error" && (
              <div className="status-msg error">{compareResult.message}</div>
            )}
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="sql-editor-panel">
      <h3>SQL Editor</h3>
      <CodeMirrorEditor value={sqlText} onChange={setSqlText} />
      <div className="editor-actions">
        <button
          className="btn-run"
          onClick={handleRun}
          disabled={!sqlText.trim() || result.status === "loading"}
        >
          {result.status === "loading" ? "Running..." : "Run EXPLAIN"}
        </button>
        <button className="btn-compare" onClick={() => setCompareMode(true)}>
          Compare
        </button>
      </div>
      {result.status === "error" && (
        <div className="status-msg error">{result.message}</div>
      )}
      {result.status === "done" && (
        <>
          <div className="node-details">Execution: {result.timeMs}ms</div>
          <ExplainViewer node={result.node} />
        </>
      )}
    </div>
  );
}
