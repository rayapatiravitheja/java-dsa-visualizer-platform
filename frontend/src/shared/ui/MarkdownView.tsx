import type { ReactNode } from 'react';

function renderInline(text: string): ReactNode[] {
  const parts = text.split(/(`[^`]+`|\*\*[^*]+\*\*)/g);
  return parts.map((part, idx) => {
    if (part.startsWith('`') && part.endsWith('`') && part.length >= 2) {
      return (
        <code
          key={idx}
          className="rounded bg-[var(--muted)] px-1.5 py-0.5 font-mono text-xs text-[var(--foreground)]"
        >
          {part.slice(1, -1)}
        </code>
      );
    }
    if (part.startsWith('**') && part.endsWith('**') && part.length >= 4) {
      return (
        <strong key={idx} className="font-semibold">
          {part.slice(2, -2)}
        </strong>
      );
    }
    return <span key={idx}>{part}</span>;
  });
}

export function MarkdownView({ content }: { content: string }) {
  const lines = content.split(/\r?\n/);
  const blocks: ReactNode[] = [];
  let idx = 0;

  while (idx < lines.length) {
    const raw = lines[idx];
    const line = raw.trim();

    if (!line) {
      idx += 1;
      continue;
    }

    if (line.startsWith('```')) {
      const codeLines: string[] = [];
      idx += 1;
      while (idx < lines.length && !lines[idx].trim().startsWith('```')) {
        codeLines.push(lines[idx]);
        idx += 1;
      }
      idx += 1;
      blocks.push(
        <pre
          key={`code-${idx}`}
          className="overflow-x-auto rounded-md border border-[var(--border)] bg-[var(--muted)] p-3 font-mono text-xs leading-relaxed"
        >
          <code>{codeLines.join('\n')}</code>
        </pre>,
      );
      continue;
    }

    if (line.startsWith('### ')) {
      blocks.push(
        <h4 key={`h4-${idx}`} className="pt-2 text-base font-semibold">
          {renderInline(line.slice(4))}
        </h4>,
      );
      idx += 1;
      continue;
    }
    if (line.startsWith('## ')) {
      blocks.push(
        <h3 key={`h3-${idx}`} className="pt-2 text-lg font-semibold">
          {renderInline(line.slice(3))}
        </h3>,
      );
      idx += 1;
      continue;
    }
    if (line.startsWith('# ')) {
      blocks.push(
        <h2 key={`h2-${idx}`} className="pt-1 text-xl font-bold">
          {renderInline(line.slice(2))}
        </h2>,
      );
      idx += 1;
      continue;
    }

    if (line.startsWith('- ') || line.startsWith('* ')) {
      const items: string[] = [];
      while (
        idx < lines.length &&
        (lines[idx].trim().startsWith('- ') || lines[idx].trim().startsWith('* '))
      ) {
        items.push(lines[idx].trim().slice(2));
        idx += 1;
      }
      blocks.push(
        <ul key={`ul-${idx}`} className="list-disc space-y-1 pl-5 text-sm leading-relaxed">
          {items.map((item, itemIdx) => (
            <li key={itemIdx}>{renderInline(item)}</li>
          ))}
        </ul>,
      );
      continue;
    }

    blocks.push(
      <p key={`p-${idx}`} className="text-sm leading-relaxed text-[var(--foreground)]">
        {renderInline(line)}
      </p>,
    );
    idx += 1;
  }

  return <div className="space-y-3">{blocks}</div>;
}
