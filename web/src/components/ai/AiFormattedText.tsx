import { Fragment, type ReactNode } from 'react';

interface AiFormattedTextProps {
  text: string;
  className?: string;
}

/**
 * Renders AI markdown-like replies safely using pure React JSX elements.
 * Mirrors Android `AiFormattedText.kt` (headings, bullets, numbered lists,
 * fenced code blocks, bold `**text**`, and inline `` `code` ``).
 *
 * Security: NEVER uses `dangerouslySetInnerHTML` or `innerHTML`.
 */
function renderInline(line: string, keyPrefix: string): ReactNode[] {
  const nodes: ReactNode[] = [];
  // Matches **bold** or `inline code` without backtracking hazards
  const pattern = /(\*\*[^*]+\*\*|`[^`]+`)/g;
  let lastIndex = 0;
  let match: RegExpExecArray | null;
  let tokenIdx = 0;

  while ((match = pattern.exec(line)) !== null) {
    if (match.index > lastIndex) {
      nodes.push(
        <Fragment key={`${keyPrefix}-t-${tokenIdx++}`}>
          {line.slice(lastIndex, match.index)}
        </Fragment>
      );
    }
    const token = match[0];
    if (token.startsWith('**') && token.endsWith('**') && token.length > 4) {
      nodes.push(
        <strong key={`${keyPrefix}-b-${tokenIdx++}`}>{token.slice(2, -2)}</strong>
      );
    } else if (token.startsWith('`') && token.endsWith('`') && token.length > 2) {
      nodes.push(
        <code key={`${keyPrefix}-c-${tokenIdx++}`} className="ai-inline-code">
          {token.slice(1, -1)}
        </code>
      );
    } else {
      nodes.push(
        <Fragment key={`${keyPrefix}-r-${tokenIdx++}`}>{token}</Fragment>
      );
    }
    lastIndex = pattern.lastIndex;
  }

  if (lastIndex < line.length) {
    nodes.push(
      <Fragment key={`${keyPrefix}-end`}>{line.slice(lastIndex)}</Fragment>
    );
  }
  return nodes;
}

export function AiFormattedText({ text, className }: AiFormattedTextProps) {
  const blocks: ReactNode[] = [];
  const lines = text.replace(/\r\n/g, '\n').split('\n');
  let i = 0;
  let blockKey = 0;

  while (i < lines.length) {
    const rawLine = lines[i];
    const trimmed = rawLine.trim();

    // Fenced code block
    if (trimmed.startsWith('```')) {
      const codeLines: string[] = [];
      i++;
      while (i < lines.length && !lines[i].trim().startsWith('```')) {
        codeLines.push(lines[i]);
        i++;
      }
      if (i < lines.length) i++; // consume closing ```
      blocks.push(
        <pre key={`blk-${blockKey++}`} className="ai-code-block">
          <code>{codeLines.join('\n')}</code>
        </pre>
      );
      continue;
    }

    // Blank line spacing
    if (!trimmed) {
      i++;
      continue;
    }

    // Heading (#, ##, ###)
    const headingMatch = trimmed.match(/^(#{1,3})\s+(.+)$/);
    if (headingMatch) {
      const level = headingMatch[1].length;
      const content = renderInline(headingMatch[2], `h-${blockKey}`);
      blocks.push(
        <p
          key={`blk-${blockKey++}`}
          className={level === 1 ? 'ai-heading-1' : 'ai-heading-2'}
        >
          {content}
        </p>
      );
      i++;
      continue;
    }

    // Bullet list group (-, *, •)
    if (/^[-*•]\s+/.test(trimmed)) {
      const items: ReactNode[] = [];
      while (i < lines.length && /^[-*•]\s+/.test(lines[i].trim())) {
        const itemText = lines[i].trim().replace(/^[-*•]\s+/, '');
        items.push(
          <li key={`li-${blockKey}-${items.length}`}>
            {renderInline(itemText, `li-${blockKey}-${items.length}`)}
          </li>
        );
        i++;
      }
      blocks.push(
        <ul key={`blk-${blockKey++}`} className="ai-list">
          {items}
        </ul>
      );
      continue;
    }

    // Numbered list group (1. , 2. )
    if (/^\d+\.\s+/.test(trimmed)) {
      const items: ReactNode[] = [];
      while (i < lines.length && /^\d+\.\s+/.test(lines[i].trim())) {
        const itemText = lines[i].trim().replace(/^\d+\.\s+/, '');
        items.push(
          <li key={`ol-${blockKey}-${items.length}`}>
            {renderInline(itemText, `ol-${blockKey}-${items.length}`)}
          </li>
        );
        i++;
      }
      blocks.push(
        <ol key={`blk-${blockKey++}`} className="ai-list ai-list-ordered">
          {items}
        </ol>
      );
      continue;
    }

    // Regular paragraph (combine consecutive plain lines with line breaks)
    const paraLines: string[] = [rawLine];
    i++;
    while (i < lines.length) {
      const nextTrimmed = lines[i].trim();
      if (
        !nextTrimmed ||
        nextTrimmed.startsWith('```') ||
        /^#{1,3}\s+/.test(nextTrimmed) ||
        /^[-*•]\s+/.test(nextTrimmed) ||
        /^\d+\.\s+/.test(nextTrimmed)
      ) {
        break;
      }
      paraLines.push(lines[i]);
      i++;
    }

    blocks.push(
      <p key={`blk-${blockKey++}`} className="ai-paragraph">
        {paraLines.map((pl, pIdx) => (
          <Fragment key={`pl-${blockKey}-${pIdx}`}>
            {pIdx > 0 && <br />}
            {renderInline(pl, `p-${blockKey}-${pIdx}`)}
          </Fragment>
        ))}
      </p>
    );
  }

  return <div className={className ? `ai-formatted ${className}` : 'ai-formatted'}>{blocks}</div>;
}
