import { useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { request } from '../api/client';
import { useProjects } from '../api/hooks';
import { useAuth } from '../context/AuthContext';

export default function Projects() {
  const { role } = useAuth();
  const canManage = ['OWNER', 'ADMIN', 'MEMBER'].includes(role ?? '');
  const { data: projects, isLoading } = useProjects();
  const qc = useQueryClient();
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [error, setError] = useState('');

  const create = useMutation({
    mutationFn: (data: { name: string; description: string }) =>
      request({ url: '/projects', method: 'post', data }),
    onSuccess: () => { setName(''); setDescription(''); qc.invalidateQueries({ queryKey: ['projects'] }); },
    onError: (e) => setError(e instanceof Error ? e.message : 'Failed to create'),
  });

  const remove = useMutation({
    mutationFn: (id: string) => request({ url: `/projects/${id}`, method: 'delete' }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['projects'] }),
  });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    create.mutate({ name, description });
  };

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold">Projects</h1>
      {error && <div className="mb-4 rounded-lg bg-red-50 p-3 text-sm text-red-700 dark:bg-red-950 dark:text-red-300">{error}</div>}

      {canManage ? (
        <form onSubmit={submit} className="mb-6 flex flex-wrap items-end gap-3 rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
          <label className="flex flex-col gap-1 text-sm"><span className="text-slate-500">Name</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={name} onChange={(e) => setName(e.target.value)} required /></label>
          <label className="flex flex-col gap-1 text-sm"><span className="text-slate-500">Description</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={description} onChange={(e) => setDescription(e.target.value)} /></label>
          <button disabled={create.isPending} className="rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white hover:bg-indigo-700 disabled:opacity-50">{create.isPending ? 'Creating…' : 'Create project'}</button>
        </form>
      ) : (
        <div className="mb-6 rounded-lg bg-amber-50 p-3 text-sm text-amber-700 dark:bg-amber-950 dark:text-amber-300">Your role ({role}) cannot manage projects in this tenant.</div>
      )}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
        <table className="w-full text-sm">
          <thead className="bg-slate-50 text-left text-xs uppercase text-slate-500 dark:bg-slate-800/50">
            <tr><th className="px-4 py-3">Name</th><th className="px-4 py-3">Status</th><th className="px-4 py-3">Created</th><th className="px-4 py-3"></th></tr>
          </thead>
          <tbody>
            {isLoading && <tr><td colSpan={4} className="px-4 py-6 text-slate-500">Loading…</td></tr>}
            {projects?.map((p) => (
              <tr key={p.id} className="border-t border-slate-100 dark:border-slate-800">
                <td className="px-4 py-3"><div className="font-semibold">{p.name}</div><div className="text-xs text-slate-500">{p.description}</div></td>
                <td className="px-4 py-3 capitalize">{p.status}</td>
                <td className="px-4 py-3 text-slate-500">{new Date(p.createdAt).toLocaleDateString()}</td>
                <td className="px-4 py-3 text-right">{canManage && <button onClick={() => remove.mutate(p.id)} className="rounded-lg bg-red-600 px-3 py-1 text-xs font-semibold text-white hover:bg-red-700">Delete</button>}</td>
              </tr>
            ))}
            {projects?.length === 0 && <tr><td colSpan={4} className="px-4 py-6 text-slate-500">No projects yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
}
