import { useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { request } from '../api/client';
import { useApiKeys } from '../api/hooks';
import { useAuth } from '../context/AuthContext';

interface CreatedKey {
  id: string;
  name: string;
  key: string;
  keyPrefix: string;
}

export default function ApiKeys() {
  const { role } = useAuth();
  const canManage = ['OWNER', 'ADMIN'].includes(role ?? '');
  const { data: keys, isLoading } = useApiKeys();
  const qc = useQueryClient();
  const [name, setName] = useState('');
  const [secret, setSecret] = useState<string | null>(null);
  const [error, setError] = useState('');

  const create = useMutation({
    mutationFn: (n: string) => request<CreatedKey>({ url: '/api-keys', method: 'post', data: { name: n } }),
    onSuccess: (data) => { setSecret(data.key); setName(''); qc.invalidateQueries({ queryKey: ['api-keys'] }); },
    onError: (e) => setError(e instanceof Error ? e.message : 'Failed to create'),
  });

  const revoke = useMutation({
    mutationFn: (id: string) => request({ url: `/api-keys/${id}`, method: 'delete' }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['api-keys'] }),
  });

  const submit = (e: FormEvent) => { e.preventDefault(); create.mutate(name); };

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold">API Keys</h1>
      {error && <div className="mb-4 rounded-lg bg-red-50 p-3 text-sm text-red-700 dark:bg-red-950 dark:text-red-300">{error}</div>}
      {secret && (
        <div className="mb-4 rounded-lg bg-green-50 p-4 text-sm text-green-800 dark:bg-green-950 dark:text-green-300">
          ✅ Key created — copy it now, it can't be retrieved again.
          <code className="mt-2 block break-all rounded bg-white/60 p-2 dark:bg-black/30">{secret}</code>
        </div>
      )}

      {canManage ? (
        <form onSubmit={submit} className="mb-6 flex flex-wrap items-end gap-3 rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
          <label className="flex flex-1 flex-col gap-1 text-sm"><span className="text-slate-500">Label</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={name} onChange={(e) => setName(e.target.value)} required /></label>
          <button disabled={create.isPending} className="rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white hover:bg-indigo-700 disabled:opacity-50">{create.isPending ? 'Generating…' : 'Generate key'}</button>
        </form>
      ) : (
        <div className="mb-6 rounded-lg bg-amber-50 p-3 text-sm text-amber-700 dark:bg-amber-950 dark:text-amber-300">Your role ({role}) cannot manage API keys.</div>
      )}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
        <table className="w-full text-sm">
          <thead className="bg-slate-50 text-left text-xs uppercase text-slate-500 dark:bg-slate-800/50">
            <tr><th className="px-4 py-3">Label</th><th className="px-4 py-3">Prefix</th><th className="px-4 py-3">Last used</th><th className="px-4 py-3">Status</th><th className="px-4 py-3"></th></tr>
          </thead>
          <tbody>
            {isLoading && <tr><td colSpan={5} className="px-4 py-6 text-slate-500">Loading…</td></tr>}
            {keys?.map((k) => (
              <tr key={k.id} className="border-t border-slate-100 dark:border-slate-800">
                <td className="px-4 py-3 font-semibold">{k.name}</td>
                <td className="px-4 py-3 font-mono text-xs text-slate-500">{k.keyPrefix}…</td>
                <td className="px-4 py-3 text-slate-500">{k.lastUsedAt ? new Date(k.lastUsedAt).toLocaleString() : 'never'}</td>
                <td className="px-4 py-3">{k.revokedAt ? <span className="rounded-full bg-slate-200 px-2 py-0.5 text-xs dark:bg-slate-700">revoked</span> : <span className="rounded-full bg-indigo-100 px-2 py-0.5 text-xs text-indigo-700 dark:bg-slate-800 dark:text-indigo-300">active</span>}</td>
                <td className="px-4 py-3 text-right">{canManage && !k.revokedAt && <button onClick={() => revoke.mutate(k.id)} className="rounded-lg bg-red-600 px-3 py-1 text-xs font-semibold text-white hover:bg-red-700">Revoke</button>}</td>
              </tr>
            ))}
            {keys?.length === 0 && <tr><td colSpan={5} className="px-4 py-6 text-slate-500">No API keys.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
}
