"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import type { ReactNode } from "react";
import { apiFetch, bootstrapCsrf } from "@/lib/api";
import type { User } from "@/types";

interface AuthData {
  user: User;
  expiresInSeconds: number;
}

interface SessionContextValue {
  user: User | null;
  loading: boolean;
  error: string | null;
  login: (email: string, password: string) => Promise<void>;
  register: (name: string, email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  forgotPassword: (email: string) => Promise<void>;
  clearError: () => void;
}

const SessionContext = createContext<SessionContextValue | null>(null);

export function SessionProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        await bootstrapCsrf();
        // O backend renova automaticamente o access token expirado via refresh (rotação).
        const session = await apiFetch<User | null>("/auth/session");
        if (active) setUser(session);
      } catch {
        if (active) setUser(null);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => { active = false; };
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    setError(null);
    const result = await apiFetch<AuthData>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    });
    setUser(result.user);
  }, []);

  const register = useCallback(async (name: string, email: string, password: string) => {
    setError(null);
    await apiFetch<User>("/auth/register", {
      method: "POST",
      body: JSON.stringify({ name, email, password, taxRegime: "MEI" }),
    });
    // O cadastro não cria sessão; autentica em seguida com as mesmas credenciais.
    const result = await apiFetch<AuthData>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    });
    setUser(result.user);
  }, []);

  const logout = useCallback(async () => {
    try {
      await apiFetch<null>("/auth/logout", { method: "POST" });
    } finally {
      setUser(null);
    }
  }, []);

  const forgotPassword = useCallback(async (email: string) => {
    setError(null);
    await apiFetch<null>("/auth/forgot-password", {
      method: "POST",
      body: JSON.stringify({ email }),
    });
  }, []);

  const value = useMemo<SessionContextValue>(
    () => ({ user, loading, error, login, register, logout, forgotPassword, clearError: () => setError(null) }),
    [user, loading, error, login, register, logout, forgotPassword],
  );

  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}

export function useSession(): SessionContextValue {
  const context = useContext(SessionContext);
  if (!context) throw new Error("useSession deve ser usado dentro de SessionProvider");
  return context;
}
