import { act, renderHook } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { speedToIntervalMs, useTracePlayer } from '@/features/visualizer/useTracePlayer';
import type { TraceStep } from '@/types/api';

function makeSteps(count: number): TraceStep[] {
  return Array.from({ length: count }, (_, idx) => ({
    stepIndex: idx,
    operationType: idx === count - 1 ? 'DONE' : 'COMPARE',
    activeLine: idx + 1,
    stateSnapshot: { array: [idx, count - idx] },
    variables: { idx },
    explanation: `Step ${idx + 1}`,
    metrics: { comparisons: idx, swaps: 0, steps: idx + 1 },
  }));
}

describe('useTracePlayer', () => {
  afterEach(() => {
    vi.useRealTimers();
  });

  it('supports next, prev, first, last, seek, and resets to step 0 when trace changes', () => {
    const initialSteps = makeSteps(4);
    const { result, rerender } = renderHook(({ steps }) => useTracePlayer(steps), {
      initialProps: { steps: initialSteps },
    });

    expect(result.current.stepIndex).toBe(0);
    expect(result.current.currentStep?.explanation).toBe('Step 1');

    act(() => result.current.next());
    expect(result.current.stepIndex).toBe(1);

    act(() => result.current.seek(3));
    expect(result.current.stepIndex).toBe(3);
    expect(result.current.canStepForward).toBe(false);

    act(() => result.current.prev());
    expect(result.current.stepIndex).toBe(2);

    act(() => result.current.first());
    expect(result.current.stepIndex).toBe(0);

    act(() => result.current.last());
    expect(result.current.stepIndex).toBe(3);

    const nextTrace = makeSteps(2);
    rerender({ steps: nextTrace });
    expect(result.current.stepIndex).toBe(0);
    expect(result.current.totalSteps).toBe(2);
  });

  it('plays through steps according to speed multiplier (0.25x to 4x) and stops at DONE', () => {
    vi.useFakeTimers();
    const steps = makeSteps(3);
    const { result } = renderHook(() => useTracePlayer(steps));

    expect(speedToIntervalMs(0.25)).toBe(2800);
    expect(speedToIntervalMs(4)).toBe(175);

    act(() => {
      result.current.setSpeed(2);
      result.current.play();
    });
    expect(result.current.isPlaying).toBe(true);

    act(() => {
      vi.advanceTimersByTime(350);
    });
    expect(result.current.stepIndex).toBe(1);
    expect(result.current.isPlaying).toBe(true);

    act(() => {
      vi.advanceTimersByTime(350);
    });
    expect(result.current.stepIndex).toBe(2);
    expect(result.current.isPlaying).toBe(false);
  });

  it('handles keyboard shortcuts while ignoring events from text inputs', () => {
    const steps = makeSteps(3);
    const { result } = renderHook(() => useTracePlayer(steps));

    const inputEl = document.createElement('input');
    const mockInputEvent = {
      key: ' ',
      target: inputEl,
      preventDefault: vi.fn(),
    } as unknown as React.KeyboardEvent<HTMLElement>;
    act(() => result.current.handleKeyDown(mockInputEvent));
    expect(result.current.isPlaying).toBe(false);

    const divEl = document.createElement('div');
    const rightEvent = {
      key: 'ArrowRight',
      target: divEl,
      preventDefault: vi.fn(),
    } as unknown as React.KeyboardEvent<HTMLElement>;
    act(() => result.current.handleKeyDown(rightEvent));
    expect(result.current.stepIndex).toBe(1);

    const endEvent = {
      key: 'End',
      target: divEl,
      preventDefault: vi.fn(),
    } as unknown as React.KeyboardEvent<HTMLElement>;
    act(() => result.current.handleKeyDown(endEvent));
    expect(result.current.stepIndex).toBe(2);

    const homeEvent = {
      key: 'Home',
      target: divEl,
      preventDefault: vi.fn(),
    } as unknown as React.KeyboardEvent<HTMLElement>;
    act(() => result.current.handleKeyDown(homeEvent));
    expect(result.current.stepIndex).toBe(0);
  });
});
