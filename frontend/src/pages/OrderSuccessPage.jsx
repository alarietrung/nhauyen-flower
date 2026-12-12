import { Link, useLocation } from 'react-router-dom';
import { Check } from 'lucide-react';

export default function OrderSuccessPage() {
  const location = useLocation();
  const order = location.state?.order;

  return (
    <div className="min-h-screen flex items-center justify-center bg-pink-50 px-4">
      <div className="bg-white p-10 rounded-2xl shadow-2xl text-center max-w-md w-full">
        <div className="w-20 h-20 bg-green-100 rounded-full flex items-center justify-center mx-auto mb-6">
          <Check className="w-10 h-10 text-green-500" />
        </div>

        <h1 className="text-3xl font-bold text-gray-800 mb-2">Đặt Hàng Thành Công!</h1>
        {order?.id && (
          <p className="text-pink-600 font-bold mb-2">Mã đơn hàng: #{order.id}</p>
        )}
        <p className="text-gray-500 mb-8">
          Cảm ơn bạn đã tin tưởng Nhã Uyên Flower. Chúng tôi sẽ liên hệ sớm nhất để xác nhận đơn hàng.
        </p>

        <div className="space-y-3">
          <Link
            to="/"
            className="block w-full bg-pink-600 text-white font-bold py-3 rounded-full hover:bg-pink-700 transition"
          >
            Về Trang Chủ
          </Link>
          <Link
            to="/profile"
            className="block w-full border border-gray-300 text-gray-600 font-bold py-3 rounded-full hover:bg-gray-50 transition"
          >
            Xem Lịch Sử Đơn Hàng
          </Link>
        </div>
      </div>
    </div>
  );
}
