import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Leaf, Pen, Plus, Search, Sprout, Trash2 } from 'lucide-react';
import { apiRequest } from '../../api/client';
import AdminLayout from '../../components/AdminLayout';
import { formatVnd, productImageUrl } from '../../utils/format';

export default function AdminProductsPage() {
  const [data, setData] = useState({ items: [], currentPage: 0, totalPages: 0, totalElements: 0 });
  const [keyword, setKeyword] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [page, setPage] = useState(0);
  const [feedback, setFeedback] = useState({ type: '', text: '' });

  const loadProducts = useCallback(async (kw, pg) => {
    const params = new URLSearchParams({ page: String(pg) });
    if (kw) params.set('keyword', kw);
    const res = await apiRequest(`/api/admin/products?${params.toString()}`);
    setData(res);
  }, []);

  useEffect(() => {
    loadProducts(appliedKeyword, page).catch((err) =>
      setFeedback({ type: 'error', text: err.message })
    );
  }, [appliedKeyword, page, loadProducts]);

  const handleSearch = (e) => {
    e.preventDefault();
    setPage(0);
    setAppliedKeyword(keyword.trim());
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Bạn có chắc muốn xóa hoa này không?')) return;
    setFeedback({ type: '', text: '' });
    try {
      const res = await apiRequest(`/api/admin/products/${id}`, { method: 'DELETE' });
      setFeedback({ type: 'success', text: res.message || 'Đã xử lý sản phẩm thành công.' });
      await loadProducts(appliedKeyword, page);
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  return (
    <AdminLayout>
      <div className="flex flex-wrap justify-between items-end gap-4 mb-8">
        <div>
          <h1 className="text-3xl font-heading font-bold text-gray-800">Danh Sách Hoa</h1>
          <p className="text-gray-500 mt-1">Quản lý kho hàng và cập nhật thông tin sản phẩm.</p>
        </div>
        <Link
          to="/admin/products/new"
          className="bg-pink-500 hover:bg-pink-600 text-white px-6 py-3 rounded-full font-bold shadow-lg shadow-pink-200 transition inline-flex items-center gap-2"
        >
          <Plus className="w-4 h-4" /> Thêm Hoa Mới
        </Link>
      </div>

      {feedback.text && (
        <div
          className={`mb-6 px-4 py-3 rounded-xl text-sm font-medium border ${
            feedback.type === 'error'
              ? 'bg-red-50 border-red-200 text-red-700'
              : 'bg-green-50 border-green-200 text-green-700'
          }`}
        >
          {feedback.text}
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8 items-center">
        <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-50 flex items-center gap-4">
          <div className="w-12 h-12 rounded-full bg-pink-100 flex items-center justify-center text-pink-500">
            <Leaf className="w-6 h-6" />
          </div>
          <div>
            <p className="text-gray-500 text-sm">Tổng sản phẩm</p>
            <p className="text-2xl font-bold text-gray-800">{data.totalElements}</p>
          </div>
        </div>

        <form onSubmit={handleSearch} className="md:col-span-2 flex flex-wrap gap-3">
          <input
            type="text"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Tìm kiếm sản phẩm theo tên..."
            className="flex-1 min-w-[200px] bg-white border border-gray-200 rounded-full px-5 py-3 text-sm focus:outline-none focus:border-pink-500"
          />
          <button
            type="submit"
            className="bg-pink-500 hover:bg-pink-600 text-white px-6 py-3 rounded-full text-sm font-bold transition inline-flex items-center gap-1.5 cursor-pointer"
          >
            <Search className="w-4 h-4" /> Tìm
          </button>
          {appliedKeyword && (
            <button
              type="button"
              onClick={() => {
                setKeyword('');
                setAppliedKeyword('');
                setPage(0);
              }}
              className="bg-gray-100 hover:bg-gray-200 text-gray-600 px-5 py-3 rounded-full text-sm font-bold transition cursor-pointer"
            >
              Xóa lọc
            </button>
          )}
        </form>
      </div>

      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-x-auto">
        <table className="w-full text-left border-collapse min-w-[680px]">
          <thead className="bg-pink-50 text-pink-800 uppercase text-xs font-bold tracking-wider">
            <tr>
              <th className="p-5 border-b border-pink-100">Hình Ảnh</th>
              <th className="p-5 border-b border-pink-100">Tên Sản Phẩm</th>
              <th className="p-5 border-b border-pink-100">Giá Bán</th>
              <th className="p-5 border-b border-pink-100">Danh Mục</th>
              <th className="p-5 border-b border-pink-100 text-center">Hành Động</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-50">
            {data.items.map((product) => (
              <tr key={product.id} className="hover:bg-pink-50/30 transition group">
                <td className="p-4">
                  <div className="h-16 w-16 rounded-xl overflow-hidden border border-gray-100 shadow-sm">
                    <img
                      src={productImageUrl(product.image)}
                      alt={product.name}
                      loading="lazy"
                      className="w-full h-full object-cover"
                    />
                  </div>
                </td>
                <td className="p-4">
                  <div className="font-bold text-gray-800 text-lg">{product.name}</div>
                  <div className="text-xs text-gray-400">ID: #{product.id}</div>
                </td>
                <td className="p-4 font-bold text-pink-500">{formatVnd(product.price)}</td>
                <td className="p-4">
                  <span className="inline-flex items-center px-3 py-1 rounded-full text-xs font-medium bg-blue-50 text-blue-700">
                    {product.category?.name || 'Chưa phân loại'}
                  </span>
                  {!product.active && (
                    <span className="ml-1.5 inline-flex items-center px-2 py-0.5 rounded-full text-xs font-bold bg-gray-200 text-gray-600">
                      Đã ẩn
                    </span>
                  )}
                </td>
                <td className="p-4 text-center">
                  <div className="flex justify-center gap-3">
                    <Link
                      to={`/admin/products/edit/${product.id}`}
                      title="Chỉnh sửa"
                      className="w-9 h-9 rounded-full bg-white border border-gray-200 text-gray-500 hover:border-blue-400 hover:text-blue-500 hover:bg-blue-50 flex items-center justify-center transition shadow-sm"
                    >
                      <Pen className="w-4 h-4" />
                    </Link>
                    <button
                      type="button"
                      onClick={() => handleDelete(product.id)}
                      title="Xóa"
                      className="w-9 h-9 rounded-full bg-white border border-gray-200 text-gray-500 hover:border-red-400 hover:text-red-500 hover:bg-red-50 flex items-center justify-center transition shadow-sm cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {data.items.length === 0 && (
          <div className="p-12 text-center text-gray-400">
            <Sprout className="w-10 h-10 mx-auto mb-3 text-gray-300" />
            <p>Chưa có sản phẩm nào.</p>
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
