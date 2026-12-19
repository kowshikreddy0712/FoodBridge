import React, { createContext, useContext, useEffect, useState } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [organization, setOrganization] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadMe = async () => {
    const token = localStorage.getItem('fb_access_token');
    if (!token) {
      setLoading(false);
      return;
    }
    try {
      const res = await api.get('/auth/me');
      setUser(res.data.user);
      setOrganization(res.data.organization);
    } catch {
      localStorage.removeItem('fb_access_token');
      localStorage.removeItem('fb_refresh_token');
      setUser(null);
      setOrganization(null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMe();
  }, []);

  const login = async (email, password) => {
    const res = await api.post('/auth/login', { email, password });
    localStorage.setItem('fb_access_token', res.data.accessToken);
    localStorage.setItem('fb_refresh_token', res.data.refreshToken);
    setUser(res.data.user);
    setOrganization(res.data.organization);
    return res.data;
  };

  const register = async (payload) => {
    const res = await api.post('/auth/register', payload);
    localStorage.setItem('fb_access_token', res.data.accessToken);
    localStorage.setItem('fb_refresh_token', res.data.refreshToken);
    setUser(res.data.user);
    setOrganization(res.data.organization);
    return res.data;
  };

  const logout = async () => {
    const refreshToken = localStorage.getItem('fb_refresh_token');
    try {
      await api.post('/auth/logout', { refreshToken });
    } catch {
      // ignore logout network errors
    }
    localStorage.removeItem('fb_access_token');
    localStorage.removeItem('fb_refresh_token');
    setUser(null);
    setOrganization(null);
  };

  return (
    <AuthContext.Provider value={{ user, organization, loading, login, register, logout, refreshMe: loadMe }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
