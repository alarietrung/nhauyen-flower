import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Clock, UserCircle } from 'lucide-react';
import { apiRequest } from '../../api/client';
import AdminLayout from '../../components/AdminLayout';
import { formatDateTime, formatVnd, productImageUrl } from '../../utils/format';

export default function AdminOrderDetailPage() {
  const { id } = useParams();
  const [order, setOrder] = useState(null);
  const [statuses, setStatuses] = useState([]);
  const [selectedStatus, setSelectedStatus] = useState('');
  const [feedback, setFeedback] = useState({ type: '', text: '' });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    apiRequest(`/api/admin/orders/${id}`)
      .then((data) => {
        setOrder(data.order);
        setStatuses(data.statuses || []);
        setSelectedStatus(data.order?.status || '');
      })
      .catch((err) => setFeedback({ type: 'error', text: err.message }))
      .finally(() => setLoading(false));
  }, [id]);

  const handleUpdateStatus = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', text: '' });
    try {
      const res = await apiRequest(`/api/admin/orders/${id}/status`, {
        method: 'PATCH',
        body: { status: selectedStatus },
      });
      setOrder(res.order);
      setFeedback({ type: 'success', text: res.message || 'Đã cập nhật trạng thái đơn hàng!' });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  return (
    <AdminLayout>
      <div className="bg-white p-6 md:p-10 rounded-3xl shadow-xl max-w-5xl mx-auto border border-gray-100">
        {loading ? (
          <div className="py-12 text-center text-gray-400">Đang tải chi tiết đơn hàng...</div>
        ) : !order ? (
          <div className="py-12 text-center">
            <p className="text-red-600 font-bold mb-4">{feedback.text || 'Không tìm thấy đơn hàng.'}</p>
            <Link to="/admin/orders" className="text-pink-600 font-bold hover:underline">
              Quay lại danh sách đơn
            </Link>
          </div>
        ) : (
          <>
            <div className="flex flex-col md:flex-row justify-between items-start md:items-center mb-8 border-b border-gray-100 pb-6">
              <div>
                <div className="flex items-center gap-3 mb-1">
                  <h1 className="text-3xl font-heading font-bold text-gray-800">
                    Đơn hàng <span className="text-pink-600">#{order.id}</span>
                  </h1>
                  <span
                    className={`${order.badgeClass} px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wide`}
                  >
                    {order.statusLabel}
                  </span>
                </div>
                <p className="text-gray-500 text-sm inline-flex items-center gap-1.5">
                  <Clock className="w-4 h-4" /> Ngày đặt: {formatDateTime(order.createdAt)}
                </p>
              </div>
              <Link
                to="/admin/orders"
                className="mt-4 md:mt-0 px-5 py-2 rounded-full bg-gray-100 text-gray-600 hover:bg-gray-200 font-bold text-sm transition inline-flex items-center gap-2"
              >
                <ArrowLeft className="w-4 h-4" /> Quay lại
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

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
              <div className="lg:col-span-1 space-y-6">
                <div className="bg-gray-50 p-6 rounded-2xl border border-gray-100">
                  <h3 className="font-heading font-bold text-gray-800 text-lg mb-4 flex items-center gap-2">
                    <UserCircle className="w-5 h-5 text-pink-500" /> Khách Hàng
                  </h3>
                  <div className="space-y-3 text-sm">
                    <div>
                      <p className="text-gray-400 text-xs uppercase font-bold">Họ tên</p>
                      <p className="font-bold text-gray-700 text-base">{order.customerName}</p>
                    </div>
                    <div>
                      <p className="text-gray-400 text-xs uppercase font-bold">Số điện thoại</p>
                      <p className="font-bold text-gray-700 text-base">{order.customerPhone}</p>
                    </div>
                    {order.customerEmail && (
                      <div>
                        <p className="text-gray-400 text-xs uppercase font-bold">Email</p>
                        <p className="text-gray-700">{order.customerEmail}</p>
                      </div>
                    )}
                    <div>
                      <p className="text-gray-400 text-xs uppercase font-bold">Địa chỉ</p>
                      <p className="text-gray-700 leading-relaxed">{order.customerAddress}</p>
                    </div>
                    {order.note && (
                      <div>
                        <p className="text-gray-400 text-xs uppercase font-bold">Ghi chú</p>
                        <p className="text-gray-600 italic bg-yellow-50 p-2 rounded border border-yellow-100 mt-1">
                          {order.note}
                        </p>
                      </div>
                    )}
                  </div>
                </div>

                <div className="bg-white p-6 rounded-2xl border-2 border-pink-50 shadow-sm">
                  <h3 className="font-heading font-bold text-gray-800 text-lg mb-4">
                    Cập Nhật Trạng Thái
                  </h3>
                  <form onSubmit={handleUpdateStatus} className="space-y-4">
                    <select
                      value={selectedStatus}
                      onChange={(e) => setSelectedStatus(e.target.value)}
                      className="w-full border border-gray-200 bg-gray-50 text-gray-700 py-3 px-4 rounded-xl focus:outline-none focus:bg-white focus:border-pink-500 font-bold"
                    >
                      {statuses.map((st) => (
                        <option key={st.name} value={st.name}>
                          {st.label}
                        </option>
                      ))}
                    </select>
                    <button
                      type="submit"
                      className="w-full bg-pink-600 hover:bg-pink-700 text-white font-bold py-3 px-4 rounded-xl shadow-lg shadow-pink-200 transition cursor-pointer"
                    >
                      Lưu Trạng Thái
                    </button>
                  </form>
                </div>
              </div>

              <div className="lg:col-span-2">
                <div className="bg-white rounded-2xl border border-gray-100 overflow-hidden shadow-sm">
                  <div className="bg-gray-50 px-6 py-4 border-b border-gray-100">
                    <h3 className="font-heading font-bold text-gray-800 text-lg">Sản Phẩm Đã Đặt</h3>
                  </div>

                  <table className="w-full text-left border-collapse">
                    <thead className="bg-white text-gray-500 text-xs uppercase font-bold border-b border-gray-50">
                      <tr>
                        <th className="p-4 pl-6">Sản Phẩm</th>
                        <th className="p-4 text-center">SL</th>
                        <th className="p-4 text-right">Đơn Giá</th>
                        <th className="p-4 pr-6 text-right">Thành Tiền</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-gray-50">
                      {order.items?.map((item, idx) => (
                        <tr key={idx}>
                          <td className="p-4 pl-6">
                            <div className="flex items-center gap-4">
                              <div className="h-12 w-12 rounded-lg overflow-hidden border border-gray-100 flex-shrink-0">
                                <img
                                  src={productImageUrl(item.productImage)}
                                  alt={item.productName}
                                  className="w-full h-full object-cover"
                                />
                              </div>
                              <span className="font-bold text-gray-700 text-sm md:text-base">
                                {item.productName}
                              </span>
                            </div>
                          </td>
                          <td className="p-4 text-center font-bold text-gray-600">{item.quantity}</td>
                          <td className="p-4 text-right text-gray-500 text-sm">
                            {formatVnd(item.price)}
                          </td>
                          <td className="p-4 pr-6 text-right font-bold text-gray-800">
                            {formatVnd(item.lineTotal)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                    <tfoot className="bg-gray-50">
                      <tr>
                        <td
                          colSpan={3}
                          className="p-5 text-right font-bold text-gray-500 uppercase text-xs tracking-wider"
                        >
                          Tổng Thanh Toán:
                        </td>
                        <td className="p-5 pr-6 text-right font-heading font-bold text-2xl text-pink-600">
                          {formatVnd(order.totalAmount)}
                        </td>
                      </tr>
                    </tfoot>
                  </table>
                </div>
              </div>
            </div>
          </>
        )}
      </div>
    </AdminLayout>
  );
}
