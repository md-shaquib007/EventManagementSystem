import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { authApi } from '../services/api';
import type { User } from '../types';
import {
  DEMO_USERS,
  getDemoRegisteredAccounts,
  isOfflineFallbackError,
  saveDemoRegisteredAccount,
} from '../utils/demoStore';

interface AuthContextType {
  user: User | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (data: { email: string; password: string; firstName: string; lastName: string }) => Promise<void>;
  logout: () => void;
  isAdmin: boolean;
  isOperator: boolean;
  isStudent: boolean;
}

const AuthContext = createContext<AuthContextType | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem('accessToken');
    if (token === 'mock-demo-token') {
      try {
        const stored = localStorage.getItem('ceoms_demo_user');
        if (stored) {
          setUser(JSON.parse(stored));
        } else {
          localStorage.removeItem('accessToken');
        }
      } catch {
        localStorage.removeItem('accessToken');
      }
      setLoading(false);
      return;
    }

    if (token) {
      authApi.me()
        .then((res) => setUser(res.data.data))
        .catch(() => {
          localStorage.removeItem('accessToken');
          localStorage.removeItem('refreshToken');
          localStorage.removeItem('ceoms_demo_user');
        })
        .finally(() => setLoading(false));
    } else {
      setLoading(false);
    }
  }, []);

  const login = async (email: string, password: string) => {
    const normalizedEmail = email.trim().toLowerCase();
    try {
      const res = await authApi.login(normalizedEmail, password);
      const { accessToken, refreshToken, user: loggedUser } = res.data.data;
      localStorage.setItem('accessToken', accessToken);
      localStorage.setItem('refreshToken', refreshToken);
      localStorage.removeItem('ceoms_demo_user');
      setUser(loggedUser);
    } catch (err: any) {
      if (isOfflineFallbackError(err)) {
        const match = DEMO_USERS[normalizedEmail] || getDemoRegisteredAccounts()[normalizedEmail];
        if (match && match.password === password) {
          localStorage.setItem('accessToken', 'mock-demo-token');
          localStorage.setItem('ceoms_demo_user', JSON.stringify(match.user));
          setUser(match.user);
          return;
        }
        if (match && match.password !== password) {
          throw { response: { status: 401, data: { message: 'Invalid email or password' } } };
        }
        throw {
          response: {
            status: 401,
            data: { message: 'Invalid credentials or offline demo mode: use a demo account or register first.' },
          },
        };
      }
      throw err;
    }
  };

  const register = async (data: { email: string; password: string; firstName: string; lastName: string }) => {
    const normalizedEmail = data.email.trim().toLowerCase();
    try {
      const res = await authApi.register({ ...data, email: normalizedEmail });
      const { accessToken, refreshToken, user: newUser } = res.data.data;
      localStorage.setItem('accessToken', accessToken);
      localStorage.setItem('refreshToken', refreshToken);
      localStorage.removeItem('ceoms_demo_user');
      setUser(newUser);
    } catch (err: any) {
      if (isOfflineFallbackError(err)) {
        const existing = DEMO_USERS[normalizedEmail] || getDemoRegisteredAccounts()[normalizedEmail];
        if (existing) {
          throw { response: { status: 409, data: { message: 'An account with this email already exists' } } };
        }
        const mockStudent: User = {
          id: Date.now(),
          email: normalizedEmail,
          firstName: data.firstName.trim(),
          lastName: data.lastName.trim(),
          fullName: `${data.firstName.trim()} ${data.lastName.trim()}`,
          departmentId: 1,
          departmentName: 'Computer Science',
          roles: ['STUDENT'],
          active: true,
          emailVerified: true,
        };
        saveDemoRegisteredAccount(normalizedEmail, data.password, mockStudent);
        localStorage.setItem('accessToken', 'mock-demo-token');
        localStorage.setItem('ceoms_demo_user', JSON.stringify(mockStudent));
        setUser(mockStudent);
        return;
      }
      throw err;
    }
  };

  const logout = () => {
    const token = localStorage.getItem('accessToken');
    if (token && token !== 'mock-demo-token') {
      authApi.logout().catch(() => {});
    }
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('ceoms_demo_user');
    setUser(null);
  };

  const roles = user?.roles || [];
  return (
    <AuthContext.Provider value={{
      user, loading, login, register, logout,
      isAdmin: roles.includes('SUPER_ADMIN'),
      isOperator: roles.includes('OPERATOR'),
      isStudent: roles.includes('STUDENT'),
    }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
};
