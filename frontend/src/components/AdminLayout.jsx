import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Box,
  Home,
  Layers,
  LogOut,
  Menu,
  ShoppingBag,
  Sparkles,
  X,
} from 'lucide-react';
import { useApp } from '../context/AppContext';

export default function AdminLayout({ children }) {
  const { user, authLoaded, logout } = useApp();
  const location = useLocation();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  if (!authLoaded) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#FFFAFA] text-pink-600 font-semibold">
        Đang tải...
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  if (user.role !== 'ADMIN') {
    return <Navigate to="/403" replace />;
  }

  const handleLogout = async () => {
    await logout();
    navigate('/');
  };

  const navItems = [
    { to: '/admin/dashboard', label: 'Thống Kê', icon: BarChart3, match: '/admin/dashboard' },
    { to: '/admin/products', label: 'Sản Phẩm', icon: Box, match: '/admin/products' },
    { to: '/admin/categories', label: 'Danh Mục', icon: Layers, match: '/admin/categories' },
    { to: '/admin/orders', label: 'Đơn Hàng', icon: ShoppingBag, match: '/admin/orders' },
  ];

  return (
    <div className="flex min-h-screen bg-[#FFFAFA]">
      {/* Mobile Header */}
      <div className="md:hidden fixed top-0 left-0 right-0 z-30 bg-white border-b border-gray-100 px-4 py-3 flex items-center justify-between shadow-sm">
        <Link to="/admin/dashboard" className="flex items-center gap-2 font-heading font-bold text-pink-600 text-lg">
          <Sparkles className="w-5 h-5" /> Nhã Uyên Admin
        </Link>
        <button
          type="button"
          onClick={() => setSidebarOpen((p) => !p)}
          aria-label="Mở menu quản trị"
          className="text-gray-700 p-2 rounded-lg hover:bg-pink-50"
        >
          {sidebarOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
        </button>
      </div>

      {sidebarOpen && (
        <div
          onClick={() => setSidebarOpen(false)}
          className="fixed inset-0 bg-black/40 z-30 md:hidden"
        />
      )}

      <aside
        className={`fixed md:static inset-y-0 left-0 z-40 w-64 bg-white border-r border-gray-100 flex flex-col shadow-sm transition-transform duration-200 h-screen ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'
        }`}
      >
        <div className="h-24 flex items-center justify-center border-b border-gray-50 p-4">
          <Link to="/" className="block hover:opacity-80 transition">
            <img
              src="/images/logo.png"
              alt="Admin Panel"
              className="max-h-16 w-auto object-contain"
              onError={(e) => {
                e.currentTarget.src = 'https://placehold.co/150x50/fdf2f8/db2777?text=Admin';
              }}
            />
          </Link>
        </div>

        <nav className="flex-1 py-6 space-y-1 overflow-y-auto">
          <p className="px-6 text-xs font-bold text-gray-400 uppercase tracking-wider mb-2">Quản Lý Cửa Hàng</p>
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = location.pathname.startsWith(item.match);
            return (
              <Link
                key={item.to}
                to={item.to}
                onClick={() => setSidebarOpen(false)}
                className={`py-3 px-6 font-medium flex items-center gap-3 transition-all ${
                  active
                    ? 'bg-pink-50 text-pink-600 border-r-4 border-pink-600'
                    : 'text-gray-600 hover:bg-pink-50 hover:text-pink-600 hover:pl-7'
                }`}
              >
                <Icon className="w-5 h-5" />
                <span>{item.label}</span>
              </Link>
            );
          })}

          <p className="px-6 text-xs font-bold text-gray-400 uppercase tracking-wider mt-8 mb-2">Hệ Thống</p>
          <Link
            to="/"
            className="py-3 px-6 text-gray-600 font-medium flex items-center gap-3 hover:bg-pink-50 hover:text-pink-600 transition"
          >
            <Home className="w-5 h-5" /> Về Trang Chủ
          </Link>
        </nav>

        <div className="p-4 border-t border-gray-50 bg-gray-50">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 overflow-hidden">
              <div className="w-10 h-10 rounded-full bg-pink-100 flex-shrink-0 flex items-center justify-center text-pink-600 font-bold">
                {user.username?.[0]?.toUpperCase() || 'A'}
              </div>
              <div className="overflow-hidden">
                <p className="text-sm font-bold text-gray-700 truncate">{user.username}</p>
                <p className="text-xs text-gray-500">Quản trị viên</p>
              </div>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              title="Đăng xuất"
              className="text-gray-400 hover:text-red-500 transition p-2 cursor-pointer"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </div>
      </aside>

      <main className="flex-1 overflow-y-auto p-6 md:p-8 pt-20 md:pt-8">{children}</main>
    </div>
  );
}
