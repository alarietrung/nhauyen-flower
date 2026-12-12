import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Banknote, Box, ClipboardList, Layers, Plus, ShoppingCart, Sparkles, Tags } from 'lucide-react';
import { apiRequest } from '../../api/client';
import AdminLayout from '../../components/AdminLayout';
import { formatVnd } from '../../utils/format';

export default function AdminDashboardPage() {
  const [stats, setStats] = useState({
    productCount: 0,
    categoryCount: 0,
    orderCount: 0,
    pendingOrderCount: 0,
    totalRevenue: 0,
  });

  useEffect(() => {
    apiRequest('/api/admin/dashboard')
      .then((data) => {
        if (data) setStats(data);
      })
      .catch(() => {});
  }, []);

  return (
    <AdminLayout>
      <div className="mb-8">
        <h1 className="text-3xl font-heading font-bold text-gray-800">Tổng Quan Kinh Doanh</h1>
        <p className="text-gray-500 mt-1">Chào mừng quay trở lại, chúc bạn một ngày kinh doanh hiệu quả!</p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-10">
        <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 flex items-center gap-4 hover:shadow-md transition">
          <div className="w-14 h-14 rounded-full bg-green-100 flex items-center justify-center text-green-600">
            <Banknote className="w-7 h-7" />
          </div>
          <div>
            <p className="text-gray-500 text-sm font-bold uppercase">Doanh Thu</p>
            <p className="text-2xl font-bold text-gray-800">{formatVnd(stats.totalRevenue)}</p>
          </div>
        </div>

        <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 flex items-center gap-4 hover:shadow-md transition">
          <div className="w-14 h-14 rounded-full bg-blue-100 flex items-center justify-center text-blue-600">
            <ShoppingCart className="w-7 h-7" />
          </div>
          <div>
            <p className="text-gray-500 text-sm font-bold uppercase">Đơn Hàng</p>
            <p className="text-2xl font-bold text-gray-800">{stats.orderCount}</p>
            {stats.pendingOrderCount > 0 && (
              <p className="text-xs text-yellow-600 font-semibold mt-0.5">
                {stats.pendingOrderCount} đơn chờ duyệt
              </p>
            )}
          </div>
        </div>

        <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 flex items-center gap-4 hover:shadow-md transition">
          <div className="w-14 h-14 rounded-full bg-pink-100 flex items-center justify-center text-pink-600">
            <Box className="w-7 h-7" />
          </div>
          <div>
            <p className="text-gray-500 text-sm font-bold uppercase">Sản Phẩm</p>
            <p className="text-2xl font-bold text-gray-800">{stats.productCount}</p>
          </div>
        </div>

        <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 flex items-center gap-4 hover:shadow-md transition">
          <div className="w-14 h-14 rounded-full bg-purple-100 flex items-center justify-center text-purple-600">
            <Layers className="w-7 h-7" />
          </div>
          <div>
            <p className="text-gray-500 text-sm font-bold uppercase">Danh Mục</p>
            <p className="text-2xl font-bold text-gray-800">{stats.categoryCount}</p>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
        <div className="bg-gradient-to-r from-pink-500 to-pink-400 rounded-2xl p-8 text-white shadow-lg relative overflow-hidden group">
          <div className="relative z-10">
            <h3 className="text-xl font-bold mb-2">Thêm Sản Phẩm Mới</h3>
            <p className="mb-6 opacity-90">Cập nhật những mẫu hoa mới nhất cho cửa hàng ngay nào.</p>
            <Link
              to="/admin/products/new"
              className="bg-white text-pink-600 px-6 py-2.5 rounded-full font-bold shadow hover:bg-gray-50 transition inline-flex items-center gap-1.5"
            >
              <Plus className="w-4 h-4" /> Tạo Ngay
            </Link>
          </div>
          <Sparkles className="w-32 h-32 absolute -bottom-4 -right-4 text-white opacity-20 group-hover:scale-110 transition duration-500" />
        </div>

        <div className="bg-white rounded-2xl p-8 shadow-sm border border-gray-100">
          <h3 className="text-xl font-bold text-gray-800 mb-4">Lối tắt quản lý</h3>
          <div className="grid grid-cols-2 gap-4">
            <Link
              to="/admin/orders"
              className="flex items-center gap-3 p-4 rounded-xl bg-gray-50 hover:bg-blue-50 hover:text-blue-600 transition border border-gray-100"
            >
              <div className="w-10 h-10 rounded-full bg-white flex items-center justify-center shadow-sm text-blue-500">
                <ClipboardList className="w-5 h-5" />
              </div>
              <span className="font-bold">Xem Đơn Hàng</span>
            </Link>
            <Link
              to="/admin/categories"
              className="flex items-center gap-3 p-4 rounded-xl bg-gray-50 hover:bg-purple-50 hover:text-purple-600 transition border border-gray-100"
            >
              <div className="w-10 h-10 rounded-full bg-white flex items-center justify-center shadow-sm text-purple-500">
                <Tags className="w-5 h-5" />
              </div>
              <span className="font-bold">QL Danh Mục</span>
            </Link>
          </div>
        </div>
      </div>
    </AdminLayout>
  );
}
