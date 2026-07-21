import { useEffect, useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { request } from '../api/client';
import { useProfile } from '../api/hooks';

export default function Settings() {
  const { data: profile } = useProfile();
  const qc = useQueryClient();

  const [fullName, setFullName] = useState('');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => { if (profile) setFullName(profile.fullName ?? ''); }, [profile]);

  const saveProfile = useMutation({
    mutationFn: (name: string) => request({ url: '/account/profile', method: 'put', data: { fullName: name } }),
    onSuccess: () => { setMessage('Profile updated.'); qc.invalidateQueries({ queryKey: ['profile'] }); },
    onError: (e) => setError(e instanceof Error ? e.message : 'Failed'),
  });

  const changePassword = useMutation({
    mutationFn: (d: { currentPassword: string; newPassword: string }) =>
      request({ url: '/account/password', method: 'put', data: d }),
    onSuccess: () => { setMessage('Password changed.'); setCurrentPassword(''); setNewPassword(''); },
    onError: (e) => setError(e instanceof Error ? e.message : 'Failed'),
  });

  const toggleMfa = useMutation({
    mutationFn: (enabled: boolean) => request({ url: '/account/mfa', method: 'put', data: { enabled } }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['profile'] }),
  });

  const submitProfile = (e: FormEvent) => { e.preventDefault(); setMessage(''); setError(''); saveProfile.mutate(fullName); };
  const submitPassword = (e: FormEvent) => { e.preventDefault(); setMessage(''); setError(''); changePassword.mutate({ currentPassword, newPassword }); };

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold">Settings</h1>
      {message && <div className="mb-4 rounded-lg bg-green-50 p-3 text-sm text-green-700 dark:bg-green-950 dark:text-green-300">{message}</div>}
      {error && <div className="mb-4 rounded-lg bg-red-50 p-3 text-sm text-red-700 dark:bg-red-950 dark:text-red-300">{error}</div>}

      <div className="grid gap-6 lg:grid-cols-2">
        <form onSubmit={submitProfile} className="rounded-xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <h2 className="mb-4 font-semibold">Profile</h2>
          <label className="mb-3 flex flex-col gap-1 text-sm"><span className="text-slate-500">Email (read-only)</span><input disabled value={profile?.email ?? ''} className="rounded-lg border border-slate-300 bg-slate-50 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" /></label>
          <label className="mb-4 flex flex-col gap-1 text-sm"><span className="text-slate-500">Full name</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={fullName} onChange={(e) => setFullName(e.target.value)} /></label>
          <button className="rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white hover:bg-indigo-700">Save profile</button>
        </form>

        <form onSubmit={submitPassword} className="rounded-xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <h2 className="mb-4 font-semibold">Change password</h2>
          <label className="mb-3 flex flex-col gap-1 text-sm"><span className="text-slate-500">Current password</span><input type="password" className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} required /></label>
          <label className="mb-4 flex flex-col gap-1 text-sm"><span className="text-slate-500">New password (min 8 chars)</span><input type="password" className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required /></label>
          <button className="rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white hover:bg-indigo-700">Update password</button>
        </form>

        <div className="rounded-xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <h2 className="mb-2 font-semibold">Multi-factor authentication</h2>
          <p className="mb-4 text-sm text-slate-500">Status flag only — OTP enforcement is a follow-up.</p>
          <label className="inline-flex items-center gap-3 text-sm">
            <input type="checkbox" checked={profile?.mfaEnabled ?? false} onChange={(e) => toggleMfa.mutate(e.target.checked)} className="h-4 w-4" />
            Enable MFA
          </label>
        </div>
      </div>
    </div>
  );
}
