import { useEffect, useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { CheckCircle2, History, LogOut, PackageOpen, UserCircle } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useApp } from '../context/AppContext';
import Layout from '../components/Layout';
import { formatDateTime, formatVnd } from '../utils/format';

export default function ProfilePage() {
  const { user, authLoaded, refreshUser, logout } = useApp();
  const navigate = useNavigate();

  const [fullName, setFullName] = useState('');
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    if (!authLoaded || !user) return;
    setLoading(true);
    apiRequest('/api/profile')
      .then((data) => {
        setFullName(data.user?.fullName || '');
        setOrders(data.orders || []);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, [authLoaded, user]);

  if (!authLoaded) {
    return (
      <Layout showSearch={false} showCategories={false}>
        <div className="py-20 text-center text-pink-600 font-semibold">Đang tải hồ sơ...</div>
      </Layout>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  const handleUpdate = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    try {
      const data = await apiRequest('/api/profile', {
        method: 'PUT',
        body: { fullName },
      });
      setMessage(data.message || 'Đã cập nhật thành công!');
      await refreshUser();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleLogout = async () => {
    await logout();
    navigate('/');
  };

  return (
    <Layout showSearch={false} showCategories={false}>
      <div className="container mx-auto px-4 py-10 max-w-5xl">
        <div className="flex justify-between items-center mb-8">
          <h1 className="text-3xl font-bold text-gray-800">Hồ Sơ Của Tôi</h1>
          <button
            type="button"
            onClick={handleLogout}
            className="bg-pink-100 text-pink-600 px-4 py-2 rounded-full font-bold hover:bg-pink-200 transition text-sm inline-flex items-center gap-1.5 cursor-pointer"
          >
            <LogOut className="w-4 h-4" /> Đăng Xuất
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
          <div className="md:col-span-1">
            <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 text-center">
              <div className="w-24 h-24 bg-pink-100 rounded-full mx-auto flex items-center justify-center text-pink-500 mb-4">
                <UserCircle className="w-12 h-12" />
              </div>
              <h2 className="text-xl font-bold text-gray-800">{user.fullName || user.username}</h2>
              <p className="text-gray-500 text-sm mb-1">@{user.username}</p>
              {user.email && <p className="text-gray-400 text-xs mb-6">{user.email}</p>}

              <form onSubmit={handleUpdate} className="text-left space-y-4">
                <div>
                  <label className="block text-xs font-bold text-gray-500 mb-1">Họ và Tên</label>
                  <input
                    type="text"
                    required
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    className="w-full border border-gray-200 rounded-lg px-3 py-2 focus:outline-none focus:border-pink-500 transition"
                  />
                </div>
                <button
                  type="submit"
                  className="w-full bg-pink-500 text-white font-bold py-2.5 rounded-lg hover:bg-pink-600 transition shadow-md cursor-pointer"
                >
                  Cập Nhật Thông Tin
                </button>
              </form>

              {message && (
                <div className="mt-4 text-green-600 text-sm font-bold bg-green-50 p-2 rounded border border-green-100 inline-flex items-center gap-1">
                  <CheckCircle2 className="w-4 h-4" /> {message}
                </div>
              )}
              {error && (
                <div className="mt-4 text-red-600 text-sm font-bold bg-red-50 p-2 rounded border border-red-100">
                  {error}
                </div>
              )}
            </div>
          </div>

          <div className="md:col-span-2">
            <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 min-h-[400px]">
              <h2 className="text-xl font-bold text-gray-800 mb-6 flex items-center gap-2">
                <History className="w-5 h-5 text-pink-500" /> Lịch Sử Đơn Hàng
              </h2>

              {loading ? (
                <div className="py-12 text-center text-gray-400">Đang tải đơn hàng...</div>
              ) : orders.length === 0 ? (
                <div className="text-center py-10 text-gray-400">
                  <PackageOpen className="w-16 h-16 mx-auto mb-4 opacity-50" />
                  <p>Bạn chưa có đơn hàng nào.</p>
                  <Link to="/" className="mt-4 inline-block text-pink-600 font-bold hover:underline">
                    Đặt hàng ngay
                  </Link>
                </div>
              ) : (
                <div className="space-y-4">
                  {orders.map((order) => (
                    <div
                      key={order.id}
                      className="border border-gray-100 rounded-xl p-4 hover:shadow-md transition"
                    >
                      <div className="flex flex-wrap justify-between items-center gap-2 mb-3">
                        <div>
                          <span className="font-bold text-gray-800">Đơn hàng #{order.id}</span>
                          <span className="text-xs text-gray-400 ml-2">
                            {formatDateTime(order.createdAt)}
                          </span>
                        </div>
                        <span className={`${order.badgeClass} px-3 py-1 rounded-full text-xs font-bold`}>
                          {order.statusLabel}
                        </span>
                      </div>

                      {order.items?.length > 0 && (
                        <div className="text-xs text-gray-500 space-y-1 mb-3 border-t border-b border-gray-50 py-2">
                          {order.items.map((item, idx) => (
                            <div key={idx} className="flex justify-between">
                              <span>
                                <span className="font-bold text-pink-600">{item.quantity}x</span>{' '}
                                {item.productName}
                              </span>
                              <span>{formatVnd(item.lineTotal)}</span>
                            </div>
                          ))}
                        </div>
                      )}

                      <div className="flex justify-between items-center text-sm">
                        <span className="text-gray-500 truncate max-w-xs">{order.customerAddress}</span>
                        <span className="text-pink-600 font-bold text-base">
                          {formatVnd(order.totalAmount)}
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </Layout>
  );
}
