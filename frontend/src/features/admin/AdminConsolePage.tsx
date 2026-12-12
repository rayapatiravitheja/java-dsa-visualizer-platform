import { useEffect, useState, type FormEvent } from 'react';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { ConfirmDialog } from '@/shared/ui/ConfirmDialog';
import { Input, Select } from '@/shared/ui/FormControls';
import type {
  AiQuotaConfigDto,
  AuditLogItem,
  PagedResponse,
  SystemTelemetryResponse,
  UserProfile,
  UserRole,
} from '@/types/api';

type AdminTab = 'users' | 'system' | 'audit';

export function AdminConsolePage() {
  const [tab, setTab] = useState<AdminTab>('users');
  const [users, setUsers] = useState<UserProfile[]>([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [roleFilter, setRoleFilter] = useState<'ALL' | UserRole>('ALL');
  const [pendingSuspendTarget, setPendingSuspendTarget] = useState<UserProfile | null>(null);
  const [confirmLoading, setConfirmLoading] = useState(false);

  // Provision instructor form
  const [instrEmail, setInstrEmail] = useState('');
  const [instrUsername, setInstrUsername] = useState('');
  const [instrName, setInstrName] = useState('');
  const [instrPassword, setInstrPassword] = useState('');

  // System telemetry & quota
  const [telemetry, setTelemetry] = useState<SystemTelemetryResponse | null>(null);
  const [quotaConfig, setQuotaConfig] = useState<AiQuotaConfigDto>({
    dailyUserLimit: 25,
    dailyGlobalLimit: 500,
    maxPromptChars: 4000,
    cacheTtlSeconds: 86400,
    aiEnabled: true,
  });

  // Audit logs
  const [auditLogs, setAuditLogs] = useState<AuditLogItem[]>([]);
  const [auditActionFilter, setAuditActionFilter] = useState('');

  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    Promise.all([
      apiRequest<SystemTelemetryResponse>('/api/v1/admin/telemetry'),
      apiRequest<AiQuotaConfigDto>('/api/v1/admin/quotas'),
    ])
      .then(([tel, quota]) => {
        if (!active) {
          return;
        }
        setTelemetry(tel);
        setQuotaConfig(quota);
      })
      .catch((err) => {
        if (!active) {
          return;
        }
        setError(err instanceof ApiClientError ? err.message : 'Unable to load admin console.');
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    const params = new URLSearchParams({ page: '0', size: '20' });
    if (roleFilter !== 'ALL') {
      params.set('role', roleFilter);
    }
    const trimmedQuery = searchQuery.trim();
    if (trimmedQuery) {
      params.set('query', trimmedQuery);
    }

    const fetchUsers = () => {
      apiRequest<PagedResponse<UserProfile>>(`/api/v1/admin/users?${params.toString()}`)
        .then((usersPage) => {
          if (active) {
            setUsers(usersPage.items);
          }
        })
        .catch((err) => {
          if (active) {
            setError(err instanceof ApiClientError ? err.message : 'Unable to load users.');
          }
        });
    };

    if (!trimmedQuery) {
      fetchUsers();
      return () => {
        active = false;
      };
    }

    const timer = setTimeout(fetchUsers, 200);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [roleFilter, searchQuery]);

  useEffect(() => {
    let active = true;
    const auditUrl = `/api/v1/admin/audit-logs?page=0&size=20${
      auditActionFilter.trim() ? `&action=${encodeURIComponent(auditActionFilter.trim())}` : ''
    }`;
    apiRequest<PagedResponse<AuditLogItem>>(auditUrl)
      .then((logs) => {
        if (active) {
          setAuditLogs(logs.items);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load audit logs.');
        }
      });
    return () => {
      active = false;
    };
  }, [auditActionFilter]);

  const handleProvisionInstructor = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    try {
      const created = await apiRequest<UserProfile>('/api/v1/admin/users/instructors', {
        method: 'POST',
        body: JSON.stringify({
          email: instrEmail.trim(),
          username: instrUsername.trim(),
          displayName: instrName.trim(),
          password: instrPassword,
        }),
      });
      setUsers((prev) => [created, ...prev]);
      setInstrEmail('');
      setInstrUsername('');
      setInstrName('');
      setInstrPassword('');
      setNotice(`Instructor account @${created.username} provisioned.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Could not provision instructor.');
    }
  };

  const handleRoleChange = async (userId: string, role: UserRole) => {
    setError(null);
    setNotice(null);
    try {
      const updated = await apiRequest<UserProfile>(`/api/v1/admin/users/${userId}/role`, {
        method: 'PATCH',
        body: JSON.stringify({ role }),
      });
      setUsers((prev) => prev.map((u) => (u.id === updated.id ? updated : u)));
      setNotice(`Updated @${updated.username} role to ${updated.role}.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to update role.');
    }
  };

  const handleConfirmStatusToggle = async () => {
    if (!pendingSuspendTarget) {
      return;
    }
    setConfirmLoading(true);
    setError(null);
    setNotice(null);
    const nextActive = !pendingSuspendTarget.active;
    try {
      const updated = await apiRequest<UserProfile>(
        `/api/v1/admin/users/${pendingSuspendTarget.id}/status`,
        {
          method: 'PATCH',
          body: JSON.stringify({ active: nextActive }),
        },
      );
      setUsers((prev) => prev.map((u) => (u.id === updated.id ? updated : u)));
      setNotice(
        updated.active
          ? `Reactivated @${updated.username}.`
          : `Suspended @${updated.username} and revoked active refresh tokens.`,
      );
      setPendingSuspendTarget(null);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to change user status.');
      setPendingSuspendTarget(null);
    } finally {
      setConfirmLoading(false);
    }
  };

  const handleSaveQuotas = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    try {
      const saved = await apiRequest<AiQuotaConfigDto>('/api/v1/admin/quotas', {
        method: 'PUT',
        body: JSON.stringify(quotaConfig),
      });
      setQuotaConfig(saved);
      setNotice('Quota settings saved.');
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to save quota configuration.');
    }
  };

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Admin Governance Console</h1>
        <p className="text-sm text-[var(--muted-foreground)]">
          Manage user roles, enforce account security, tune AI Tutor quotas, and review immutable
          audit logs.
        </p>
      </div>

      <div className="flex flex-wrap gap-2" role="tablist" aria-label="Admin Console Tabs">
        {(
          [
            ['users', 'Users & Roles'],
            ['system', 'System & Quotas'],
            ['audit', 'Audit Logs'],
          ] as const
        ).map(([id, label]) => (
          <Button
            key={id}
            size="sm"
            variant={tab === id ? 'primary' : 'outline'}
            onClick={() => setTab(id)}
          >
            {label}
          </Button>
        ))}
      </div>

      {error ? <Alert variant="destructive">{error}</Alert> : null}
      {notice ? <Alert variant="success">{notice}</Alert> : null}

      {tab === 'users' ? (
        <div className="grid gap-6 lg:grid-cols-12">
          <Card className="lg:col-span-8">
            <CardHeader>
              <CardTitle>Platform Users</CardTitle>
              <div className="flex flex-wrap gap-2">
                <input
                  aria-label="Search users"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search email/username..."
                  className="rounded border border-[var(--border)] bg-[var(--card)] px-2.5 py-1 text-xs"
                />
                <select
                  aria-label="Filter role"
                  value={roleFilter}
                  onChange={(e) => setRoleFilter(e.target.value as 'ALL' | UserRole)}
                  className="rounded border border-[var(--border)] bg-[var(--card)] px-2 py-1 text-xs"
                >
                  <option value="ALL">ALL ROLES</option>
                  <option value="STUDENT">STUDENT</option>
                  <option value="INSTRUCTOR">INSTRUCTOR</option>
                  <option value="ADMIN">ADMIN</option>
                </select>
              </div>
            </CardHeader>
            <CardContent className="space-y-2.5">
              {users.map((u) => (
                <div
                  key={u.id}
                  className="flex flex-wrap items-center justify-between gap-3 rounded border border-[var(--border)] p-3"
                >
                  <div>
                    <p className="font-medium">{u.displayName}</p>
                    <p className="text-xs text-[var(--muted-foreground)]">
                      @{u.username} · {u.email}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <Badge variant={u.active ? 'success' : 'destructive'}>
                      {u.active ? 'ACTIVE' : 'SUSPENDED'}
                    </Badge>
                    <select
                      aria-label={`Role for ${u.username}`}
                      value={u.role}
                      onChange={(e) => void handleRoleChange(u.id, e.target.value as UserRole)}
                      className="rounded border border-[var(--border)] bg-[var(--card)] px-2 py-1 text-xs"
                    >
                      <option value="STUDENT">STUDENT</option>
                      <option value="INSTRUCTOR">INSTRUCTOR</option>
                      <option value="ADMIN">ADMIN</option>
                    </select>
                    <Button
                      size="sm"
                      variant={u.active ? 'destructive' : 'secondary'}
                      onClick={() => setPendingSuspendTarget(u)}
                    >
                      {u.active ? 'Suspend' : 'Activate'}
                    </Button>
                  </div>
                </div>
              ))}
            </CardContent>
          </Card>

          <Card className="lg:col-span-4">
            <CardHeader>
              <CardTitle>Provision Instructor</CardTitle>
            </CardHeader>
            <CardContent>
              <form onSubmit={handleProvisionInstructor} className="space-y-3">
                <Input
                  label="Display Name"
                  value={instrName}
                  onChange={(e) => setInstrName(e.target.value)}
                  required
                />
                <Input
                  label="Username"
                  value={instrUsername}
                  onChange={(e) => setInstrUsername(e.target.value)}
                  required
                />
                <Input
                  label="Email"
                  type="email"
                  value={instrEmail}
                  onChange={(e) => setInstrEmail(e.target.value)}
                  required
                />
                <Input
                  label="Initial Password"
                  type="password"
                  value={instrPassword}
                  onChange={(e) => setInstrPassword(e.target.value)}
                  minLength={8}
                  required
                />
                <Button type="submit" className="w-full">
                  Provision Instructor
                </Button>
              </form>
            </CardContent>
          </Card>
        </div>
      ) : null}

      {tab === 'system' ? (
        <div className="grid gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <CardTitle>Live System Telemetry</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3 text-sm">
              <div className="flex flex-wrap gap-2">
                <Badge variant={telemetry?.apiStatus === 'UP' ? 'success' : 'destructive'}>
                  API: {telemetry?.apiStatus ?? 'UNKNOWN'}
                </Badge>
                <Badge variant={telemetry?.postgresStatus === 'UP' ? 'success' : 'destructive'}>
                  Postgres: {telemetry?.postgresStatus ?? 'UNKNOWN'}
                </Badge>
                <Badge variant={telemetry?.redisStatus === 'UP' ? 'success' : 'destructive'}>
                  Redis: {telemetry?.redisStatus ?? 'UNKNOWN'}
                </Badge>
              </div>
              <div className="grid grid-cols-3 gap-2 pt-2 tabular-nums">
                <div className="rounded border border-[var(--border)] p-3">
                  <span className="block text-xs text-[var(--muted-foreground)]">
                    Sandbox Queue
                  </span>
                  <span className="text-lg font-bold">{telemetry?.sandboxQueueDepth ?? 0}</span>
                </div>
                <div className="rounded border border-[var(--border)] p-3">
                  <span className="block text-xs text-[var(--muted-foreground)]">
                    AI Calls Today
                  </span>
                  <span className="text-lg font-bold">{telemetry?.aiCallsToday ?? 0}</span>
                </div>
                <div className="rounded border border-[var(--border)] p-3">
                  <span className="block text-xs text-[var(--muted-foreground)]">AI Fallbacks</span>
                  <span className="text-lg font-bold">{telemetry?.aiFallbackCountToday ?? 0}</span>
                </div>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>AI Quota Configuration</CardTitle>
            </CardHeader>
            <CardContent>
              <form onSubmit={handleSaveQuotas} className="space-y-3">
                <div className="grid grid-cols-2 gap-3">
                  <Input
                    label="Daily User Limit"
                    type="number"
                    min={0}
                    value={String(quotaConfig.dailyUserLimit)}
                    onChange={(e) =>
                      setQuotaConfig((prev) => ({
                        ...prev,
                        dailyUserLimit: Number(e.target.value),
                      }))
                    }
                    required
                  />
                  <Input
                    label="Daily Global Limit"
                    type="number"
                    min={0}
                    value={String(quotaConfig.dailyGlobalLimit)}
                    onChange={(e) =>
                      setQuotaConfig((prev) => ({
                        ...prev,
                        dailyGlobalLimit: Number(e.target.value),
                      }))
                    }
                    required
                  />
                  <Input
                    label="Max Prompt Chars"
                    type="number"
                    min={200}
                    max={16000}
                    value={String(quotaConfig.maxPromptChars)}
                    onChange={(e) =>
                      setQuotaConfig((prev) => ({
                        ...prev,
                        maxPromptChars: Number(e.target.value),
                      }))
                    }
                    required
                  />
                  <Input
                    label="Cache TTL (seconds)"
                    type="number"
                    min={60}
                    value={String(quotaConfig.cacheTtlSeconds)}
                    onChange={(e) =>
                      setQuotaConfig((prev) => ({
                        ...prev,
                        cacheTtlSeconds: Number(e.target.value),
                      }))
                    }
                    required
                  />
                </div>
                <label className="flex items-center gap-2 text-sm">
                  <input
                    type="checkbox"
                    checked={quotaConfig.aiEnabled}
                    onChange={(e) =>
                      setQuotaConfig((prev) => ({ ...prev, aiEnabled: e.target.checked }))
                    }
                  />
                  <span>
                    Enable live Gemini AI provider (fallback remains active when disabled)
                  </span>
                </label>
                <Button type="submit">Save Quota Configuration</Button>
              </form>
            </CardContent>
          </Card>
        </div>
      ) : null}

      {tab === 'audit' ? (
        <Card>
          <CardHeader>
            <CardTitle>Immutable Audit Logs</CardTitle>
            <div className="w-60">
              <Select
                label="Filter by Action"
                value={auditActionFilter}
                onChange={(e) => setAuditActionFilter(e.target.value)}
              >
                <option value="">All Actions</option>
                <option value="PROVISION_INSTRUCTOR">PROVISION_INSTRUCTOR</option>
                <option value="UPDATE_USER_ROLE">UPDATE_USER_ROLE</option>
                <option value="SUSPEND_USER">SUSPEND_USER</option>
                <option value="ACTIVATE_USER">ACTIVATE_USER</option>
                <option value="UPDATE_AI_QUOTA">UPDATE_AI_QUOTA</option>
              </Select>
            </div>
          </CardHeader>
          <CardContent className="space-y-2 text-xs">
            {auditLogs.length === 0 ? (
              <p className="text-[var(--muted-foreground)]">No audit events recorded.</p>
            ) : (
              auditLogs.map((log) => (
                <div
                  key={log.id}
                  className="flex flex-wrap items-center justify-between gap-2 rounded border border-[var(--border)] p-3"
                >
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <Badge variant="outline">{log.action}</Badge>
                      <span className="font-mono text-[var(--muted-foreground)]">
                        {log.targetType}:{log.targetId}
                      </span>
                    </div>
                    <pre className="font-mono text-[11px] text-[var(--muted-foreground)]">
                      {JSON.stringify(log.detailsJson)}
                    </pre>
                  </div>
                  <span className="text-[var(--muted-foreground)] tabular-nums">
                    {new Date(log.createdAt).toLocaleString()}
                  </span>
                </div>
              ))
            )}
          </CardContent>
        </Card>
      ) : null}

      <ConfirmDialog
        open={Boolean(pendingSuspendTarget)}
        title={
          pendingSuspendTarget?.active
            ? `Suspend @${pendingSuspendTarget.username}?`
            : `Activate @${pendingSuspendTarget?.username}?`
        }
        description={
          pendingSuspendTarget?.active
            ? 'Suspending this account immediately revokes all active Redis refresh tokens.'
            : 'Restores login and refresh token capability for this account.'
        }
        confirmLabel={pendingSuspendTarget?.active ? 'Confirm Suspend' : 'Confirm Activate'}
        destructive={Boolean(pendingSuspendTarget?.active)}
        loading={confirmLoading}
        onConfirm={() => void handleConfirmStatusToggle()}
        onClose={() => setPendingSuspendTarget(null)}
      />
    </div>
  );
}
