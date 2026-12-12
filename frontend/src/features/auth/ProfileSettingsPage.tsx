import { useState, type FormEvent } from 'react';
import { useAuth } from '@/features/auth/authContextValue';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { useTheme } from '@/shared/theme/themeContextValue';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/shared/ui/Card';
import { Input, Select, Textarea } from '@/shared/ui/FormControls';
import type { ThemePreference, UserProfile } from '@/types/api';

export function ProfileSettingsPage() {
  const { user, setUser, clearStoredRefreshToken } = useAuth();
  const { setPreference } = useTheme();

  const [displayName, setDisplayName] = useState(user?.displayName ?? '');
  const [bio, setBio] = useState(user?.bio ?? '');
  const [themePreference, setThemePreference] = useState<ThemePreference>(
    user?.themePreference ?? 'SYSTEM',
  );
  const [dailyGoalMinutes, setDailyGoalMinutes] = useState(String(user?.dailyGoalMinutes ?? 30));
  const [leaderboardOptIn, setLeaderboardOptIn] = useState(Boolean(user?.leaderboardOptIn));

  const [savingProfile, setSavingProfile] = useState(false);
  const [profileStatus, setProfileStatus] = useState<{
    type: 'success' | 'destructive';
    text: string;
  } | null>(null);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);
  const [passwordStatus, setPasswordStatus] = useState<{
    type: 'success' | 'destructive';
    text: string;
  } | null>(null);

  const handleSaveProfile = async (e: FormEvent) => {
    e.preventDefault();
    setProfileStatus(null);
    setSavingProfile(true);
    try {
      const updated = await apiRequest<UserProfile>('/api/v1/users/me', {
        method: 'PATCH',
        body: JSON.stringify({
          displayName: displayName.trim(),
          bio,
          themePreference,
          dailyGoalMinutes: Number(dailyGoalMinutes),
          leaderboardOptIn,
        }),
      });
      setUser(updated);
      setPreference(updated.themePreference);
      setProfileStatus({ type: 'success', text: 'Profile settings saved.' });
    } catch (err) {
      setProfileStatus({
        type: 'destructive',
        text: err instanceof ApiClientError ? err.message : 'Unable to update profile.',
      });
    } finally {
      setSavingProfile(false);
    }
  };

  const handleChangePassword = async (e: FormEvent) => {
    e.preventDefault();
    setPasswordStatus(null);
    setSavingPassword(true);
    try {
      await apiRequest<void>('/api/v1/auth/change-password', {
        method: 'POST',
        body: JSON.stringify({ currentPassword, newPassword }),
      });
      clearStoredRefreshToken();
      setCurrentPassword('');
      setNewPassword('');
      setPasswordStatus({
        type: 'success',
        text: 'Password updated successfully. Active refresh sessions were revoked.',
      });
    } catch (err) {
      setPasswordStatus({
        type: 'destructive',
        text: err instanceof ApiClientError ? err.message : 'Unable to change password.',
      });
    } finally {
      setSavingPassword(false);
    }
  };

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Profile &amp; Security Settings</h1>
          <p className="text-sm text-[var(--muted-foreground)]">
            Manage your learning preferences, theme, and account password.
          </p>
        </div>
        {user ? <Badge variant="primary">{user.role}</Badge> : null}
      </div>

      <Card>
        <CardHeader>
          <div>
            <CardTitle>Profile Information</CardTitle>
            <CardDescription>
              Signed in as @{user?.username} ({user?.email})
            </CardDescription>
          </div>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSaveProfile} className="space-y-4">
            {profileStatus ? (
              <Alert variant={profileStatus.type}>{profileStatus.text}</Alert>
            ) : null}

            <Input
              label="Display Name"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              minLength={2}
              maxLength={100}
              required
            />

            <Textarea
              label="Bio"
              rows={3}
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              maxLength={1000}
              placeholder="CS student practicing Java Data Structures and Algorithms..."
            />

            <div className="grid gap-4 sm:grid-cols-2">
              <Select
                label="Theme Preference"
                value={themePreference}
                onChange={(e) => setThemePreference(e.target.value as ThemePreference)}
              >
                <option value="SYSTEM">System</option>
                <option value="LIGHT">Light</option>
                <option value="DARK">Dark</option>
              </Select>

              <Input
                label="Daily Study Goal (minutes)"
                type="number"
                min={5}
                max={480}
                value={dailyGoalMinutes}
                onChange={(e) => setDailyGoalMinutes(e.target.value)}
                required
              />
            </div>

            <label className="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                checked={leaderboardOptIn}
                onChange={(e) => setLeaderboardOptIn(e.target.checked)}
                className="h-4 w-4 rounded border-[var(--border)]"
              />
              <span>Show my display name on the opt-in XP leaderboard</span>
            </label>

            <Button type="submit" loading={savingProfile}>
              Save Profile
            </Button>
          </form>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <div>
            <CardTitle>Change Password</CardTitle>
            <CardDescription>Minimum 8 characters required</CardDescription>
          </div>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleChangePassword} className="space-y-4">
            {passwordStatus ? (
              <Alert variant={passwordStatus.type}>{passwordStatus.text}</Alert>
            ) : null}

            <Input
              label="Current Password"
              type="password"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              required
            />
            <Input
              label="New Password"
              type="password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              minLength={8}
              maxLength={128}
              required
            />
            <Button type="submit" variant="secondary" loading={savingPassword}>
              Update Password
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
