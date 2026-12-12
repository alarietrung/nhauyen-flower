import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardList, Clock, Eye, Filter } from 'lucide-react';
import { apiRequest } from '../../api/client';
import AdminLayout from '../../components/AdminLayout';
import { formatDateTime, formatVnd } from '../../utils/format';

export default function AdminOrdersPage() {
  const [data, setData] = useState({ items: [], currentPage: 0, totalPages: 0, statuses: [] });
  const [keyword, setKeyword] = useState('');
  const [status, setStatus] = useState('');
  const [applied, setApplied] = useState({ keyword: '', status: '' });
  const [page, setPage] = useState(0);
  const [error, setError] = useState('');

  const loadOrders = useCallback(async (kw, st, pg) => {
    const params = new URLSearchParams({ page: String(pg) });
    if (kw) params.set('keyword', kw);
    if (st) params.set('status', st);
    const res = await apiRequest(`/api/admin/orders?${params.toString()}`);
    setData(res);
  }, []);

  useEffect(() => {
    loadOrders(applied.keyword, applied.status, page).catch((err) => setError(err.message));
  }, [applied, page, loadOrders]);

  const handleFilter = (e) => {
    e.preventDefault();
    setPage(0);
    setApplied({ keyword: keyword.trim(), status });
  };

  return (
    <AdminLayout>
      <div className="mb-8">
        <h1 className="text-3xl font-heading font-bold text-gray-800">Danh Sách Đơn Hàng</h1>
        <p className="text-gray-500 mt-1">Theo dõi và xử lý các đơn đặt hàng mới nhất.</p>
      </div>

      {error && (
        <div className="mb-6 bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-xl text-sm font-medium">
          {error}
        </div>
      )}

      <form onSubmit={handleFilter} className="mb-6 flex flex-wrap gap-3 items-center">
        <input
          type="text"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          placeholder="Tìm tên hoặc SĐT khách hàng..."
          className="flex-1 min-w-[220px] bg-white border border-gray-200 rounded-full px-5 py-2.5 text-sm focus:outline-none focus:border-pink-500"
        />
        <select
          value={status}
          onChange={(e) => setStatus(e.target.value)}
          className="bg-white border border-gray-200 rounded-full px-4 py-2.5 text-sm font-semibold text-gray-700 focus:outline-none focus:border-pink-500"
        >
          <option value="">Tất cả trạng thái</option>
          {data.statuses.map((st) => (
            <option key={st.name} value={st.name}>
              {st.label}
            </option>
          ))}
        </select>
        <button
          type="submit"
          className="bg-pink-500 hover:bg-pink-600 text-white px-6 py-2.5 rounded-full text-sm font-bold transition inline-flex items-center gap-1.5 cursor-pointer"
        >
          <Filter className="w-4 h-4" /> Lọc
        </button>
        {(applied.keyword || applied.status) && (
          <button
            type="button"
            onClick={() => {
              setKeyword('');
              setStatus('');
              setApplied({ keyword: '', status: '' });
              setPage(0);
            }}
            className="bg-gray-100 hover:bg-gray-200 text-gray-600 px-5 py-2.5 rounded-full text-sm font-bold transition cursor-pointer"
          >
            Đặt lại
          </button>
        )}
      </form>

      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-x-auto">
        <table className="w-full text-left border-collapse min-w-[700px]">
          <thead className="bg-pink-50 text-pink-800 uppercase text-xs font-bold tracking-wider">
            <tr>
              <th className="p-5 border-b border-pink-100">Mã Đơn</th>
              <th className="p-5 border-b border-pink-100">Ngày Đặt</th>
              <th className="p-5 border-b border-pink-100">Khách Hàng</th>
              <th className="p-5 border-b border-pink-100">Tổng Tiền</th>
              <th className="p-5 border-b border-pink-100">Trạng Thái</th>
              <th className="p-5 border-b border-pink-100 text-center">Thao Tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-50">
            {data.items.map((order) => (
              <tr key={order.id} className="hover:bg-pink-50/30 transition">
                <td className="p-5">
                  <span className="font-bold text-gray-700 bg-gray-100 px-2 py-1 rounded">
                    #{order.id}
                  </span>
                </td>
                <td className="p-5 text-gray-600 text-sm">
                  <span className="inline-flex items-center gap-1.5">
                    <Clock className="w-3.5 h-3.5 text-gray-400" />
                    {formatDateTime(order.createdAt)}
                  </span>
                </td>
                <td className="p-5">
                  <div className="font-bold text-gray-800">{order.customerName}</div>
                  <div className="text-xs text-gray-400">{order.customerPhone}</div>
                </td>
                <td className="p-5 font-bold text-pink-600">{formatVnd(order.totalAmount)}</td>
                <td className="p-5">
                  <span
                    className={`${order.badgeClass} px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wide inline-block`}
                  >
                    {order.statusLabel}
                  </span>
                </td>
                <td className="p-5 text-center">
                  <Link
                    to={`/admin/orders/${order.id}`}
                    className="inline-flex items-center gap-2 bg-white border border-gray-200 text-gray-600 px-4 py-2 rounded-full text-sm font-bold hover:bg-pink-500 hover:text-white hover:border-pink-500 transition shadow-sm"
                  >
                    <Eye className="w-4 h-4" /> Chi tiết
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {data.items.length === 0 && (
          <div className="p-12 text-center text-gray-400">
            <ClipboardList className="w-10 h-10 mx-auto mb-3 text-gray-300" />
            <p>Chưa có đơn hàng nào.</p>
          </div>
        )}
      </div>

      {data.totalPages > 1 && (
        <div className="flex justify-center mt-6 gap-2">
          {data.currentPage > 0 && (
            <button
              type="button"
              onClick={() => setPage(data.currentPage - 1)}
              className="px-4 py-2 rounded-full bg-white border border-gray-200 text-gray-600 hover:bg-pink-50 text-sm font-bold cursor-pointer"
            >
              Trước
            </button>
          )}
          {[...Array(data.totalPages)].map((_, i) => (
            <button
              key={i}
              type="button"
              onClick={() => setPage(i)}
              className={`px-4 py-2 rounded-full text-sm font-bold cursor-pointer ${
                data.currentPage === i
                  ? 'bg-pink-500 text-white'
                  : 'bg-white border border-gray-200 text-gray-600 hover:bg-pink-50'
              }`}
            >
              {i + 1}
            </button>
          ))}
          {data.currentPage < data.totalPages - 1 && (
            <button
              type="button"
              onClick={() => setPage(data.currentPage + 1)}
              className="px-4 py-2 rounded-full bg-white border border-gray-200 text-gray-600 hover:bg-pink-50 text-sm font-bold cursor-pointer"
            >
              Sau
            </button>
          )}
        </div>
      )}
    </AdminLayout>
  );
}
