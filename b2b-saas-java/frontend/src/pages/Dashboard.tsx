import type { ReactNode } from 'react';
import { useMembers, useProjects, useTenant } from '../api/hooks';
import { useAuth } from '../context/AuthContext';

function Stat({ label, value, sub }: { label: string; value: ReactNode; sub?: string }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
      <div className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</div>
      <div className="mt-1 text-2xl font-bold">{value}</div>
      {sub && <div className="text-xs text-slate-500">{sub}</div>}
    </div>
  );
}

export default function Dashboard() {
  const { role } = useAuth();
  const { data: tenant } = useTenant();
  const { data: projects } = useProjects();
  const { data: members } = useMembers();

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold">Dashboard</h1>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Stat label="Active Tenant" value={tenant?.name ?? '—'} sub={tenant?.slug} />
        <Stat label="Your Role" value={<span className="capitalize">{role ?? '—'}</span>} />
        <Stat label="Plan" value={<span className="capitalize">{tenant?.planTier ?? '—'}</span>} />
        <Stat label="Projects" value={projects?.length ?? 0} />
        <Stat label="Members" value={members?.length ?? 0} />
      </div>
    </div>
  );
}
