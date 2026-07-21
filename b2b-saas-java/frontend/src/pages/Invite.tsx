import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { request } from '../api/client';
import { useAuth } from '../context/AuthContext';

type Status = 'idle' | 'loading' | 'done' | 'error';

export default function Invite() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const { user } = useAuth();
  const navigate = useNavigate();
  const [status, setStatus] = useState<Status>('idle');
  const [message, setMessage] = useState('');

  const accept = async () => {
    setStatus('loading');
    try {
      const res = await request<{ tenantName: string; role: string }>({
        url: '/invitations/accept', method: 'post', data: { token },
      });
      setMessage(`✅ You joined ${res.tenantName} as ${res.role}. Redirecting…`);
      setStatus('done');
      setTimeout(() => navigate('/'), 1500);
    } catch (err) {
      setMessage(err instanceof Error ? err.message : 'Failed to accept invitation');
      setStatus('error');
    }
  };

  // Auto-accept when an authenticated user lands here.
  useEffect(() => {
    if (user && token && status === 'idle') {
      accept();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user, token]);

  if (!token) {
    return (
      <div className="mx-auto mt-20 max-w-md rounded-xl border border-slate-200 bg-white p-8 dark:border-slate-800 dark:bg-slate-900">
        <h1 className="text-xl font-bold">Invalid invitation</h1>
        <p className="mt-2 text-sm text-slate-500">No invitation token was provided.</p>
      </div>
    );
  }

  if (user) {
    return (
      <div className="mx-auto mt-20 max-w-md rounded-xl border border-slate-200 bg-white p-8 dark:border-slate-800 dark:bg-slate-900">
        <h1 className="text-xl font-bold">Accepting invitation…</h1>
        <p className="mt-2 text-sm text-slate-500">{message}</p>
      </div>
    );
  }

  const loginNext = encodeURIComponent(`/invite?token=${token}`);

  return (
    <div className="mx-auto mt-20 max-w-md rounded-xl border border-slate-200 bg-white p-8 dark:border-slate-800 dark:bg-slate-900">
      <h1 className="text-2xl font-bold">You're invited! 🎉</h1>
      <p className="mt-2 text-sm text-slate-500">Sign in to accept your invitation, or create a new account to join.</p>
      <div className="mt-6 flex flex-col gap-3">
        <Link to={`/login?next=${loginNext}`} className="rounded-lg bg-indigo-600 px-4 py-2 text-center font-semibold text-white hover:bg-indigo-700">Sign in</Link>
        <Link to={`/register?token=${token}`} className="rounded-lg border border-slate-300 px-4 py-2 text-center font-semibold dark:border-slate-700">Create account</Link>
      </div>
    </div>
  );
}
