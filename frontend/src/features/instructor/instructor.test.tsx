import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { InstructorStudioPage } from '@/features/instructor/InstructorStudioPage';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

describe('InstructorStudioPage', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('lists courses, creates a draft course, publishes it, and displays cohort KPIs', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (
        url.startsWith('/api/v1/instructor/courses') &&
        (!init?.method || init.method === 'GET')
      ) {
        return new Response(
          JSON.stringify({
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            hasNext: false,
            items: [
              {
                id: 'c-1',
                slug: 'java-dsa-foundations',
                title: 'Java DSA Foundations',
                description: 'Core DSA',
                difficulty: 'BEGINNER',
                sortOrder: 1,
                status: 'DRAFT',
                topicCount: 0,
                lessonCount: 0,
                completedLessonCount: 0,
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/instructor/analytics/cohort') {
        return new Response(
          JSON.stringify({
            totalStudents: 24,
            averageLessonCompletionPct: 67.5,
            challengeAcceptanceRatePct: 58.0,
            averageQuizScorePct: 81.2,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/instructor/courses' && init?.method === 'POST') {
        return new Response(
          JSON.stringify({
            id: 'c-2',
            slug: 'graphs-101',
            title: 'Graphs 101',
            description: 'Graph traversals',
            difficulty: 'INTERMEDIATE',
            sortOrder: 2,
            status: 'DRAFT',
            topicCount: 0,
            lessonCount: 0,
            completedLessonCount: 0,
          }),
          { status: 201 },
        );
      }
      if (url === '/api/v1/instructor/courses/c-1/publish' && init?.method === 'PATCH') {
        return new Response(
          JSON.stringify({
            id: 'c-1',
            slug: 'java-dsa-foundations',
            title: 'Java DSA Foundations',
            description: 'Core DSA',
            difficulty: 'BEGINNER',
            sortOrder: 1,
            status: 'PUBLISHED',
            topicCount: 0,
            lessonCount: 0,
            completedLessonCount: 0,
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <MemoryRouter>
          <InstructorStudioPage />
        </MemoryRouter>
      </ThemeProvider>,
    );

    expect((await screen.findAllByText('Java DSA Foundations')).length).toBeGreaterThan(0);

    fireEvent.change(screen.getByLabelText(/Course Slug/i), { target: { value: 'graphs-101' } });
    fireEvent.change(screen.getByLabelText(/Course Title/i), { target: { value: 'Graphs 101' } });
    fireEvent.change(screen.getByLabelText(/Course Description/i), {
      target: { value: 'Graph traversals' },
    });
    fireEvent.click(screen.getByRole('button', { name: /Create Draft Course/i }));

    expect((await screen.findAllByText('Graphs 101')).length).toBeGreaterThan(0);

    const publishButtons = screen.getAllByRole('button', { name: /^Publish$/i });
    fireEvent.click(publishButtons[0]);

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/v1/instructor/courses/c-1/publish',
        expect.objectContaining({ method: 'PATCH' }),
      );
    });

    fireEvent.click(screen.getByRole('button', { name: /Cohort Analytics/i }));
    expect(await screen.findByText('24')).toBeInTheDocument();
    expect(screen.getByText('67.5%')).toBeInTheDocument();
  });
});
