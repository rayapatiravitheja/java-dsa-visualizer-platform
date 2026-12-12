import { useEffect, useRef, type ComponentType } from 'react';
import Editor, { type OnMount } from '@monaco-editor/react';
import { parseJavacErrors } from '@/features/sandbox/javacDiagnostics';
import { useTheme } from '@/shared/theme/themeContextValue';
import { Badge } from '@/shared/ui/Badge';

export interface MonacoJavaEditorProps {
  label?: string;
  value: string;
  onChange: (next: string) => void;
  compileError?: string | null;
  height?: string;
}

type MonacoInstance = Parameters<OnMount>[1];
type EditorInstance = Parameters<OnMount>[0];

export function MonacoJavaEditor({
  label = 'Java 21 Source Code',
  value,
  onChange,
  compileError,
  height = '380px',
}: MonacoJavaEditorProps) {
  const { resolvedTheme } = useTheme();
  const editorRef = useRef<EditorInstance | null>(null);
  const monacoRef = useRef<MonacoInstance | null>(null);
  const isTestEnv =
    import.meta.env.MODE === 'test' ||
    (typeof navigator !== 'undefined' && navigator.userAgent.toLowerCase().includes('jsdom'));

  const annotations = parseJavacErrors(compileError);

  useEffect(() => {
    const editor = editorRef.current;
    const monaco = monacoRef.current;
    if (!editor || !monaco) {
      return;
    }
    const model = editor.getModel();
    if (!model) {
      return;
    }
    monaco.editor.setModelMarkers(
      model,
      'javac',
      annotations.map((err) => ({
        startLineNumber: Math.max(1, err.line),
        startColumn: 1,
        endLineNumber: Math.max(1, err.line),
        endColumn: model.getLineMaxColumn(Math.min(Math.max(1, err.line), model.getLineCount())),
        message: err.message,
        severity: monaco.MarkerSeverity.Error,
      })),
    );
  }, [annotations]);

  const MonacoEditorComponent = Editor as unknown as ComponentType<{
    height: string;
    defaultLanguage: string;
    language: string;
    theme: string;
    value: string;
    onChange: (value: string | undefined) => void;
    onMount: OnMount;
    loading: React.ReactNode;
    options: Record<string, unknown>;
  }>;

  const fallbackTextarea = (
    <textarea
      aria-label={label}
      value={value}
      onChange={(e) => onChange(e.target.value)}
      spellCheck={false}
      style={{ height }}
      className="w-full resize-y rounded-b-lg bg-[var(--card)] p-3 font-mono text-xs leading-6 text-[var(--foreground)] focus-visible:outline-2 focus-visible:outline-[var(--primary)]"
    />
  );

  return (
    <div className="overflow-hidden rounded-lg border border-[var(--border)] bg-[var(--card)]">
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[var(--border)] bg-[var(--muted)] px-3 py-1.5 text-xs">
        <span className="font-mono font-medium text-[var(--muted-foreground)]">{label}</span>
        {annotations.length > 0 ? (
          <div className="flex flex-wrap gap-1.5">
            {annotations.slice(0, 3).map((err, idx) => (
              <Badge key={idx} variant="destructive">
                Line {err.line}: {err.message}
              </Badge>
            ))}
          </div>
        ) : null}
      </div>

      {isTestEnv ? (
        fallbackTextarea
      ) : (
        <MonacoEditorComponent
          height={height}
          defaultLanguage="java"
          language="java"
          theme={resolvedTheme === 'DARK' ? 'vs-dark' : 'light'}
          value={value}
          onChange={(next) => onChange(next ?? '')}
          onMount={(editor, monaco) => {
            editorRef.current = editor;
            monacoRef.current = monaco;
          }}
          loading={fallbackTextarea}
          options={{
            minimap: { enabled: false },
            fontSize: 13,
            lineNumbers: 'on',
            scrollBeyondLastLine: false,
            automaticLayout: true,
            tabSize: 4,
          }}
        />
      )}
    </div>
  );
}
