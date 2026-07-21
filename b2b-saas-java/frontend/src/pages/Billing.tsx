import { useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { request } from '../api/client';
import { useSubscription } from '../api/hooks';
import { useAuth } from '../context/AuthContext';

interface CheckoutResult {
  url: string | null;
  message: string | null;
}

const PLANS = [
  { id: 'FREE', name: 'Free', price: '$0', features: ['100 req/min', '3 members', 'Community support'] },
  { id: 'PRO', name: 'Pro', price: '$49', features: ['1,000 req/min', 'Unlimited members', 'Email support', 'Audit logs'] },
  { id: 'ENTERPRISE', name: 'Enterprise', price: 'Custom', features: ['10,000 req/min', 'SSO / SAML', 'Dedicated support', 'SLA'] },
];

export default function Billing() {
  const { role } = useAuth();
  const canManage = ['OWNER', 'BILLING_ADMIN'].includes(role ?? '');
  const { data: subscription } = useSubscription();
  const [message, setMessage] = useState('');

  const checkout = useMutation({
    mutationFn: (plan: string) => request<CheckoutResult>({ url: '/billing/checkout', method: 'post', data: { plan } }),
    onSuccess: (r) => {
      if (r.url) {
        window.location.href = r.url;
      } else {
        setMessage(r.message ?? 'Done.');
      }
    },
    onError: (e) => setMessage(e instanceof Error ? e.message : 'Failed to start checkout'),
  });

  return (
    <div>
      <h1 className="mb-2 text-2xl font-bold">Billing</h1>
      <p className="mb-6 text-sm text-slate-500">
        Current plan: <span className="font-semibold capitalize">{subscription?.planTier ?? '—'}</span> · status {subscription?.status ?? '—'}
      </p>

      {message && <div className="mb-6 rounded-lg bg-indigo-50 p-3 text-sm text-indigo-700 dark:bg-slate-800 dark:text-indigo-300">{message}</div>}
      {!canManage && <div className="mb-6 rounded-lg bg-amber-50 p-3 text-sm text-amber-700 dark:bg-amber-950 dark:text-amber-300">Only owners and billing admins can change the plan.</div>}

      <div className="grid gap-6 lg:grid-cols-3">
        {PLANS.map((plan) => {
          const isCurrent = subscription?.planTier === plan.id;
          return (
            <div key={plan.id} className={`rounded-xl border-2 p-6 ${isCurrent ? 'border-indigo-500 bg-white dark:bg-slate-900' : 'border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900'}`}>
              <h2 className="text-lg font-bold">{plan.name}</h2>
              <div className="mt-1 text-3xl font-bold">{plan.price}<span className="text-sm font-normal text-slate-500">/mo</span></div>
              <ul className="mt-4 mb-6 space-y-2 text-sm text-slate-600 dark:text-slate-300">
                {plan.features.map((f) => <li key={f}>✓ {f}</li>)}
              </ul>
              {isCurrent ? (
                <button disabled className="w-full rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-500 dark:border-slate-700">Current plan</button>
              ) : canManage ? (
                <button onClick={() => { setMessage(''); checkout.mutate(plan.id); }} disabled={checkout.isPending} className="w-full rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50">
                  {checkout.isPending ? 'Redirecting…' : plan.id === 'FREE' ? 'Downgrade' : 'Upgrade'}
                </button>
              ) : null}
            </div>
          );
        })}
      </div>
      <p className="mt-6 text-xs text-slate-500">Stripe is optional in dev. Set <code>STRIPE_SECRET_KEY</code>, <code>STRIPE_WEBHOOK_SECRET</code>, and price IDs to enable live checkout.</p>
    </div>
  );
}
