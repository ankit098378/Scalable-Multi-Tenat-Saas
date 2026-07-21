import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';

const navItems = [
  { to: '/', label: 'Dashboard', end: true },
  { to: '/projects', label: 'Projects' },
  { to: '/members', label: 'Members' },
  { to: '/api-keys', label: 'API Keys' },
  { to: '/billing', label: 'Billing' },
  { to: '/settings', label: 'Settings' },
];

export default function Layout() {
  const { user, role, logout, switchTenant } = useAuth();
  const { theme, toggle } = useTheme();
  const navigate = useNavigate();

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `rounded-lg px-3 py-2 text-sm font-medium ${
      isActive
        ? 'bg-indigo-50 text-indigo-700 dark:bg-slate-800 dark:text-indigo-300'
        : 'text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'
    }`;

  return (
    <div className="flex min-h-screen">
      <aside className="flex w-60 shrink-0 flex-col border-r border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
        <div className="px-5 py-5 text-lg font-bold">⚡ Acme SaaS</div>
        <nav className="flex flex-col gap-1 px-3">
          {navItems.map((n) => (
            <NavLink key={n.to} to={n.to} end={n.end} className={linkClass}>
              {n.label}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto px-5 py-4">
          <p className="text-xs text-slate-500">Signed in as</p>
          <p className="truncate text-sm font-semibold">{user?.email}</p>
          <button
            onClick={() => { logout(); navigate('/login'); }}
            className="mt-3 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm dark:border-slate-700"
          >
            Sign out
          </button>
        </div>
      </aside>

      <main className="flex-1 overflow-y-auto">
        <header className="flex items-center justify-end gap-3 border-b border-slate-200 px-8 py-4 dark:border-slate-800">
          <button
            onClick={toggle}
            className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm dark:border-slate-700"
          >
            {theme === 'dark' ? '☀️ Light' : '🌙 Dark'}
          </button>
          {user && user.tenants.length > 0 && (
            <select
              value={user.activeTenantId ?? ''}
              onChange={(e) => switchTenant(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm dark:border-slate-700 dark:bg-slate-900"
            >
              {user.tenants.map((t) => (
                <option key={t.id} value={t.id}>{t.name} · {t.role}</option>
              ))}
            </select>
          )}
          <span className="rounded-full bg-indigo-100 px-3 py-1 text-xs font-semibold capitalize text-indigo-700 dark:bg-slate-800 dark:text-indigo-300">
            {role ?? '—'}
          </span>
        </header>
        <div className="p-8">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
