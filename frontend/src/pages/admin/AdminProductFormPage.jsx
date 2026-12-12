import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Image as ImageIcon, Save, X } from 'lucide-react';
import { apiRequest } from '../../api/client';
import AdminLayout from '../../components/AdminLayout';
import { productImageUrl } from '../../utils/format';

export default function AdminProductFormPage() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();

  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState({
    id: '',
    name: '',
    price: '',
    image: '',
    description: '',
    categoryId: '',
    active: true,
  });
  const [imageFile, setImageFile] = useState(null);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    apiRequest('/api/admin/categories')
      .then((cats) => setCategories(Array.isArray(cats) ? cats : []))
      .catch(() => {});

    if (isEdit) {
      apiRequest(`/api/admin/products/${id}`)
        .then((data) => {
          setForm({
            id: data.id ?? '',
            name: data.name ?? '',
            price: data.price ?? '',
            image: data.image ?? '',
            description: data.description ?? '',
            categoryId: data.categoryId ?? '',
            active: data.active ?? true,
          });
        })
        .catch((err) => setError(err.message));
    }
  }, [id, isEdit]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSaving(true);
    try {
      const fd = new FormData();
      if (form.id) fd.append('id', String(form.id));
      fd.append('name', form.name);
      fd.append('price', String(form.price));
      if (form.image) fd.append('image', form.image);
      if (form.description) fd.append('description', form.description);
      if (form.categoryId) fd.append('categoryId', String(form.categoryId));
      fd.append('active', String(form.active));
      if (imageFile) fd.append('imageFile', imageFile);

      await apiRequest('/api/admin/products', {
        method: 'POST',
        body: fd,
      });
      navigate('/admin/products');
    } catch (err) {
      setError(err.message || 'Không thể lưu sản phẩm.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <AdminLayout>
      <div className="bg-white p-8 md:p-10 rounded-3xl shadow-xl max-w-3xl mx-auto border border-pink-50">
        <div className="flex justify-between items-center mb-8 border-b border-gray-100 pb-4">
          <div>
            <h2 className="text-3xl font-heading font-bold text-gray-800">
              {isEdit ? 'Chỉnh Sửa Hoa' : 'Thêm Hoa Mới'}
            </h2>
            <p className="text-gray-500 text-sm mt-1">Nhập thông tin chi tiết cho bó hoa.</p>
          </div>
          <Link
            to="/admin/products"
            className="w-10 h-10 rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-500 transition"
          >
            <X className="w-5 h-5" />
          </Link>
        </div>

        {error && (
          <div className="mb-6 bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-xl text-sm font-medium">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-6">
          <div>
            <label className="block text-gray-700 font-bold mb-2 text-sm uppercase tracking-wide">
              Tên Hoa <span className="text-pink-500">*</span>
            </label>
            <input
              type="text"
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              placeholder="Ví dụ: Bó Hoa Hồng Đỏ Lãng Mạn"
              className="w-full border border-gray-200 px-4 py-3 rounded-xl bg-gray-50 focus:outline-none focus:border-pink-400"
            />
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div>
              <label className="block text-gray-700 font-bold mb-2 text-sm uppercase tracking-wide">
                Giá Tiền (VNĐ) <span className="text-pink-500">*</span>
              </label>
              <input
                type="number"
                required
                min={0}
                value={form.price}
                onChange={(e) => setForm({ ...form, price: e.target.value })}
                placeholder="0"
                className="w-full border border-gray-200 px-4 py-3 rounded-xl bg-gray-50 focus:outline-none focus:border-pink-400"
              />
            </div>

            <div>
              <label className="block text-gray-700 font-bold mb-2 text-sm uppercase tracking-wide">
                Danh Mục
              </label>
              <select
                value={form.categoryId}
                onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
                className="w-full border border-gray-200 px-4 py-3 rounded-xl bg-gray-50 focus:outline-none focus:border-pink-400"
              >
                <option value="">-- Chọn danh mục --</option>
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.name}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div>
            <label className="block text-gray-700 font-bold mb-2 text-sm uppercase tracking-wide">
              Hình Ảnh
            </label>
            <div className="flex items-start gap-6 p-4 border border-dashed border-gray-300 rounded-xl bg-gray-50">
              {form.image ? (
                <img
                  src={productImageUrl(form.image)}
                  alt={form.name}
                  className="w-24 h-24 object-cover rounded-lg shadow-md"
                />
              ) : (
                <div className="w-24 h-24 bg-gray-200 rounded-lg flex items-center justify-center text-gray-400">
                  <ImageIcon className="w-7 h-7" />
                </div>
              )}
              <div className="flex-1">
                <input
                  type="file"
                  accept="image/*"
                  onChange={(e) => setImageFile(e.target.files?.[0] || null)}
                  className="block w-full text-sm text-gray-500 file:mr-4 file:py-2 file:px-4 file:rounded-full file:border-0 file:text-sm file:font-semibold file:bg-pink-50 file:text-pink-600 hover:file:bg-pink-100 cursor-pointer"
                />
                <p className="text-xs text-gray-400 mt-2 italic">
                  Hỗ trợ: JPG, PNG, WEBP, GIF (tối đa 5MB). Nếu không chọn, sẽ giữ nguyên ảnh cũ.
                </p>
              </div>
            </div>
          </div>

          <div>
            <label className="block text-gray-700 font-bold mb-2 text-sm uppercase tracking-wide">
              Mô Tả Chi Tiết
            </label>
            <textarea
              rows={4}
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              placeholder="Viết vài dòng giới thiệu về bó hoa này..."
              className="w-full border border-gray-200 p-4 rounded-xl bg-gray-50 focus:outline-none focus:border-pink-400"
            />
          </div>

          <label className="flex items-center gap-3 cursor-pointer">
            <input
              type="checkbox"
              checked={form.active}
              onChange={(e) => setForm({ ...form, active: e.target.checked })}
              className="w-5 h-5 accent-pink-500 rounded"
            />
            <span className="text-gray-700 font-bold text-sm">Hiển thị bán trên cửa hàng</span>
          </label>

          <div className="flex justify-end gap-4 pt-6 border-t border-gray-100">
            <Link
              to="/admin/products"
              className="px-6 py-3 rounded-full text-gray-600 font-bold hover:bg-gray-100 transition"
            >
              Hủy Bỏ
            </Link>
            <button
              type="submit"
              disabled={saving}
              className="px-8 py-3 bg-pink-500 text-white rounded-full font-bold shadow-lg shadow-pink-200 hover:bg-pink-600 transition inline-flex items-center gap-2 cursor-pointer"
            >
              <Save className="w-4 h-4" /> {saving ? 'Đang lưu...' : 'Lưu Sản Phẩm'}
            </button>
          </div>
        </form>
      </div>
    </AdminLayout>
  );
}
