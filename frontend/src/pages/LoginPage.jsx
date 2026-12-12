import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { ArrowLeft, ArrowRight, Lock, User, UserCircle } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useApp } from '../context/AppContext';

export default function LoginPage() {
  const { refreshUser } = useApp();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const registered = searchParams.has('registered');
  const resetSuccess = searchParams.has('reset_success');

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data = await apiRequest('/api/auth/login', {
        method: 'POST',
        body: { username, password },
      });
      await refreshUser();
      if (data?.user?.role === 'ADMIN') {
        navigate('/admin/dashboard');
      } else {
        navigate('/');
      }
    } catch (err) {
      setError(err.message || 'Sai tên đăng nhập hoặc mật khẩu!');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="bg-pink-50 min-h-screen flex items-center justify-center px-4">
      <div className="bg-white p-10 rounded-3xl shadow-2xl w-full max-w-md border border-pink-100 text-center relative overflow-hidden">
        <div className="absolute top-0 left-0 w-full h-2 bg-gradient-to-r from-pink-300 to-pink-500" />

        <div className="mb-8">
          <div className="w-20 h-20 bg-pink-100 rounded-full flex items-center justify-center mx-auto mb-4 text-pink-500 shadow-inner">
            <UserCircle className="w-10 h-10" />
          </div>
          <h1 className="text-2xl font-bold text-gray-800">Đăng Nhập</h1>
          <p className="text-gray-400 text-sm mt-1">Chào mừng bạn quay trở lại!</p>
        </div>

        <form onSubmit={handleSubmit} className="space-y-5">
          {error && (
            <div className="bg-red-100 border border-red-200 text-red-600 px-4 py-3 rounded-lg text-sm">
              {error}
            </div>
          )}
          {registered && (
            <div className="bg-blue-100 border border-blue-200 text-blue-600 px-4 py-3 rounded-lg text-sm">
              Đăng ký thành công! Vui lòng đăng nhập.
            </div>
          )}
          {resetSuccess && (
            <div className="bg-green-100 border border-green-200 text-green-600 px-4 py-3 rounded-lg text-sm">
              Đổi mật khẩu thành công! Vui lòng đăng nhập.
            </div>
          )}

          <div className="relative">
            <User className="w-4 h-4 text-gray-400 absolute left-4 top-3.5" />
            <input
              type="text"
              required
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="Tên đăng nhập"
              className="w-full pl-10 pr-4 py-3 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-pink-500 focus:bg-white transition"
            />
          </div>

          <div className="relative">
            <Lock className="w-4 h-4 text-gray-400 absolute left-4 top-3.5" />
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Mật khẩu"
              className="w-full pl-10 pr-4 py-3 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-pink-500 focus:bg-white transition"
            />
          </div>

          <div className="text-right">
            <Link to="/forgot_password" className="text-xs text-pink-600 hover:underline">
              Quên mật khẩu?
            </Link>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full bg-pink-500 hover:bg-pink-600 disabled:opacity-60 text-white font-bold py-3 rounded-xl shadow-lg shadow-pink-200 transition inline-flex items-center justify-center gap-2 cursor-pointer"
          >
            {loading ? 'Đang đăng nhập...' : 'Đăng Nhập'}
            <ArrowRight className="w-4 h-4" />
          </button>
        </form>

        <div className="mt-8 pt-6 border-t border-gray-50 flex justify-between items-center text-sm">
          <Link to="/" className="text-gray-400 hover:text-pink-500 transition inline-flex items-center gap-1">
            <ArrowLeft className="w-4 h-4" /> Trang chủ
          </Link>
          <Link to="/register" className="text-pink-600 font-bold hover:underline">
            Tạo tài khoản mới
          </Link>
        </div>
      </div>
    </div>
  );
}
