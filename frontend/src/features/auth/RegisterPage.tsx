import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Code2 } from 'lucide-react';
import { useAuth } from '@/features/auth/authContextValue';
import { ApiClientError } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/shared/ui/Card';
import { Input } from '@/shared/ui/FormControls';

export function RegisterPage() {
  const { register, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const locationState = location.state as { from?: string; fromState?: unknown } | null;
  const rawFrom = locationState?.from;
  const from =
    typeof rawFrom === 'string' && rawFrom.startsWith('/') && !rawFrom.startsWith('//')
      ? rawFrom
      : '/dashboard';
  const fromState = locationState?.fromState;

  const [displayName, setDisplayName] = useState('');
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const passwordStrength =
    password.length >= 12 ? 'Strong' : password.length >= 8 ? 'Acceptable' : 'Minimum 8 characters';

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMessage(null);
    setFieldErrors({});
    setSubmitting(true);

    try {
      await register({
        displayName: displayName.trim(),
        username: username.trim(),
        email: email.trim(),
        password,
      });
      await login({ identifier: username.trim(), password });
      navigate(from, { state: fromState, replace: true });
    } catch (err) {
      if (err instanceof ApiClientError) {
        setErrorMessage(err.message);
        const mapped: Record<string, string> = {};
        for (const fe of err.fieldErrors) {
          mapped[fe.field] = fe.reason;
        }
        setFieldErrors(mapped);
      } else {
        setErrorMessage('Registration failed. Please check your details and try again.');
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
          <h1 className="mt-3 text-2xl font-bold tracking-tight">Create Student Account</h1>
          <p className="mt-1 text-sm text-[var(--muted-foreground)]">
            Public self-registration always creates a Student account (BR-001).
          </p>
        </div>

        <Card>
          <CardHeader>
            <div>
              <CardTitle>Registration Details</CardTitle>
              <CardDescription>Start visualizing and coding Java 21 DSA</CardDescription>
            </div>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit} className="space-y-4">
              {errorMessage ? <Alert variant="destructive">{errorMessage}</Alert> : null}

              <Input
                label="Display Name"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                error={fieldErrors.displayName}
                placeholder="Ada Lovelace"
                required
                minLength={2}
                maxLength={100}
              />

              <Input
                label="Username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                error={fieldErrors.username}
                helperText="Letters, digits, and underscores (3–50 chars)"
                placeholder="ada_l"
                required
                minLength={3}
                maxLength={50}
              />

              <Input
                label="Email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                error={fieldErrors.email}
                placeholder="ada@example.com"
                required
              />

              <div className="space-y-1">
                <Input
                  label="Password"
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  error={fieldErrors.password}
                  helperText={`Strength: ${passwordStrength}`}
                  required
                  minLength={8}
                  maxLength={128}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((p) => !p)}
                  className="text-xs font-medium text-[var(--primary)] hover:underline"
                >
                  {showPassword ? 'Hide password' : 'Show password'}
                </button>
              </div>

              <Button type="submit" className="w-full" loading={submitting}>
                Create Student Account
              </Button>
            </form>

            <p className="mt-4 text-center text-sm text-[var(--muted-foreground)]">
              Already have an account?{' '}
              <Link
                to="/login"
                state={{ from, fromState }}
                className="font-medium text-[var(--primary)] hover:underline"
              >
                Sign in
              </Link>
            </p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
