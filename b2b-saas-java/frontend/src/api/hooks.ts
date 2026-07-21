import { useQuery } from '@tanstack/react-query';
import { useAuth } from '../context/AuthContext';
import { request } from './client';

export interface Project {
  id: string;
  name: string;
  description: string;
  status: string;
  createdAt: string;
}

export interface Membership {
  id: string;
  email: string;
  fullName: string;
  role: string;
  status: string;
}

export interface Invitation {
  id: string;
  email: string;
  role: string;
  status: string;
  expiresAt: string;
  createdAt: string;
  inviteUrl: string | null;
}

export interface ApiKey {
  id: string;
  name: string;
  keyPrefix: string;
  lastUsedAt: string | null;
  createdAt: string;
  revokedAt: string | null;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
}

export interface TenantInfo {
  id: string;
  name: string;
  slug: string;
  planTier: string;
  status: string;
}

export interface SubscriptionInfo {
  planTier: string;
  status: string;
  currentPeriodEnd: string | null;
}

export interface Profile {
  userId: string;
  email: string;
  fullName: string;
  mfaEnabled: boolean;
}

/** Tenant-scoped queries include the active tenant id in the key so they
 *  automatically refetch when the user switches tenants. */
const useTenantKey = () => {
  const { user } = useAuth();
  return user?.activeTenantId ?? 'none';
};

export const useTenant = () => {
  const tid = useTenantKey();
  return useQuery({ queryKey: ['tenant', tid], queryFn: () => request<TenantInfo>({ url: '/tenants/current' }) });
};

export const useProjects = () => {
  const tid = useTenantKey();
  return useQuery({
    queryKey: ['projects', tid],
    queryFn: async () => (await request<Page<Project>>({ url: '/projects', params: { size: 100 } })).content,
  });
};

export const useMembers = () => {
  const tid = useTenantKey();
  return useQuery({ queryKey: ['members', tid], queryFn: () => request<Membership[]>({ url: '/memberships' }) });
};

export const useInvitations = () => {
  const tid = useTenantKey();
  return useQuery({ queryKey: ['invitations', tid], queryFn: () => request<Invitation[]>({ url: '/invitations' }) });
};

export const useApiKeys = () => {
  const tid = useTenantKey();
  return useQuery({ queryKey: ['api-keys', tid], queryFn: () => request<ApiKey[]>({ url: '/api-keys' }) });
};

export const useSubscription = () => {
  const tid = useTenantKey();
  return useQuery({
    queryKey: ['subscription', tid],
    queryFn: () => request<SubscriptionInfo>({ url: '/billing/subscription' }),
  });
};

export const useProfile = () =>
  useQuery({ queryKey: ['profile'], queryFn: () => request<Profile>({ url: '/account/profile' }) });
