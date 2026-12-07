import React, { createContext, useCallback, useEffect, useState } from 'react';
import api from '../services/api';

export const AuthContext = createContext(null);

function readStoredUser() {
  try {
    const raw = sessionStorage.getItem('olp_user') || localStorage.getItem('olp_user');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(readStoredUser);
  const [token, setToken] = useState(
    () => sessionStorage.getItem('olp_token') || localStorage.getItem('olp_token') || null
  );
  const [loading, setLoading] = useState(Boolean(token));

  const persistAuth = useCallback((authPayload) => {
    const userObj = {
      userId: authPayload.userId,
      email: authPayload.email,
      role: authPayload.role,
      fullName: authPayload.fullName,
      learnerId: authPayload.learnerId,
      instructorId: authPayload.instructorId
    };
    sessionStorage.setItem('olp_token', authPayload.token);
    sessionStorage.setItem('olp_user', JSON.stringify(userObj));
    setToken(authPayload.token);
    setUser(userObj);
    return userObj;
  }, []);

  const logout = useCallback(() => {
    sessionStorage.removeItem('olp_token');
    sessionStorage.removeItem('olp_user');
    localStorage.removeItem('olp_token');
    localStorage.removeItem('olp_user');
    setToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    let active = true;
    api.get('/auth/me')
      .then((res) => {
        if (!active) return;
        setUser(res.data);
        sessionStorage.setItem('olp_user', JSON.stringify(res.data));
      })
      .catch(() => {
        if (!active) return;
        logout();
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [token, logout]);

  const login = async (email, password) => {
    const res = await api.post('/auth/login', { email, password });
    return persistAuth(res.data);
  };

  const register = async (payload) => {
    const res = await api.post('/auth/register', payload);
    return persistAuth(res.data);
  };

  return (
    <AuthContext.Provider value={{ user, token, loading, isAuthenticated: Boolean(token && user), login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}
