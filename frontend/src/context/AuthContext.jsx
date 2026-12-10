import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authService } from '../services';
import { tokenStore } from '../services/api';

const AuthContext = createContext(null);

export const ROLE_HOME = { CUSTOMER: '/dashboard', OWNER: '/owner', ADMIN: '/admin' };

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (tokenStore.get() ? tokenStore.getUser() : null));
  const [expired, setExpired] = useState(false);

  const persist = useCallback((response) => {
    tokenStore.set(response.token);
    tokenStore.setUser(response.user);
    setUser(response.user);
    setExpired(false);
    return response.user;
  }, []);

  const login = useCallback(async (email, password) => persist(await authService.login({ email, password })), [persist]);
  const register = useCallback(async (payload) => persist(await authService.register(payload)), [persist]);

  const logout = useCallback(() => {
    tokenStore.clear();
    setUser(null);
  }, []);

  const updateUser = useCallback((next) => {
    tokenStore.setUser(next);
    setUser(next);
  }, []);

  // the API client fires this when a token is rejected (expired token or deactivated account)
  useEffect(() => {
    const onExpired = () => {
      setUser(null);
      setExpired(true);
    };
    window.addEventListener('arusuvai:session-expired', onExpired);
    return () => window.removeEventListener('arusuvai:session-expired', onExpired);
  }, []);

  // re-check the stored session with the server once on start-up
  useEffect(() => {
    if (!tokenStore.get()) return;
    authService.profile().then(updateUser).catch(() => {});
  }, [updateUser]);

  const value = useMemo(
    () => ({ user, login, register, logout, updateUser, expired, clearExpired: () => setExpired(false) }),
    [user, login, register, logout, updateUser, expired],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}
