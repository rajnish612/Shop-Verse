import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from "react";
import api from "../../shared/services/api";
import type { User } from "../../shared/types";
import axios from "axios";
import { cartApis } from "../../shared/services/cart";

interface AuthContextType {
  user: User | null;
  loading: boolean;
  refreshUser: () => Promise<User>;
  refreshCartCount: () => Promise<void>;
  updateUser: (updatedUser: User) => void;
}

const AuthContext = createContext<AuthContextType | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshUser = useCallback(async () => {
    try {
      const response = await api.get<User>("/auth/me");
      const itemsCount = await cartApis.getItemsCount();
      const data = { ...response.data, cartItemsCount: itemsCount };
      setUser(data);
      return data;
    } catch (error) {
      if (axios.isAxiosError(error) && error.response?.status === 401) {
        setUser(null);
      }

      throw error;
    }
  }, []);
  const refreshCartCount = useCallback(async () => {
    if (!user) return;

    const itemsCount = await cartApis.getItemsCount();

    setUser((prev) => (prev ? { ...prev, cartItemsCount: itemsCount } : null));
  }, [user]);
  const updateUser = useCallback((updatedUser: User) => {
    setUser((prev) =>
      prev
        ? {
            ...prev,
            ...updatedUser,
            cartItemsCount: prev.cartItemsCount,
          }
        : null,
    );
  }, []);
  useEffect(() => {
    refreshUser()
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [refreshUser]);
  useEffect(() => {
    const handleUnauthorized = () => {
      setUser(null);
    };

    window.addEventListener("auth:unauthorized", handleUnauthorized);

    return () => {
      window.removeEventListener("auth:unauthorized", handleUnauthorized);
    };
  }, []);
  return (
    <AuthContext.Provider
      value={{ user, loading, refreshUser, refreshCartCount, updateUser }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error("useAuth must be used within AuthProvider");
  }

  return context;
}
