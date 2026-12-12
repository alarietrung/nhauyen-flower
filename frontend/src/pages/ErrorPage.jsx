import { Link } from 'react-router-dom';
import { Home, Lock, SearchX } from 'lucide-react';

export default function ErrorPage({ code = 404 }) {
  const is403 = code === 403;

  return (
    <div className="min-h-screen bg-pink-50 flex flex-col items-center justify-center text-center px-4">
      <div className="mb-6">
        {is403 ? (
          <Lock className="w-24 h-24 text-pink-400 mx-auto" />
        ) : (
          <SearchX className="w-24 h-24 text-pink-300 mx-auto" />
        )}
      </div>

      <h1 className="text-6xl font-bold text-pink-500 mb-3">{code}</h1>
      <h2 className="text-2xl font-bold text-gray-800 mb-4">
        {is403 ? 'Khu Vực Hạn Chế (403 Forbidden)' : 'Úi! Trang này đi lạc mất rồi...'}
      </h2>
      <p className="text-gray-500 max-w-md mx-auto mb-8">
        {is403
          ? 'Bạn không có quyền truy cập vào trang này.'
          : 'Đường dẫn bạn đang tìm không tồn tại hoặc đã bị xóa.'}
      </p>

      <div className="flex gap-4">
        <Link
          to="/"
          className="bg-pink-500 hover:bg-pink-600 text-white px-7 py-3 rounded-full font-bold shadow-lg shadow-pink-200 transition inline-flex items-center gap-2"
        >
          <Home className="w-4 h-4" /> Về Trang Chủ
        </Link>
        {is403 && (
          <Link
            to="/login"
            className="border-2 border-pink-400 text-pink-600 px-7 py-3 rounded-full font-bold hover:bg-pink-100 transition"
          >
            Đăng Nhập Lại
          </Link>
        )}
      </div>
    </div>
  );
}
