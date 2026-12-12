import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { ConfirmDialog } from '@/shared/ui/ConfirmDialog';
import { ProgressBar } from '@/shared/ui/ProgressBar';

describe('shared UI primitives', () => {
  it('renders Button loading state with aria-busy and disabled attribute', () => {
    render(<Button loading>Submit</Button>);
    const btn = screen.getByRole('button', { name: /Submit/i });
    expect(btn).toBeDisabled();
    expect(btn).toHaveAttribute('aria-busy', 'true');
  });

  it('renders Card, Badge, and ProgressBar with accessible progressbar semantics', () => {
    render(
      <Card>
        <CardHeader>
          <CardTitle>Sorting Foundations</CardTitle>
          <Badge variant="success">P0</Badge>
        </CardHeader>
        <CardContent>
          <ProgressBar value={65} label="Course completion" />
        </CardContent>
      </Card>,
    );

    expect(screen.getByText('Sorting Foundations')).toBeInTheDocument();
    expect(screen.getByText('P0')).toBeInTheDocument();
    const bar = screen.getByRole('progressbar', { name: 'Course completion' });
    expect(bar).toHaveAttribute('aria-valuenow', '65');
  });

  it('triggers ConfirmDialog confirm and Escape close handlers', () => {
    const onConfirm = vi.fn();
    const onClose = vi.fn();

    render(
      <ConfirmDialog
        open
        title="Suspend user"
        description="This immediately revokes active refresh tokens."
        confirmLabel="Suspend"
        destructive
        onConfirm={onConfirm}
        onClose={onClose}
      />,
    );

    expect(screen.getByRole('dialog')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Suspend' }));
    expect(onConfirm).toHaveBeenCalledTimes(1);

    fireEvent.keyDown(document, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });
});
