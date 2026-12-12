import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  CheckCircle2,
  ChevronDown,
  Home,
  Layers,
  Menu,
  Search,
  Shield,
  ShoppingCart,
  User,
  UserCircle,
  X,
} from 'lucide-react';
import { useApp } from '../context/AppContext';

export default function Layout({ children, showSearch = true, showCategories = true }) {
  const { user, cart, categories, toast } = useApp();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [keyword, setKeyword] = useState(searchParams.get('keyword') || '');
  const [mobileOpen, setMobileOpen] = useState(false);
  const [mobileCatOpen, setMobileCatOpen] = useState(false);

  useEffect(() => {
    setKeyword(searchParams.get('keyword') || '');
  }, [searchParams]);

  // Floating petal click effect
  useEffect(() => {
    const handleClick = (e) => {
      if (e.target.closest('a, button, input, select, textarea, form')) return;
      const petals = ['🌸', '💮', '🌹', '🌺'];
      for (let i = 0; i < 5; i++) {
        setTimeout(() => {
          const petal = document.createElement('span');
          petal.textContent = petals[Math.floor(Math.random() * petals.length)];
          petal.className = 'petal';
          petal.style.fontSize = `${1 + Math.random()}rem`;
          petal.style.setProperty('--fall-duration', `${2 + Math.random() * 2}s`);
          petal.style.left = `${e.clientX + (Math.random() - 0.5) * 50}px`;
          petal.style.top = `${e.clientY + (Math.random() - 0.5) * 50}px`;
          document.body.appendChild(petal);
          petal.addEventListener('animationend', () => petal.remove());
        }, i * 50);
      }
    };
    document.addEventListener('click', handleClick);
    return () => document.removeEventListener('click', handleClick);
  }, []);

  const handleSearch = (e) => {
    e.preventDefault();
    const trimmed = keyword.trim();
    setMobileOpen(false);
    if (trimmed) {
      navigate(`/search?keyword=${encodeURIComponent(trimmed)}`);
    } else {
      navigate('/');
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#FFFAFA]">
      <header className="sticky top-0 z-50 bg-white/95 backdrop-blur shadow-sm">
        <div className="container mx-auto px-4 py-3 flex flex-wrap md:flex-nowrap justify-between items-center gap-3">
          <Link to="/" className="flex items-center flex-shrink-0 order-1 gap-2">
            <img
              src="/images/logo.png"
              alt="Nhã Uyên Flower"
              className="max-h-14 w-auto transition-transform hover:scale-105"
              onError={(e) => {
                e.currentTarget.src = 'https://placehold.co/180x60/fdf2f8/db2777?text=Nha+Uyen';
              }}
            />
          </Link>

          {showSearch && (
            <form
              onSubmit={handleSearch}
              className="order-3 md:order-2 w-full md:w-auto md:flex-grow max-w-md mx-auto md:mx-4 relative"
            >
              <input
                type="text"
                value={keyword}
                onChange={(e) => setKeyword(e.target.value)}
                placeholder="Tìm kiếm hoa..."
                className="w-full h-10 pl-4 pr-11 rounded-full border border-gray-200 text-sm focus:outline-none focus:border-pink-400 focus:ring-2 focus:ring-pink-200/60 transition"
              />
              <button
                type="submit"
                aria-label="Tìm kiếm"
                className="absolute right-1 top-1/2 -translate-y-1/2 w-8 h-8 rounded-full bg-pink-400 hover:bg-pink-500 text-white flex items-center justify-center transition cursor-pointer"
              >
                <Search className="w-4 h-4" />
              </button>
            </form>
          )}

          <nav className="hidden md:flex items-center gap-4 lg:gap-6 order-2 md:order-3 text-gray-600 font-medium">
            <Link to="/" className="inline-flex items-center gap-1.5 hover:text-pink-500 transition">
              <Home className="w-4 h-4" /> Trang Chủ
            </Link>

            {showCategories && (
              <div className="relative group py-2">
                <button
                  type="button"
                  className="inline-flex items-center gap-1.5 hover:text-pink-500 transition cursor-pointer"
                >
                  <Layers className="w-4 h-4" /> Danh Mục <ChevronDown className="w-3.5 h-3.5" />
                </button>
                <div className="hidden group-hover:block absolute left-0 top-full min-w-[220px] bg-white rounded-xl shadow-xl border border-gray-100 py-2 z-50">
                  {categories.length === 0 ? (
                    <span className="block px-5 py-2 text-sm text-gray-400">Đang cập nhật...</span>
                  ) : (
                    categories.map((cat) => (
                      <Link
                        key={cat.id}
                        to={`/category/${cat.id}`}
                        className="block px-5 py-2.5 text-sm text-gray-700 hover:bg-pink-50 hover:text-pink-600 transition"
                      >
                        {cat.name}
                      </Link>
                    ))
                  )}
                </div>
              </div>
            )}

            <Link to="/cart" className="inline-flex items-center gap-1.5 hover:text-pink-500 transition relative">
              <ShoppingCart className="w-4 h-4" />
              <span>Giỏ Hàng</span>
              {cart.totalQuantity > 0 && (
                <span
                  data-testid="cart-badge"
                  className="inline-flex items-center justify-center min-w-[20px] h-5 px-1.5 text-xs font-bold text-white bg-pink-500 rounded-full"
                >
                  {cart.totalQuantity}
                </span>
              )}
            </Link>

            {user?.role === 'ADMIN' && (
              <Link
                to="/admin/dashboard"
                className="inline-flex items-center gap-1.5 text-purple-600 font-bold hover:text-purple-700 transition"
              >
                <Shield className="w-4 h-4" /> Quản Trị
              </Link>
            )}

            {user ? (
              <Link
                to="/profile"
                className="inline-flex items-center gap-2 text-pink-600 font-bold bg-pink-50 px-3.5 py-1.5 rounded-full border border-pink-100 hover:bg-pink-100 transition"
              >
                <UserCircle className="w-4 h-4" />
                <span>{user.username}</span>
              </Link>
            ) : (
              <Link to="/login" className="inline-flex items-center gap-1.5 font-bold hover:text-pink-500 transition">
                <User className="w-4 h-4" /> Đăng Nhập
              </Link>
            )}
          </nav>

          <div className="md:hidden flex items-center gap-3 order-2">
            <Link to="/cart" className="relative text-gray-700 p-1" aria-label="Giỏ hàng">
              <ShoppingCart className="w-6 h-6" />
              {cart.totalQuantity > 0 && (
                <span className="absolute -top-1 -right-1.5 inline-flex items-center justify-center min-w-[18px] h-[18px] px-1 text-[11px] font-bold text-white bg-pink-500 rounded-full">
                  {cart.totalQuantity}
                </span>
              )}
            </Link>
            <button
              type="button"
              onClick={() => setMobileOpen((prev) => !prev)}
              aria-label="Mở menu"
              className="text-gray-700 p-1"
            >
              {mobileOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
            </button>
          </div>
        </div>

        {mobileOpen && (
          <div className="md:hidden border-t border-gray-100 bg-white">
            <Link
              to="/"
              onClick={() => setMobileOpen(false)}
              className="block px-6 py-3 text-gray-700 hover:bg-pink-50"
            >
              Trang Chủ
            </Link>
            {showCategories && (
              <div>
                <button
                  type="button"
                  onClick={() => setMobileCatOpen((prev) => !prev)}
                  className="w-full text-left px-6 py-3 text-gray-700 hover:bg-pink-50 flex justify-between items-center"
                >
                  <span>Danh Mục</span>
                  <ChevronDown className={`w-4 h-4 transition-transform ${mobileCatOpen ? 'rotate-180' : ''}`} />
                </button>
                {mobileCatOpen && (
                  <div className="bg-gray-50">
                    {categories.map((cat) => (
                      <Link
                        key={cat.id}
                        to={`/category/${cat.id}`}
                        onClick={() => setMobileOpen(false)}
                        className="block px-10 py-2 text-sm text-gray-600 hover:text-pink-600"
                      >
                        {cat.name}
                      </Link>
                    ))}
                  </div>
                )}
              </div>
            )}
            <Link
              to="/cart"
              onClick={() => setMobileOpen(false)}
              className="block px-6 py-3 text-gray-700 hover:bg-pink-50"
            >
              Giỏ Hàng ({cart.totalQuantity})
            </Link>
            {user?.role === 'ADMIN' && (
              <Link
                to="/admin/dashboard"
                onClick={() => setMobileOpen(false)}
                className="block px-6 py-3 text-purple-600 font-bold hover:bg-purple-50"
              >
                Trang Quản Trị
              </Link>
            )}
            {user ? (
              <Link
                to="/profile"
                onClick={() => setMobileOpen(false)}
                className="block px-6 py-3 text-pink-600 font-bold hover:bg-pink-50"
              >
                Tài khoản: {user.username}
              </Link>
            ) : (
              <Link
                to="/login"
                onClick={() => setMobileOpen(false)}
                className="block px-6 py-3 text-gray-700 font-bold hover:bg-pink-50"
              >
                Đăng Nhập
              </Link>
            )}
          </div>
        )}
      </header>

      <main className="flex-grow">{children}</main>

      <footer className="bg-gray-900 text-gray-300 py-12">
        <div className="container mx-auto px-4 text-center">
          <p className="font-heading text-xl text-pink-300 mb-2">Nhã Uyên Flower</p>
          <p className="text-sm text-gray-400">
            &copy; {new Date().getFullYear()} Nhã Uyên Flower. Hoa tươi mỗi ngày tại Trảng Bom.
          </p>
        </div>
      </footer>

      {toast && (
        <div
          role="status"
          className="fixed bottom-6 right-6 z-50 bg-gray-900 text-white px-5 py-3 rounded-full shadow-xl flex items-center gap-2.5 text-sm font-semibold animate-bounce"
        >
          {toast.type === 'error' ? (
            <AlertCircle className="w-4 h-4 text-red-400" />
          ) : (
            <CheckCircle2 className="w-4 h-4 text-pink-400" />
          )}
          <span>{toast.message}</span>
        </div>
      )}
    </div>
  );
}
