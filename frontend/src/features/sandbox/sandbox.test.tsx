import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useNavigate } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AiTutorProvider } from '@/features/ai-tutor/AiTutorContext';
import { AiTutorDrawer } from '@/features/ai-tutor/AiTutorDrawer';
import { useAiTutor } from '@/features/ai-tutor/aiTutorContextValue';
import { JavaSandboxPage } from '@/features/sandbox/JavaSandboxPage';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

function AiDrawerHarness() {
  const { openTutor } = useAiTutor();
  return (
    <>
      <button
        type="button"
        onClick={() =>
          openTutor({ mode: 'HINT', algorithmSlug: 'bubble-sort', contextLabel: 'Bubble Sort' })
        }
      >
        Trigger Tutor
      </button>
      <AiTutorDrawer />
    </>
  );
}

describe('JavaSandboxPage and AiTutorDrawer', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('runs freeform Java code and streams/polls execution verdict', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url.startsWith('/api/v1/drafts') && (!init?.method || init.method === 'GET')) {
        return new Response(
          JSON.stringify({
            contextType: 'SANDBOX',
            challengeId: null,
            sourceCode:
              'public class Main { public static void main(String[] a) { System.out.println(42); } }',
            stdinPayload: '',
            updatedAt: null,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/executions' && init?.method === 'POST') {
        return new Response(
          JSON.stringify({
            jobId: 'job-1',
            status: 'QUEUED',
            sseUrl: '/api/v1/executions/job-1/events',
            pollUrl: '/api/v1/executions/job-1',
          }),
          { status: 202 },
        );
      }
      if (url === '/api/v1/executions/job-1/events') {
        return new Response('not stream', { status: 503 });
      }
      if (url === '/api/v1/executions/job-1') {
        return new Response(
          JSON.stringify({
            jobId: 'job-1',
            jobType: 'FREEFORM',
            status: 'COMPLETED',
            stdout: '42\n',
            stderr: null,
            compileError: null,
            exitCode: 0,
            executionTimeMs: 120,
            verdictSummary: null,
            createdAt: '2026-12-08T00:00:00Z',
            completedAt: '2026-12-08T00:00:01Z',
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <AiTutorProvider>
          <MemoryRouter>
            <JavaSandboxPage />
          </MemoryRouter>
        </AiTutorProvider>
      </ThemeProvider>,
    );

    expect(await screen.findByLabelText(/Java 21 Source Code/i)).toHaveValue(
      'public class Main { public static void main(String[] a) { System.out.println(42); } }',
    );

    fireEvent.click(screen.getByRole('button', { name: /Run Java/i }));

    expect(await screen.findByText('COMPLETED')).toBeInTheDocument();
    expect(screen.getByText('42')).toBeInTheDocument();
  });

  it('opens AiTutorDrawer, displays quota, and renders Fallback badge on degraded response', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url === '/api/v1/ai/tutor/quota') {
        return new Response(
          JSON.stringify({
            dailyLimit: 25,
            usedToday: 5,
            remainingToday: 20,
            aiEnabled: true,
            resetsAt: '2026-12-09T00:00:00Z',
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/ai/tutor/ask' && init?.method === 'POST') {
        return new Response(
          JSON.stringify({
            answerMarkdown: 'Check your inner loop bound `n - 1 - i`.',
            providerUsed: 'FALLBACK',
            fallbackUsed: true,
            referencedSources: ['Bubble Sort Essentials'],
            remainingUserDailyQuota: 20,
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <AiTutorProvider>
          <AiDrawerHarness />
        </AiTutorProvider>
      </ThemeProvider>,
    );

    fireEvent.click(screen.getByRole('button', { name: /Trigger Tutor/i }));

    expect(await screen.findByText(/20 \/ 25 remaining today/i)).toBeInTheDocument();
    expect(screen.getByText(/Socratic Hint Mode/i)).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Your Question/i), {
      target: { value: 'Why does my inner loop fail?' },
    });
    fireEvent.click(screen.getByRole('button', { name: /Ask AI Tutor/i }));

    await waitFor(() => {
      expect(screen.getByText(/Fallback Mode/i)).toBeInTheDocument();
    });
    expect(screen.getByText(/Bubble Sort Essentials/i)).toBeInTheDocument();
  });

  it('supports P2 Practice Q mode, suggested prompt, and Cached Response badge without decrementing quota', async () => {
    const askedModes: string[] = [];
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url === '/api/v1/ai/tutor/quota') {
        return new Response(
          JSON.stringify({
            dailyLimit: 25,
            usedToday: 1,
            remainingToday: 24,
            aiEnabled: true,
            resetsAt: '2026-12-09T00:00:00Z',
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/ai/tutor/ask' && init?.method === 'POST') {
        const parsed = JSON.parse(String(init.body)) as { mode: string };
        askedModes.push(parsed.mode);
        return new Response(
          JSON.stringify({
            answerMarkdown: 'Practice question: trace `[2, 5, 8, 12]` for target `8`.',
            providerUsed: 'CACHE',
            fallbackUsed: false,
            referencedSources: ['Binary Search Invariants'],
            remainingUserDailyQuota: 24,
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <AiTutorProvider>
          <AiDrawerHarness />
        </AiTutorProvider>
      </ThemeProvider>,
    );

    fireEvent.click(screen.getByRole('button', { name: /Trigger Tutor/i }));
    expect(await screen.findByText(/24 \/ 25 remaining today/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Practice Q \(P2\)/i }));
    fireEvent.click(screen.getByRole('button', { name: /Use Suggested Prompt/i }));
    fireEvent.click(screen.getByRole('button', { name: /Ask AI Tutor/i }));

    await waitFor(() => {
      expect(screen.getByText(/Cached Response/i)).toBeInTheDocument();
    });
    expect(askedModes).toContain('GENERATE_PRACTICE_QUESTION');
    expect(screen.getByText(/Binary Search Invariants/i)).toBeInTheDocument();
  });

  it('syncs new location.state.sourceCode and resets to DEFAULT_MAIN_JAVA on 404 draft when mounted navigation drops state', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response('{}', { status: 404 }));

    function NavigationBar() {
      const navigate = useNavigate();
      return (
        <div>
          <button
            type="button"
            onClick={() =>
              navigate('/sandbox', {
                state: {
                  sourceCode:
                    'public class Main { public static void main(String[] a) { System.out.println("Second"); } }',
                },
              })
            }
          >
            Load Second Snippet
          </button>
          <button type="button" onClick={() => navigate('/sandbox')}>
            Open Blank Sandbox
          </button>
        </div>
      );
    }

    render(
      <ThemeProvider>
        <AiTutorProvider>
          <MemoryRouter
            initialEntries={[
              {
                pathname: '/sandbox',
                state: {
                  sourceCode:
                    'public class Main { public static void main(String[] a) { System.out.println("First"); } }',
                },
              },
            ]}
          >
            <NavigationBar />
            <Routes>
              <Route path="/sandbox" element={<JavaSandboxPage />} />
            </Routes>
          </MemoryRouter>
        </AiTutorProvider>
      </ThemeProvider>,
    );

    const editor = await screen.findByLabelText(/Java 21 Source Code/i);
    expect(editor).toHaveValue(
      'public class Main { public static void main(String[] a) { System.out.println("First"); } }',
    );

    fireEvent.click(screen.getByRole('button', { name: /Load Second Snippet/i }));

    await waitFor(() => {
      expect(screen.getByLabelText(/Java 21 Source Code/i)).toHaveValue(
        'public class Main { public static void main(String[] a) { System.out.println("Second"); } }',
      );
    });

    fireEvent.click(screen.getByRole('button', { name: /Open Blank Sandbox/i }));

    await waitFor(() => {
      const value = (screen.getByLabelText(/Java 21 Source Code/i) as HTMLTextAreaElement).value;
      expect(value).toContain('Hello AlgoViz Java 21!');
      expect(value).not.toContain('Second');
    });
  });
});
