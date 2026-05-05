import { createContext, useCallback, useContext, useEffect, useState, ReactNode } from 'react';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import api, { tokenStorage } from '../services/axiosInstance';
import type { LoginRequest, LoginResponse, UserRole, ApiResponse } from '../types';
import { useIdleLogout } from '../hooks/useIdleLogout';

// Keep in sync with backend `app.security.idle-timeout-minutes`.
const IDLE_TIMEOUT_MS = 30 * 60 * 1000;
const IDLE_WARN_BEFORE_MS = 60 * 1000;

interface AuthState {
  userId: number | null;
  name: string | null;
  email: string | null;
  role: UserRole | null;
  vendorId: number | null;
}

interface AuthCtx extends AuthState {
  isAuthenticated: boolean;
  loading: boolean;
  login: (req: LoginRequest) => Promise<LoginResponse>;
  logout: () => Promise<void>;
  hasRole: (...roles: UserRole[]) => boolean;
}

const AuthContext = createContext<AuthCtx | null>(null);
const USER_KEY = 'vms_user';

const empty: AuthState = { userId: null, name: null, email: null, role: null, vendorId: null };

export function AuthProvider({ children }: { children: ReactNode }) {
  const navigate = useNavigate();
  const [state, setState] = useState<AuthState>(() => {
    const stored = localStorage.getItem(USER_KEY);
    if (stored) {
      try { return JSON.parse(stored); } catch { return empty; }
    }
    return empty;
  });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (state.userId) localStorage.setItem(USER_KEY, JSON.stringify(state));
    else localStorage.removeItem(USER_KEY);
  }, [state]);

  async function login(req: LoginRequest): Promise<LoginResponse> {
    setLoading(true);
    try {
      const resp = await api.post<ApiResponse<LoginResponse>>('/auth/login', req);
      const data = resp.data.data;
      tokenStorage.setTokens(data.token, data.refreshToken);
      setState({
        userId: data.userId,
        name: data.name,
        email: data.email,
        role: data.role,
        vendorId: data.vendorId ?? null,
      });
      return data;
    } finally {
      setLoading(false);
    }
  }

  const logout = useCallback(async () => {
    try { await api.post('/auth/logout'); } catch { /* ignore */ }
    tokenStorage.clear();
    setState(empty);
    navigate('/login');
  }, [navigate]);

  // Auto-logout after inactivity (US-01 AC #9). Disabled when user not logged in.
  useIdleLogout({
    enabled: !!state.userId,
    timeoutMs: IDLE_TIMEOUT_MS,
    warnBeforeMs: IDLE_WARN_BEFORE_MS,
    onWarn: () => toast('You will be signed out soon due to inactivity.', { icon: '⏳' }),
    onLogout: () => {
      toast.error('Signed out due to inactivity.');
      void logout();
    },
  });

  function hasRole(...roles: UserRole[]) {
    return state.role !== null && roles.includes(state.role);
  }

  const value: AuthCtx = {
    ...state,
    isAuthenticated: !!state.userId && !!tokenStorage.getToken(),
    loading,
    login,
    logout,
    hasRole,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
