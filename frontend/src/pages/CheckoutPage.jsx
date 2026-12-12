import { useEffect, useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, MapPin, ShoppingBag } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useApp } from '../context/AppContext';
import Layout from '../components/Layout';
import { formatVnd } from '../utils/format';

export default function CheckoutPage() {
  const { user, cart, refreshCart } = useApp();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    name: '',
    phone: '',
    email: '',
    address: '',
    note: '',
  });
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (user) {
      setForm((prev) => ({
        ...prev,
        name: prev.name || user.fullName || '',
        email: prev.email || user.email || '',
      }));
    }
  }, [user]);

  if (cart.items.length === 0 && !submitting) {
    return <Navigate to="/cart" replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const res = await apiRequest('/api/orders/checkout', {
        method: 'POST',
        body: form,
      });
      await refreshCart();
      navigate('/order-success', { state: { order: res.order } });
    } catch (err) {
      setError(err.message || 'Không thể đặt hàng. Vui lòng kiểm tra lại thông tin.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Layout showSearch={false} showCategories={false}>
      <div className="container mx-auto px-4 max-w-6xl py-10">
        <h1 className="text-3xl font-bold text-gray-800 mb-8 text-center">Xác Nhận Đơn Hàng</h1>

        {error && (
          <div className="mb-6 bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-xl text-sm font-medium text-center">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="grid grid-cols-1 md:grid-cols-2 gap-8">
          <div className="bg-white p-6 rounded-xl shadow-lg h-fit">
            <h2 className="text-xl font-bold text-pink-600 mb-6 border-b pb-2 flex items-center gap-2">
              <MapPin className="w-5 h-5" /> Thông tin giao hàng
            </h2>

            <div className="space-y-4">
              <div>
                <label className="block text-gray-600 mb-1 font-bold">
                  Họ và tên người nhận <span className="text-pink-500">*</span>
                </label>
                <input
                  type="text"
                  required
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  placeholder="Ví dụ: Nguyễn Văn A"
                  className="w-full border border-gray-300 rounded-lg px-4 py-2 focus:outline-none focus:border-pink-500"
                />
              </div>

              <div>
                <label className="block text-gray-600 mb-1 font-bold">
                  Số điện thoại <span className="text-pink-500">*</span>
                </label>
                <input
                  type="tel"
                  required
                  value={form.phone}
                  onChange={(e) => setForm({ ...form, phone: e.target.value })}
                  placeholder="Ví dụ: 0912345678"
                  className="w-full border border-gray-300 rounded-lg px-4 py-2 focus:outline-none focus:border-pink-500"
                />
              </div>

              <div>
                <label className="block text-gray-600 mb-1 font-bold">
                  Email nhận hóa đơn (tùy chọn)
                </label>
                <input
                  type="email"
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                  placeholder="email@example.com"
                  className="w-full border border-gray-300 rounded-lg px-4 py-2 focus:outline-none focus:border-pink-500"
                />
              </div>

              <div>
                <label className="block text-gray-600 mb-1 font-bold">
                  Địa chỉ nhận hàng <span className="text-pink-500">*</span>
                </label>
                <textarea
                  required
                  rows={2}
                  value={form.address}
                  onChange={(e) => setForm({ ...form, address: e.target.value })}
                  placeholder="Số nhà, đường, phường/xã..."
                  className="w-full border border-gray-300 rounded-lg px-4 py-2 focus:outline-none focus:border-pink-500"
                />
              </div>

              <div>
                <label className="block text-gray-600 mb-1 font-bold">Ghi chú (Lời nhắn)</label>
                <textarea
                  rows={2}
                  value={form.note}
                  onChange={(e) => setForm({ ...form, note: e.target.value })}
                  placeholder="Ví dụ: Giao giờ hành chính, viết thiệp chúc mừng..."
                  className="w-full border border-gray-300 rounded-lg px-4 py-2 focus:outline-none focus:border-pink-500"
                />
              </div>
            </div>
          </div>

          <div className="bg-white p-6 rounded-xl shadow-lg h-fit">
            <h2 className="text-xl font-bold text-gray-800 mb-6 border-b pb-2 flex items-center gap-2">
              <ShoppingBag className="w-5 h-5" /> Đơn hàng của bạn
            </h2>

            <div className="space-y-4 mb-6 max-h-60 overflow-y-auto">
              {cart.items.map((item) => (
                <div
                  key={item.id}
                  className="flex justify-between items-center text-sm border-b border-dashed pb-2"
                >
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-pink-600">{item.quantity}x</span>
                    <span className="text-gray-700">{item.name}</span>
                  </div>
                  <span className="font-bold text-gray-600">{formatVnd(item.lineTotal)}</span>
                </div>
              ))}
            </div>

            <div className="flex justify-between items-center text-xl font-bold border-t pt-4 mb-6">
              <span>Tổng thanh toán:</span>
              <span className="text-pink-600">{formatVnd(cart.totalAmount)}</span>
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="w-full bg-pink-600 hover:bg-pink-700 disabled:opacity-60 text-white font-bold py-3 rounded-full transition shadow-lg shadow-pink-200 inline-flex items-center justify-center gap-2 cursor-pointer"
            >
              {submitting ? 'ĐANG XỬ LÝ...' : 'ĐẶT HÀNG NGAY'}
              <CheckCircle2 className="w-5 h-5" />
            </button>

            <Link
              to="/cart"
              className="flex items-center justify-center gap-1 mt-4 text-gray-500 hover:text-pink-600 text-sm"
            >
              <ArrowLeft className="w-4 h-4" /> Quay lại giỏ hàng
            </Link>
          </div>
        </form>
      </div>
    </Layout>
  );
}
