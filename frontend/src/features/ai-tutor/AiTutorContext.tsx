import { useCallback, useState, type ReactNode } from 'react';
import { AiTutorContext, type AiTutorLaunchContext } from '@/features/ai-tutor/aiTutorContextValue';

export function AiTutorProvider({ children }: { children: ReactNode }) {
  const [open, setOpen] = useState(false);
  const [launchContext, setLaunchContext] = useState<AiTutorLaunchContext>({});

  const openTutor = useCallback((ctx: AiTutorLaunchContext = {}) => {
    setLaunchContext(ctx);
    setOpen(true);
  }, []);

  const closeTutor = useCallback(() => {
    setOpen(false);
  }, []);

  return (
    <AiTutorContext.Provider value={{ open, launchContext, openTutor, closeTutor }}>
      {children}
    </AiTutorContext.Provider>
  );
}
