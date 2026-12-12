import { render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { App } from '@/App';

describe('App routing and landing shell', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ status: 'UP', timestamp: '2026-12-08T00:00:00Z' }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      }),
    );
  });

  it('renders AlgoViz Java landing page with live health status and theme toggle', async () => {
    render(<App />);
    expect(screen.getByText('AlgoViz Java')).toBeInTheDocument();
    expect(
      screen.getByRole('heading', {
        name: /Interactive Java Data Structures & Algorithms Platform/i,
      }),
    ).toBeInTheDocument();
    expect(await screen.findByText(/API: UP/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Toggle color theme/i })).toBeInTheDocument();
  });
});
