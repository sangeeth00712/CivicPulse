import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi, ensureCsrfToken, userApi } from '../services/api';

const AuthContext = createContext(null);

export function getHomePathForRole(role) {
  switch (role) {
    case 'ADMIN':
      return '/admin';
    case 'WORKER':
      return '/worker';
    case 'CITIZEN':
    default:
      return '/citizen';
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const refreshProfile = useCallback(async () => {
    try {
      await ensureCsrfToken();
      const profile = await userApi.getProfile();
      setUser(profile);
      return profile;
    } catch {
      setUser(null);
      return null;
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshProfile();
  }, [refreshProfile]);

  const login = async (credentials) => {
    const profile = await authApi.login(credentials);
    setUser(profile);
    return profile;
  };

  const register = async (payload) => {
    const profile = await authApi.register(payload);
    setUser(profile);
    return profile;
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } finally {
      setUser(null);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAuthenticated: Boolean(user),
        login,
        register,
        logout,
        refreshProfile,
        setUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
