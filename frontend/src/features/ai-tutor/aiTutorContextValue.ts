import { createContext, useContext } from 'react';
import type { AiTutorMode } from '@/types/api';

export interface AiTutorLaunchContext {
  mode?: AiTutorMode;
  lessonId?: string | null;
  challengeId?: string | null;
  algorithmSlug?: string | null;
  contextLabel?: string;
  codeSnippet?: string | null;
  errorMessage?: string | null;
}

export interface AiTutorContextValue {
  open: boolean;
  launchContext: AiTutorLaunchContext;
  openTutor: (ctx?: AiTutorLaunchContext) => void;
  closeTutor: () => void;
}

export const AiTutorContext = createContext<AiTutorContextValue | null>(null);

export function useAiTutor(): AiTutorContextValue {
  const ctx = useContext(AiTutorContext);
  if (!ctx) {
    throw new Error('useAiTutor must be used within AiTutorProvider');
  }
  return ctx;
}
