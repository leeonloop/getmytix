import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { api, tokenStore } from '../lib/api';
import type { User } from '../types';

/**
 * Auth state. JWT + user snapshot live in localStorage so a refresh keeps the
 * session; on boot we re-validate with GET /api/auth/me when a real token exists.
 */
interface AuthCtx {
  user: User | null;
  login: (email: string, password: string) => Promise<User>;
  register: (name: string, email: string, password: string) => Promise<User>;
  logout: () => void;
}
const Ctx = createContext<AuthCtx | null>(null);
const USER_KEY = 'getmytix_user';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(() => {
    try { return JSON.parse(localStorage.getItem(USER_KEY) || 'null'); } catch { return null; }
  });

  const persist = (token: string, u: User) => {
    tokenStore.set(token);
    localStorage.setItem(USER_KEY, JSON.stringify(u));
    setUser(u);
  };

  useEffect(() => {
    // Validate a stored real JWT; mock tokens simply keep the stored snapshot.
    const token = tokenStore.get();
    if (token && !token.startsWith('mock-')) {
      api.me().then((u) => { setUser(u); localStorage.setItem(USER_KEY, JSON.stringify(u)); }).catch(() => { /* keep snapshot; API layer handles demo fallback */ });
    }
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const res = await api.login(email, password);
    persist(res.token, res.user);
    return res.user;
  }, []);

  const register = useCallback(async (name: string, email: string, password: string) => {
    const res = await api.register(name, email, password);
    persist(res.token, res.user);
    return res.user;
  }, []);

  const logout = useCallback(() => {
    tokenStore.clear();
    localStorage.removeItem(USER_KEY);
    setUser(null);
  }, []);

  return <Ctx.Provider value={{ user, login, register, logout }}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const ctx = useContext(Ctx);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}
