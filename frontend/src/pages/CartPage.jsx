import { Link } from 'react-router-dom';
import { ArrowLeft, ArrowRight, ShoppingBasket, Trash2 } from 'lucide-react';
import { useApp } from '../context/AppContext';
import Layout from '../components/Layout';
import { formatVnd, productImageUrl } from '../utils/format';

export default function CartPage() {
  const { cart, updateCartQty, removeCartItem, clearCart } = useApp();

  const handleClear = async () => {
    if (window.confirm('Bạn có chắc muốn xóa hết giỏ hàng?')) {
      await clearCart();
    }
  };

  return (
    <Layout showSearch={false} showCategories={false}>
      <div className="container mx-auto max-w-5xl px-4 py-8">
        <div className="bg-white rounded-xl shadow-lg p-6 md:p-8">
          <div className="flex flex-col md:flex-row justify-between items-center mb-8 border-b pb-4">
            <h1 className="text-2xl md:text-3xl font-bold text-gray-800 mb-4 md:mb-0">
              Giỏ Hàng Của Bạn
            </h1>
            <Link to="/" className="text-pink-600 hover:underline font-bold inline-flex items-center gap-2">
              <ArrowLeft className="w-4 h-4" /> Tiếp tục mua sắm
            </Link>
          </div>

          {cart.items.length > 0 ? (
            <>
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse min-w-[600px]">
                  <thead>
                    <tr className="text-gray-500 border-b bg-gray-50">
                      <th className="py-3 px-2">Sản phẩm</th>
                      <th className="py-3 px-2">Giá</th>
                      <th className="py-3 px-2 text-center">Số lượng</th>
                      <th className="py-3 px-2">Thành tiền</th>
                      <th className="py-3 px-2" />
                    </tr>
                  </thead>
                  <tbody>
                    {cart.items.map((item) => (
                      <tr key={item.id} className="border-b hover:bg-gray-50 transition">
                        <td className="py-4 px-2 flex items-center gap-4">
                          <img
                            src={productImageUrl(item.image)}
                            alt={item.name}
                            loading="lazy"
                            className="w-16 h-16 object-cover rounded shadow-sm"
                          />
                          <span className="font-bold text-gray-800">{item.name}</span>
                        </td>
                        <td className="py-4 px-2 text-gray-600">{formatVnd(item.price)}</td>
                        <td className="py-4 px-2 text-center">
                          <input
                            type="number"
                            min={1}
                            max={999}
                            value={item.quantity}
                            onChange={(e) => updateCartQty(item.id, Number(e.target.value))}
                            className="w-16 border border-gray-300 rounded px-2 py-1 text-center focus:border-pink-500 focus:outline-none"
                          />
                        </td>
                        <td className="py-4 px-2 font-bold text-pink-600">
                          {formatVnd(item.lineTotal)}
                        </td>
                        <td className="py-4 px-2 text-right">
                          <button
                            type="button"
                            onClick={() => removeCartItem(item.id)}
                            title="Xóa món này"
                            className="text-gray-400 hover:text-red-500 transition p-1 cursor-pointer"
                          >
                            <Trash2 className="w-5 h-5" />
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <div className="mt-8 flex flex-col items-end border-t pt-6">
                <div className="text-2xl font-bold text-gray-800 mb-6">
                  Tổng cộng:{' '}
                  <span className="text-pink-600 text-3xl">{formatVnd(cart.totalAmount)}</span>
                </div>
                <div className="flex flex-col sm:flex-row gap-4 w-full sm:w-auto">
                  <button
                    type="button"
                    onClick={handleClear}
                    className="px-6 py-3 border-2 border-red-100 text-red-500 rounded-full hover:bg-red-50 font-bold text-center transition inline-flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Trash2 className="w-4 h-4" /> Xóa Hết
                  </button>
                  <Link
                    to="/checkout"
                    className="px-8 py-3 bg-pink-500 text-white rounded-full hover:bg-pink-600 shadow-lg font-bold shadow-pink-200 transition transform hover:-translate-y-0.5 inline-flex items-center justify-center gap-2"
                  >
                    Thanh Toán Ngay <ArrowRight className="w-4 h-4" />
                  </Link>
                </div>
              </div>
            </>
          ) : (
            <div className="text-center py-20 bg-gray-50 rounded-lg border-2 border-dashed border-gray-200">
              <div className="inline-flex p-4 bg-white rounded-full shadow-sm mb-4">
                <ShoppingBasket className="w-10 h-10 text-pink-300" />
              </div>
              <h2 className="text-xl font-bold text-gray-800 mb-2">Giỏ hàng của bạn đang trống</h2>
              <p className="text-gray-500 mb-6">
                Hãy chọn những bó hoa tươi thắm nhất để gửi tặng người thương nhé!
              </p>
              <Link
                to="/"
                className="inline-block px-8 py-3 bg-pink-500 text-white rounded-full hover:bg-pink-600 font-bold transition shadow-lg shadow-pink-200"
              >
                Mua sắm ngay
              </Link>
            </div>
          )}
        </div>
      </div>
    </Layout>
  );
}
