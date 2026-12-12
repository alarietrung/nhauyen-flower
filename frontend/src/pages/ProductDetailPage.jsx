import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Phone, ShoppingBag } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useApp } from '../context/AppContext';
import Layout from '../components/Layout';
import { formatVnd, productImageUrl } from '../utils/format';

export default function ProductDetailPage() {
  const { id } = useParams();
  const { addToCart, shopPhone } = useApp();
  const [product, setProduct] = useState(null);
  const [loading, setLoading] = useState(true);
  const [notFound, setNotFound] = useState(false);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setNotFound(false);

    apiRequest(`/api/products/${id}`)
      .then((data) => {
        if (!cancelled) setProduct(data);
      })
      .catch(() => {
        if (!cancelled) setNotFound(true);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [id]);

  return (
    <Layout showCategories={false}>
      <div className="container mx-auto px-4 py-12">
        {loading ? (
          <div className="max-w-5xl mx-auto h-96 bg-white rounded-2xl animate-pulse" />
        ) : notFound || !product ? (
          <div className="text-center py-20">
            <h2 className="text-2xl font-bold text-gray-500">Opps! Không tìm thấy sản phẩm này.</h2>
            <Link to="/" className="text-pink-600 mt-4 inline-block hover:underline font-bold">
              Về trang chủ
            </Link>
          </div>
        ) : (
          <div className="bg-white rounded-2xl shadow-xl overflow-hidden max-w-5xl mx-auto">
            <div className="grid grid-cols-1 md:grid-cols-2">
              <div className="bg-gray-100 p-8 flex items-center justify-center">
                <img
                  src={productImageUrl(product.image)}
                  alt={product.name}
                  decoding="async"
                  className="w-full h-auto object-cover rounded-lg shadow-lg max-h-[500px]"
                />
              </div>

              <div className="p-8 md:p-12 flex flex-col justify-center">
                <span className="text-pink-500 font-bold uppercase tracking-wider text-sm mb-2">
                  {product.category?.name || 'Sản phẩm nổi bật'}
                </span>

                <h1 className="text-4xl font-heading font-bold text-gray-900 mb-4">{product.name}</h1>

                <p className="text-3xl font-bold text-pink-600 mb-6">{formatVnd(product.price)}</p>

                <div className="text-gray-600 mb-8 leading-relaxed whitespace-pre-line">
                  {product.description || 'Hoa tươi được thiết kế tinh tế trong ngày.'}
                </div>

                <div className="flex flex-col sm:flex-row gap-4">
                  <button
                    type="button"
                    onClick={() => addToCart(product.id)}
                    className="bg-pink-400 hover:bg-pink-500 text-white py-3 px-8 rounded-full text-lg font-bold shadow-lg shadow-pink-200 transition inline-flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <ShoppingBag className="w-5 h-5" /> Đặt Mua Ngay
                  </button>

                  <a
                    href={`tel:${shopPhone}`}
                    className="border-2 border-pink-400 text-pink-600 py-3 px-8 rounded-full font-bold hover:bg-pink-50 transition text-center inline-flex items-center justify-center gap-2"
                  >
                    <Phone className="w-4 h-4" /> Gọi Tư Vấn
                  </a>
                </div>

                <p className="mt-6 text-sm text-gray-400 italic">
                  * Cam kết hoa tươi trong ngày. Giao hàng nhanh tại Trảng Bom.
                </p>
              </div>
            </div>
          </div>
        )}
      </div>
    </Layout>
  );
}
