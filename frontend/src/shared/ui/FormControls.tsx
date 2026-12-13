import {
  useId,
  type InputHTMLAttributes,
  type SelectHTMLAttributes,
  type TextareaHTMLAttributes,
} from 'react';
import { cn } from '@/lib/utils';

const fieldControlBase =
  'w-full rounded-md border border-[var(--border)] bg-[var(--card)] px-3 py-2 text-sm text-[var(--foreground)] placeholder:text-[var(--muted-foreground)] focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-[var(--primary)] disabled:cursor-not-allowed disabled:opacity-50';

interface FieldWrapperProps {
  id?: string;
  label: string;
  error?: string;
  helperText?: string;
}

export interface InputProps extends InputHTMLAttributes<HTMLInputElement>, FieldWrapperProps {}

export function Input({
  id: explicitId,
  label,
  error,
  helperText,
  className,
  ...props
}: InputProps) {
  const autoId = useId();
  const id = explicitId ?? autoId;
  const msgId = `${id}-msg`;
  return (
    <div className="space-y-1.5">
      {label ? (
        <label htmlFor={id} className="block text-sm font-medium">
          {label}
        </label>
      ) : null}
      <input
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error || helperText ? msgId : undefined}
        className={cn(fieldControlBase, error && 'border-[var(--destructive)]', className)}
        {...props}
      />
      {error ? (
        <p id={msgId} className="text-xs text-[var(--destructive)]">
          {error}
        </p>
      ) : helperText ? (
        <p id={msgId} className="text-xs text-[var(--muted-foreground)]">
          {helperText}
        </p>
      ) : null}
    </div>
  );
}

export interface TextareaProps
  extends TextareaHTMLAttributes<HTMLTextAreaElement>, FieldWrapperProps {}

export function Textarea({
  id: explicitId,
  label,
  error,
  helperText,
  className,
  ...props
}: TextareaProps) {
  const autoId = useId();
  const id = explicitId ?? autoId;
  const msgId = `${id}-msg`;
  return (
    <div className="space-y-1.5">
      {label ? (
        <label htmlFor={id} className="block text-sm font-medium">
          {label}
        </label>
      ) : null}
      <textarea
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error || helperText ? msgId : undefined}
        className={cn(fieldControlBase, error && 'border-[var(--destructive)]', className)}
        {...props}
      />
      {error ? (
        <p id={msgId} className="text-xs text-[var(--destructive)]">
          {error}
        </p>
      ) : helperText ? (
        <p id={msgId} className="text-xs text-[var(--muted-foreground)]">
          {helperText}
        </p>
      ) : null}
    </div>
  );
}

export interface SelectProps extends SelectHTMLAttributes<HTMLSelectElement>, FieldWrapperProps {}

export function Select({
  id: explicitId,
  label,
  error,
  helperText,
  className,
  children,
  ...props
}: SelectProps) {
  const autoId = useId();
  const id = explicitId ?? autoId;
  const msgId = `${id}-msg`;
  return (
    <div className="space-y-1.5">
      {label ? (
        <label htmlFor={id} className="block text-sm font-medium">
          {label}
        </label>
      ) : null}
      <select
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error || helperText ? msgId : undefined}
        className={cn(fieldControlBase, error && 'border-[var(--destructive)]', className)}
        {...props}
      >
        {children}
      </select>
      {error ? (
        <p id={msgId} className="text-xs text-[var(--destructive)]">
          {error}
        </p>
      ) : helperText ? (
        <p id={msgId} className="text-xs text-[var(--muted-foreground)]">
          {helperText}
        </p>
      ) : null}
    </div>
  );
}
