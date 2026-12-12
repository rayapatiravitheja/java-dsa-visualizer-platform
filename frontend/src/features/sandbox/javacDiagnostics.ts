export interface JavacErrorAnnotation {
  line: number;
  message: string;
}

export function parseJavacErrors(compileError: string | null | undefined): JavacErrorAnnotation[] {
  if (!compileError) {
    return [];
  }
  const results: JavacErrorAnnotation[] = [];
  const regex = /\.java:(\d+):\s*(?:error|warning):\s*(.+)/gi;
  let match: RegExpExecArray | null = regex.exec(compileError);
  while (match !== null) {
    results.push({ line: Number(match[1]), message: match[2].trim() });
    match = regex.exec(compileError);
  }
  return results;
}
