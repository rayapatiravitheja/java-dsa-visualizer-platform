import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Code2 } from 'lucide-react';
import { useAuth } from '@/features/auth/authContextValue';
import { ApiClientError } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/shared/ui/Card';
import { Input } from '@/shared/ui/FormControls';

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const locationState = location.state as { from?: string; fromState?: unknown } | null;
  const rawFrom = locationState?.from;
  const from =
    typeof rawFrom === 'string' && rawFrom.startsWith('/') && !rawFrom.startsWith('//')
      ? rawFrom
      : '/dashboard';
  const fromState = locationState?.fromState;

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMessage(null);
    if (!identifier.trim() || !password) {
      setErrorMessage('Please enter both your email/username and password.');
      return;
    }

    setSubmitting(true);
    try {
      await login({ identifier: identifier.trim(), password });
      navigate(from, { state: fromState, replace: true });
    } catch (err) {
      if (err instanceof ApiClientError) {
        if (err.status === 429) {
          setErrorMessage('Too many login attempts. Please wait a minute before trying again.');
        } else {
          setErrorMessage(err.message);
        }
      } else {
        setErrorMessage('Unable to sign in right now. Please try again.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-[var(--background)] px-4 py-12">
      <div className="w-full max-w-[420px] space-y-6">
        <div className="text-center">
          <Link to="/" className="inline-flex items-center gap-2 font-semibold">
            <Code2 className="h-6 w-6 text-[var(--primary)]" aria-hidden="true" />
            <span>AlgoViz Java</span>
          </Link>
          <h1 className="mt-3 text-2xl font-bold tracking-tight">Sign In to AlgoViz Java</h1>
          <p className="mt-1 text-sm text-[var(--muted-foreground)]">
            Continue your interactive Java DSA track
          </p>
        </div>

        <Card>
          <CardHeader>
            <div>
              <CardTitle>Account Credentials</CardTitle>
              <CardDescription>Use your email address or username</CardDescription>
            </div>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit} className="space-y-4">
              {errorMessage ? <Alert variant="destructive">{errorMessage}</Alert> : null}

              <Input
                label="Email or Username"
                name="identifier"
                autoComplete="username"
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
                placeholder="ada@example.com or ada_l"
                required
              />

              <Input
                label="Password"
                name="password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />

              <Button type="submit" className="w-full" loading={submitting}>
                Sign In
              </Button>
            </form>

            <p className="mt-4 text-center text-sm text-[var(--muted-foreground)]">
              New to AlgoViz Java?{' '}
              <Link
                to="/register"
                state={{ from, fromState }}
                className="font-medium text-[var(--primary)] hover:underline"
              >
                Create a student account
              </Link>
            </p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
