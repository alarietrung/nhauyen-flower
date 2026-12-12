import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { apiRequest } from '../api/client';

const AppContext = createContext(null);

export function AppProvider({ children }) {
  const [user, setUser] = useState(null);
  const [authLoaded, setAuthLoaded] = useState(false);
  const [cart, setCart] = useState({ items: [], totalQuantity: 0, totalAmount: 0 });
  const [categories, setCategories] = useState([]);
  const [shopPhone, setShopPhone] = useState('0900000000');
  const [toast, setToast] = useState(null);
  const toastTimerRef = useRef(null);

  const showToast = useCallback((message, type = 'success') => {
    setToast({ message, type });
    if (toastTimerRef.current) {
      clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = setTimeout(() => {
      setToast(null);
    }, 2600);
  }, []);

  const refreshUser = useCallback(async () => {
    try {
      const data = await apiRequest('/api/auth/me');
      setUser(data?.authenticated ? data.user : null);
      return data?.authenticated ? data.user : null;
    } catch {
      setUser(null);
      return null;
    } finally {
      setAuthLoaded(true);
    }
  }, []);

  const refreshCart = useCallback(async () => {
    try {
      const data = await apiRequest('/api/cart');
      setCart({
        items: data.items || [],
        totalQuantity: data.totalQuantity || 0,
        totalAmount: data.totalAmount || 0,
      });
    } catch {
      // ignore initial cart load error
    }
  }, []);

  const refreshCategories = useCallback(async () => {
    try {
      const data = await apiRequest('/api/categories');
      setCategories(Array.isArray(data) ? data : []);
    } catch {
      setCategories([]);
    }
  }, []);

  useEffect(() => {
    refreshUser();
    refreshCart();
    refreshCategories();
    apiRequest('/api/config')
      .then((cfg) => {
        if (cfg?.shopPhone) setShopPhone(cfg.shopPhone);
      })
      .catch(() => {});
  }, [refreshUser, refreshCart, refreshCategories]);

  const addToCart = useCallback(async (productId) => {
    try {
      const data = await apiRequest(`/api/cart/items/${productId}`, { method: 'POST' });
      setCart({
        items: data.items || [],
        totalQuantity: data.totalQuantity || 0,
        totalAmount: data.totalAmount || 0,
      });
      showToast(data.message || 'Đã thêm sản phẩm vào giỏ hàng!');
      return true;
    } catch (err) {
      showToast(err.message || 'Không thể thêm vào giỏ hàng.', 'error');
      return false;
    }
  }, [showToast]);

  const updateCartQty = useCallback(async (productId, quantity) => {
    const data = await apiRequest(`/api/cart/items/${productId}`, {
      method: 'PUT',
      body: { quantity },
    });
    setCart({
      items: data.items || [],
      totalQuantity: data.totalQuantity || 0,
      totalAmount: data.totalAmount || 0,
    });
  }, []);

  const removeCartItem = useCallback(async (productId) => {
    const data = await apiRequest(`/api/cart/items/${productId}`, { method: 'DELETE' });
    setCart({
      items: data.items || [],
      totalQuantity: data.totalQuantity || 0,
      totalAmount: data.totalAmount || 0,
    });
    showToast('Đã xóa sản phẩm khỏi giỏ hàng.');
  }, [showToast]);

  const clearCart = useCallback(async () => {
    const data = await apiRequest('/api/cart', { method: 'DELETE' });
    setCart({
      items: data.items || [],
      totalQuantity: data.totalQuantity || 0,
      totalAmount: data.totalAmount || 0,
    });
  }, []);

  const logout = useCallback(async () => {
    await apiRequest('/api/auth/logout', { method: 'POST' });
    setUser(null);
    showToast('Đăng xuất thành công!');
  }, [showToast]);

  return (
    <AppContext.Provider
      value={{
        user,
        authLoaded,
        cart,
        categories,
        shopPhone,
        toast,
        showToast,
        addToCart,
        updateCartQty,
        removeCartItem,
        clearCart,
        refreshCart,
        refreshUser,
        refreshCategories,
        logout,
      }}
    >
      {children}
    </AppContext.Provider>
  );
}

export function useApp() {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp must be used inside AppProvider');
  return ctx;
}
