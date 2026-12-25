import { readFileSync } from 'node:fs';
import { join } from 'node:path';

/** Liest Zeilen aus einem Beispielspiel im Repository, von der ersten bis zur letzten passenden Zeile. */
export function excerpt(file: string, from: string, to: string): string {
  const lines = readFileSync(join(process.cwd(), '..', file), 'utf8').split('\n');
  const start = lines.findIndex((l) => l.includes(from));
  const end = lines.findIndex((l, i) => i >= start && l.includes(to));
  if (start < 0 || end < 0) throw new Error(`Ausschnitt nicht gefunden: ${file}`);
  const part = lines.slice(start, end + 1);
  const indent = Math.min(...part.filter((l) => l.trim()).map((l) => l.length - l.trimStart().length));
  return part.map((l) => l.slice(indent)).join('\n');
}
