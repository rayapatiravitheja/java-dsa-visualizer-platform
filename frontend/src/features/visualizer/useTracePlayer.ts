import { useCallback, useEffect, useState, type KeyboardEvent } from 'react';
import type { TraceStep } from '@/types/api';

export const PLAYBACK_SPEEDS = [0.25, 0.5, 1, 2, 4] as const;
export type PlaybackSpeed = (typeof PLAYBACK_SPEEDS)[number];

const BASE_STEP_MS = 700;

export function speedToIntervalMs(speed: PlaybackSpeed): number {
  return Math.round(BASE_STEP_MS / speed);
}

interface PlaybackState {
  stepsRef: TraceStep[];
  stepIndex: number;
  playing: boolean;
}

export interface UseTracePlayerResult {
  stepIndex: number;
  totalSteps: number;
  currentStep: TraceStep | null;
  isPlaying: boolean;
  canStepBack: boolean;
  canStepForward: boolean;
  speed: PlaybackSpeed;
  setSpeed: (speed: PlaybackSpeed) => void;
  play: () => void;
  pause: () => void;
  togglePlay: () => void;
  next: () => void;
  prev: () => void;
  first: () => void;
  last: () => void;
  seek: (index: number) => void;
  handleKeyDown: (e: KeyboardEvent) => void;
}

export function useTracePlayer(steps: TraceStep[]): UseTracePlayerResult {
  const [speed, setSpeed] = useState<PlaybackSpeed>(1);
  const [playback, setPlayback] = useState<PlaybackState>({
    stepsRef: steps,
    stepIndex: 0,
    playing: false,
  });

  const maxIndex = Math.max(0, steps.length - 1);
  const rawIndex = playback.stepsRef === steps ? playback.stepIndex : 0;
  const stepIndex = steps.length === 0 ? 0 : Math.min(Math.max(0, rawIndex), maxIndex);
  const canStepBack = steps.length > 0 && stepIndex > 0;
  const canStepForward = steps.length > 0 && stepIndex < maxIndex;
  const isPlaying = playback.stepsRef === steps && playback.playing && canStepForward;
  const currentStep = steps.length > 0 ? steps[stepIndex] : null;

  useEffect(() => {
    if (!isPlaying || steps.length === 0) {
      return;
    }
    const timer = setTimeout(() => {
      setPlayback((prev) => {
        const curr = prev.stepsRef === steps ? prev.stepIndex : 0;
        const nextIdx = Math.min(curr + 1, steps.length - 1);
        return {
          stepsRef: steps,
          stepIndex: nextIdx,
          playing: nextIdx < steps.length - 1,
        };
      });
    }, speedToIntervalMs(speed));
    return () => clearTimeout(timer);
  }, [isPlaying, stepIndex, steps, speed]);

  const play = useCallback(() => {
    if (steps.length === 0) {
      return;
    }
    setPlayback((prev) => {
      const curr = prev.stepsRef === steps ? prev.stepIndex : 0;
      const startIndex = curr >= steps.length - 1 ? 0 : curr;
      return {
        stepsRef: steps,
        stepIndex: startIndex,
        playing: startIndex < steps.length - 1,
      };
    });
  }, [steps]);

  const pause = useCallback(() => {
    setPlayback((prev) => ({
      stepsRef: steps,
      stepIndex: prev.stepsRef === steps ? prev.stepIndex : 0,
      playing: false,
    }));
  }, [steps]);

  const togglePlay = useCallback(() => {
    if (isPlaying) {
      pause();
    } else {
      play();
    }
  }, [isPlaying, pause, play]);

  const seek = useCallback(
    (index: number) => {
      const clamped = steps.length === 0 ? 0 : Math.min(Math.max(0, index), steps.length - 1);
      setPlayback({
        stepsRef: steps,
        stepIndex: clamped,
        playing: false,
      });
    },
    [steps],
  );

  const next = useCallback(() => {
    setPlayback((prev) => {
      const curr = prev.stepsRef === steps ? prev.stepIndex : 0;
      return {
        stepsRef: steps,
        stepIndex: Math.min(curr + 1, Math.max(0, steps.length - 1)),
        playing: false,
      };
    });
  }, [steps]);

  const prev = useCallback(() => {
    setPlayback((prevState) => {
      const curr = prevState.stepsRef === steps ? prevState.stepIndex : 0;
      return {
        stepsRef: steps,
        stepIndex: Math.max(0, curr - 1),
        playing: false,
      };
    });
  }, [steps]);

  const first = useCallback(() => {
    seek(0);
  }, [seek]);

  const last = useCallback(() => {
    seek(Math.max(0, steps.length - 1));
  }, [seek, steps.length]);

  const handleKeyDown = useCallback(
    (e: KeyboardEvent) => {
      if (steps.length === 0) {
        return;
      }
      const target = e.target;
      if (
        target instanceof HTMLElement &&
        (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.tagName === 'SELECT')
      ) {
        return;
      }
      if (e.key === ' ') {
        e.preventDefault();
        togglePlay();
      } else if (e.key === 'ArrowRight') {
        e.preventDefault();
        next();
      } else if (e.key === 'ArrowLeft') {
        e.preventDefault();
        prev();
      } else if (e.key === 'Home') {
        e.preventDefault();
        first();
      } else if (e.key === 'End') {
        e.preventDefault();
        last();
      }
    },
    [steps.length, togglePlay, next, prev, first, last],
  );

  return {
    stepIndex,
    totalSteps: steps.length,
    currentStep,
    isPlaying,
    canStepBack,
    canStepForward,
    speed,
    setSpeed,
    play,
    pause,
    togglePlay,
    next,
    prev,
    first,
    last,
    seek,
    handleKeyDown,
  };
}
