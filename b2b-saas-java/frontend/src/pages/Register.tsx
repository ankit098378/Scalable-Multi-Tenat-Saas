import { useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const inviteToken = params.get('token') || '';
  const [form, setForm] = useState({ email: '', password: '', fullName: '', tenantName: '', slug: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const set = (key: string) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await register({ ...form, invitationToken: inviteToken || undefined });
      navigate('/');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Registration failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mx-auto mt-16 max-w-lg">
      <div className="rounded-xl border border-slate-200 bg-white p-8 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <h1 className="text-2xl font-bold">{inviteToken ? 'Accept your invitation' : 'Create your workspace'}</h1>
        <p className="mt-1 text-sm text-slate-500">
          {inviteToken ? 'Finish creating your account to join the team.' : 'Provisions a new user, tenant, and subscription.'}
        </p>
        {error && <div className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-700 dark:bg-red-950 dark:text-red-300">{error}</div>}
        <form onSubmit={submit} className="mt-6 flex flex-col gap-4">
          <label className="flex flex-col gap-1 text-sm"><span className="text-slate-500">Your name</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={form.fullName} onChange={set('fullName')} required /></label>
          <label className="flex flex-col gap-1 text-sm"><span className="text-slate-500">Email</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={form.email} onChange={set('email')} required /></label>
          <label className="flex flex-col gap-1 text-sm"><span className="text-slate-500">Password</span><input type="password" className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={form.password} onChange={set('password')} required /></label>
          {!inviteToken && (
            <>
              <label className="flex flex-col gap-1 text-sm"><span className="text-slate-500">Tenant name</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={form.tenantName} onChange={set('tenantName')} required /></label>
              <label className="flex flex-col gap-1 text-sm"><span className="text-slate-500">Tenant slug</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={form.slug} onChange={set('slug')} placeholder="my-company" required /></label>
            </>
          )}
          <button disabled={loading} className="rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white hover:bg-indigo-700 disabled:opacity-50">
            {loading ? 'Creating…' : inviteToken ? 'Create account & join' : 'Create workspace'}
          </button>
        </form>
        <p className="mt-3 text-sm"><Link to="/login" className="text-indigo-600">← Back to sign in</Link></p>
      </div>
    </div>
  );
}
