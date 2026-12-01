import React, { createContext, useContext, useState, useEffect } from 'react';
import { authAPI } from '../api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  // The server-side session is the source of truth; cached browser data is not authentication.
  useEffect(() => {
    const validateSession = async () => {
      localStorage.removeItem('agriquest_user');
      try {
        const res = await authAPI.me();
        setUser(res.data);
      } catch {
        setUser(null);
      } finally {
        setLoading(false);
      }
    };
    validateSession();
  }, []);

  const login = async (email, password) => {
    await authAPI.csrf();
    const res = await authAPI.login({ email, password });
    const u = res.data;
    setUser(u);
    return u;
  };

  const register = async (name, email, password, role) => {
    await authAPI.csrf();
    const res = await authAPI.register({ name, email, password, role });
    const u = res.data;
    setUser(u);
    return u;
  };

  const logout = async () => {
    try {
      await authAPI.logout();
    } finally {
      setUser(null);
      localStorage.removeItem('agriquest_user');
    }
  };

  const refreshUser = async () => {
    if (!user) return;
    const res = await authAPI.me();
    setUser(res.data);
    return res.data;
  };

  // Show nothing while validating session (prevents flash of stale data)
  if (loading) {
    return (
      <div style={{
        minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center',
        background: 'var(--clr-bg)', color: 'var(--clr-text-muted)', fontSize: '0.9rem'
      }}>
        Loading...
      </div>
    );
  }

  return (
    <AuthContext.Provider value={{ user, login, register, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
};
