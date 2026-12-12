import { useCallback, useEffect, useState } from 'react';
import { Pen, Plus, Save, Trash2, X } from 'lucide-react';
import { apiRequest } from '../../api/client';
import AdminLayout from '../../components/AdminLayout';
import { useApp } from '../../context/AppContext';

export default function AdminCategoriesPage() {
  const { refreshCategories } = useApp();
  const [categories, setCategories] = useState([]);
  const [editing, setEditing] = useState(null); // null or { id, name }
  const [feedback, setFeedback] = useState({ type: '', text: '' });

  const loadCategories = useCallback(async () => {
    const list = await apiRequest('/api/admin/categories');
    setCategories(Array.isArray(list) ? list : []);
    await refreshCategories();
  }, [refreshCategories]);

  useEffect(() => {
    loadCategories().catch((err) => setFeedback({ type: 'error', text: err.message }));
  }, [loadCategories]);

  const handleSave = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', text: '' });
    try {
      const res = await apiRequest('/api/admin/categories', {
        method: 'POST',
        body: { id: editing.id || null, name: editing.name },
      });
      setEditing(null);
      setFeedback({ type: 'success', text: res.message || 'Lưu danh mục thành công!' });
      await loadCategories();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Bạn có chắc chắn muốn xóa danh mục này không?')) return;
    setFeedback({ type: '', text: '' });
    try {
      const res = await apiRequest(`/api/admin/categories/${id}`, { method: 'DELETE' });
      setFeedback({ type: 'success', text: res.message || 'Đã xóa danh mục thành công.' });
      await loadCategories();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  return (
    <AdminLayout>
      <div className="flex flex-wrap justify-between items-end gap-4 mb-8 max-w-4xl">
        <div>
          <h1 className="text-3xl font-heading font-bold text-gray-800">Danh Mục Hoa</h1>
          <p className="text-gray-500 mt-1">Quản lý các loại hoa và chủ đề.</p>
        </div>
        <button
          type="button"
          onClick={() => setEditing({ id: null, name: '' })}
          className="bg-pink-500 hover:bg-pink-600 text-white px-6 py-3 rounded-full font-bold shadow-lg shadow-pink-200 transition inline-flex items-center gap-2 cursor-pointer"
        >
          <Plus className="w-4 h-4" /> Thêm Danh Mục
        </button>
      </div>

      <div className="max-w-4xl">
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

        {editing && (
          <form
            onSubmit={handleSave}
            className="bg-white p-6 rounded-2xl shadow-sm border border-pink-100 mb-6 flex flex-wrap gap-3 items-center"
          >
            <input
              type="text"
              required
              value={editing.name}
              onChange={(e) => setEditing({ ...editing, name: e.target.value })}
              placeholder="Ví dụ: Hoa 8/3"
              className="flex-1 min-w-[220px] border border-gray-200 px-4 py-2.5 rounded-xl bg-gray-50 focus:outline-none focus:border-pink-400"
            />
            <button
              type="submit"
              className="bg-pink-500 hover:bg-pink-600 text-white px-5 py-2.5 rounded-full font-bold text-sm inline-flex items-center gap-1.5 cursor-pointer"
            >
              <Save className="w-4 h-4" /> {editing.id ? 'Cập Nhật' : 'Lưu'}
            </button>
            <button
              type="button"
              onClick={() => setEditing(null)}
              className="bg-gray-100 hover:bg-gray-200 text-gray-600 px-4 py-2.5 rounded-full font-bold text-sm inline-flex items-center gap-1 cursor-pointer"
            >
              <X className="w-4 h-4" /> Hủy
            </button>
          </form>
        )}

        <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
          <table className="w-full text-left border-collapse">
            <thead className="bg-pink-50 text-pink-800 uppercase text-xs font-bold tracking-wider">
              <tr>
                <th className="p-5 border-b border-pink-100 w-20">ID</th>
                <th className="p-5 border-b border-pink-100">Tên Danh Mục</th>
                <th className="p-5 border-b border-pink-100 text-center w-40">Hành Động</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {categories.map((cat) => (
                <tr key={cat.id} className="hover:bg-pink-50/30 transition">
                  <td className="p-5 text-gray-400 font-bold">#{cat.id}</td>
                  <td className="p-5 font-bold text-gray-800 text-lg">{cat.name}</td>
                  <td className="p-5 text-center">
                    <div className="flex justify-center gap-3">
                      <button
                        type="button"
                        onClick={() => setEditing({ id: cat.id, name: cat.name })}
                        title="Sửa"
                        className="w-9 h-9 rounded-full bg-white border border-gray-200 text-gray-500 hover:border-blue-400 hover:text-blue-500 hover:bg-blue-50 flex items-center justify-center transition shadow-sm cursor-pointer"
                      >
                        <Pen className="w-4 h-4" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDelete(cat.id)}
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

          {categories.length === 0 && (
            <div className="p-10 text-center text-gray-400">Chưa có danh mục nào.</div>
          )}
        </div>
      </div>
    </AdminLayout>
  );
}
