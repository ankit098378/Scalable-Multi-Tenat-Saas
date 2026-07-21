import { useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { request } from '../api/client';
import { useInvitations, useMembers, type Invitation } from '../api/hooks';
import { useAuth } from '../context/AuthContext';

export default function Members() {
  const { role } = useAuth();
  const canManage = ['OWNER', 'ADMIN'].includes(role ?? '');
  const { data: members } = useMembers();
  const { data: invitations } = useInvitations();
  const qc = useQueryClient();

  const [email, setEmail] = useState('');
  const [newRole, setNewRole] = useState('MEMBER');
  const [inviteUrl, setInviteUrl] = useState<string | null>(null);
  const [error, setError] = useState('');

  const invite = useMutation({
    mutationFn: (d: { email: string; role: string }) =>
      request<Invitation>({ url: '/invitations', method: 'post', data: d }),
    onSuccess: (inv) => {
      setInviteUrl(inv.inviteUrl);
      setEmail('');
      qc.invalidateQueries({ queryKey: ['invitations'] });
    },
    onError: (e) => setError(e instanceof Error ? e.message : 'Failed to invite'),
  });

  const revokeInvite = useMutation({
    mutationFn: (id: string) => request({ url: `/invitations/${id}`, method: 'delete' }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['invitations'] }),
  });

  const removeMember = useMutation({
    mutationFn: (id: string) => request({ url: `/memberships/${id}`, method: 'delete' }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['members'] }),
  });

  const submit = (e: FormEvent) => { e.preventDefault(); setInviteUrl(null); invite.mutate({ email, role: newRole }); };

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold">Members</h1>
      {error && <div className="mb-4 rounded-lg bg-red-50 p-3 text-sm text-red-700 dark:bg-red-950 dark:text-red-300">{error}</div>}
      {inviteUrl && (
        <div className="mb-4 rounded-lg bg-green-50 p-4 text-sm text-green-800 dark:bg-green-950 dark:text-green-300">
          ✅ Invitation created (email simulated in dev). Share this link:
          <code className="mt-2 block break-all rounded bg-white/60 p-2 dark:bg-black/30">{inviteUrl}</code>
        </div>
      )}

      {canManage ? (
        <form onSubmit={submit} className="mb-6 flex flex-wrap items-end gap-3 rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
          <label className="flex flex-1 flex-col gap-1 text-sm"><span className="text-slate-500">Email (invite by email)</span><input className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={email} onChange={(e) => setEmail(e.target.value)} required /></label>
          <label className="flex flex-col gap-1 text-sm"><span className="text-slate-500">Role</span>
            <select className="rounded-lg border border-slate-300 px-3 py-2 dark:border-slate-700 dark:bg-slate-800" value={newRole} onChange={(e) => setNewRole(e.target.value)}>
              <option>MEMBER</option><option>ADMIN</option><option>BILLING_ADMIN</option><option>GUEST</option>
            </select>
          </label>
          <button disabled={invite.isPending} className="rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white hover:bg-indigo-700 disabled:opacity-50">Send invite</button>
        </form>
      ) : (
        <div className="mb-6 rounded-lg bg-amber-50 p-3 text-sm text-amber-700 dark:bg-amber-950 dark:text-amber-300">Your role ({role}) cannot manage members.</div>
      )}

      {invitations && invitations.length > 0 && (
        <div className="mb-6 overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
          <div className="border-b border-slate-100 px-4 py-3 text-xs font-semibold uppercase text-slate-500 dark:border-slate-800">Pending invitations</div>
          <table className="w-full text-sm">
            <tbody>
              {invitations.map((i) => (
                <tr key={i.id} className="border-t border-slate-100 dark:border-slate-800">
                  <td className="px-4 py-3">{i.email}</td>
                  <td className="px-4 py-3 capitalize">{i.role}</td>
                  <td className="px-4 py-3 text-xs text-slate-500">Expires {new Date(i.expiresAt).toLocaleDateString()}</td>
                  <td className="px-4 py-3 text-right">{canManage && <button onClick={() => revokeInvite.mutate(i.id)} className="rounded-lg border border-slate-300 px-3 py-1 text-xs dark:border-slate-700">Revoke</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
        <table className="w-full text-sm">
          <thead className="bg-slate-50 text-left text-xs uppercase text-slate-500 dark:bg-slate-800/50">
            <tr><th className="px-4 py-3">Name</th><th className="px-4 py-3">Email</th><th className="px-4 py-3">Role</th><th className="px-4 py-3"></th></tr>
          </thead>
          <tbody>
            {members?.map((m) => (
              <tr key={m.id} className="border-t border-slate-100 dark:border-slate-800">
                <td className="px-4 py-3">{m.fullName}</td>
                <td className="px-4 py-3 text-slate-500">{m.email}</td>
                <td className="px-4 py-3"><span className="rounded-full bg-indigo-100 px-2 py-0.5 text-xs font-semibold capitalize text-indigo-700 dark:bg-slate-800 dark:text-indigo-300">{m.role}</span></td>
                <td className="px-4 py-3 text-right">{canManage && m.role !== 'OWNER' && <button onClick={() => removeMember.mutate(m.id)} className="rounded-lg bg-red-600 px-3 py-1 text-xs font-semibold text-white hover:bg-red-700">Remove</button>}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
