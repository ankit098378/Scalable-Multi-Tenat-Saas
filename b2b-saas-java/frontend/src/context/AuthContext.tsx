import { createContext, useContext, useState, type ReactNode } from 'react';
import { request } from '../api/client';

export interface TenantSummary {
  id: string;
  name: string;
  slug: string;
  role: string;
}

export interface AuthUser {
  token: string;
  userId: string;
  email: string;
  activeTenantId: string | null;
  tenants: TenantSummary[];
}

interface LoginResponse {
  token: string;
  userId: string;
  email: string;
  defaultTenantId: string | null;
  tenants: TenantSummary[];
}

interface AuthContextValue {
  user: AuthUser | null;
  role: string | null;
  login: (email: string, password: string) => Promise<void>;
  register: (payload: RegisterPayload) => Promise<void>;
  logout: () => void;
  switchTenant: (tenantId: string) => void;
}

export interface RegisterPayload {
  email: string;
  password: string;
  fullName: string;
  tenantName?: string;
  slug?: string;
  invitationToken?: string;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function loadUser(): AuthUser | null {
  const token = localStorage.getItem('token');
  const userId = localStorage.getItem('userId');
  const email = localStorage.getItem('email');
  const activeTenantId = localStorage.getItem('activeTenantId');
  const tenants = localStorage.getItem('tenants');
  if (!token || !userId) return null;
  return {
    token,
    userId,
    email: email ?? '',
    activeTenantId,
    tenants: tenants ? JSON.parse(tenants) : [],
  };
}

function persistUser(data: LoginResponse) {
  localStorage.setItem('token', data.token);
  localStorage.setItem('userId', data.userId);
  localStorage.setItem('email', data.email);
  localStorage.setItem('tenants', JSON.stringify(data.tenants));
  if (data.defaultTenantId) {
    localStorage.setItem('activeTenantId', data.defaultTenantId);
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(loadUser);

  const login = async (email: string, password: string) => {
    const data = await request<LoginResponse>({
      url: '/auth/login',
      method: 'post',
      data: { email, password },
    });
    persistUser(data);
    setUser({
      token: data.token,
      userId: data.userId,
      email: data.email,
      activeTenantId: data.defaultTenantId,
      tenants: data.tenants,
    });
  };

  const register = async (payload: RegisterPayload) => {
    const data = await request<LoginResponse>({
      url: '/auth/register',
      method: 'post',
      data: payload,
    });
    persistUser(data);
    setUser({
      token: data.token,
      userId: data.userId,
      email: data.email,
      activeTenantId: data.defaultTenantId,
      tenants: data.tenants,
    });
  };

  const logout = () => {
    localStorage.clear();
    setUser(null);
  };

  const switchTenant = (tenantId: string) => {
    localStorage.setItem('activeTenantId', tenantId);
    setUser((prev) => (prev ? { ...prev, activeTenantId: tenantId } : prev));
  };

  const role =
    user?.tenants.find((t) => t.id === user.activeTenantId)?.role ?? null;

  return (
    <AuthContext.Provider value={{ user, role, login, register, logout, switchTenant }}>
      {children}
    </AuthContext.Provider>
  );
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
