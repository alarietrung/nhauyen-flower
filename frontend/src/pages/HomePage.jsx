import { useEffect, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { ArrowDown, ChevronLeft, ChevronRight, Eye, Sprout } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useApp } from '../context/AppContext';
import Layout from '../components/Layout';
import { formatVnd, productImageUrl } from '../utils/format';

export default function HomePage() {
  const { categoryId } = useParams();
  const [searchParams, setSearchParams] = useSearchParams();
  const keyword = searchParams.get('keyword') || '';
  const pageParam = Number(searchParams.get('page') || 0);
  const page = Number.isNaN(pageParam) || pageParam < 0 ? 0 : pageParam;

  const { addToCart } = useApp();
  const [catalog, setCatalog] = useState({
    items: [],
    currentPage: 0,
    totalPages: 0,
    categoryName: '',
  });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    const params = new URLSearchParams();
    params.set('page', String(page));
    if (keyword.trim()) {
      params.set('keyword', keyword.trim());
    } else if (categoryId) {
      params.set('categoryId', categoryId);
    }

    apiRequest(`/api/products?${params.toString()}`)
      .then((data) => {
        if (!cancelled) {
          setCatalog({
            items: data.items || [],
            currentPage: data.currentPage ?? 0,
            totalPages: data.totalPages ?? 0,
            categoryName: data.categoryName || '',
          });
        }
      })
      .catch(() => {
        if (!cancelled) {
          setCatalog({ items: [], currentPage: 0, totalPages: 0, categoryName: '' });
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [keyword, categoryId, page]);

  const goToPage = (targetPage) => {
    const next = new URLSearchParams(searchParams);
    next.set('page', String(targetPage));
    setSearchParams(next);
    document.getElementById('featured')?.scrollIntoView({ behavior: 'smooth' });
  };

  let heading = 'Sản Phẩm Nổi Bật';
  if (keyword.trim()) {
    heading = `Kết quả tìm kiếm: ${keyword.trim()}`;
  } else if (catalog.categoryName) {
    heading = catalog.categoryName;
  }

  return (
    <Layout>
      <section className="hero-banner">
        <div className="hero-content max-w-2xl mx-4">
          <h1 className="font-heading text-4xl md:text-5xl font-bold mb-4 drop-shadow">
            Nhã Uyên Flower
          </h1>
          <p className="text-base md:text-lg text-pink-50 mb-6">
            Trao gửi yêu thương - Hoa tươi chất lượng tại Trảng Bom
          </p>
          <a
            href="#featured"
            className="inline-flex items-center gap-2 bg-pink-400 hover:bg-pink-500 text-white px-7 py-3 rounded-full font-semibold shadow-lg transition transform hover:-translate-y-0.5"
          >
            Khám Phá Ngay <ArrowDown className="w-4 h-4" />
          </a>
        </div>
      </section>

      <section id="featured" className="py-16 bg-rose-50/70">
        <div className="container mx-auto px-4">
          <h2 className="text-3xl font-heading font-bold text-center text-gray-800 mb-10">
            {heading}
          </h2>

          {loading ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-8">
              {[...Array(4)].map((_, idx) => (
                <div key={idx} className="bg-white rounded-xl h-80 animate-pulse border border-pink-100" />
              ))}
            </div>
          ) : catalog.items.length === 0 ? (
            <div className="text-center py-14 bg-white rounded-2xl border border-pink-100">
              <Sprout className="w-10 h-10 text-pink-300 mx-auto mb-3" />
              <p className="text-gray-500">Không tìm thấy sản phẩm phù hợp.</p>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-8">
              {catalog.items.map((product) => (
                <div
                  key={product.id}
                  className="bg-white rounded-xl shadow-sm hover:shadow-xl border border-gray-100 overflow-hidden flex flex-col transition duration-300 hover:-translate-y-1.5 group"
                >
                  <div className="relative overflow-hidden bg-gray-50 h-64">
                    <Link to={`/product/${product.id}`}>
                      <img
                        src={productImageUrl(product.image)}
                        alt={product.name}
                        loading="lazy"
                        decoding="async"
                        onError={(e) => {
                          e.currentTarget.src = 'https://placehold.co/400x500/f0f9ff/333333?text=Hoa';
                        }}
                        className="w-full h-full object-cover transition duration-500 group-hover:scale-110"
                      />
                    </Link>
                    <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-black/60 to-transparent p-4 flex justify-center opacity-0 translate-y-2 group-hover:opacity-100 group-hover:translate-y-0 transition">
                      <Link
                        to={`/product/${product.id}`}
                        className="bg-white/95 text-gray-700 hover:text-pink-600 px-4 py-1.5 rounded-full text-xs font-bold inline-flex items-center gap-1.5 shadow"
                      >
                        <Eye className="w-3.5 h-3.5" /> Xem
                      </Link>
                    </div>
                  </div>

                  <div className="p-5 flex-grow flex flex-col justify-between">
                    <div>
                      <span className="text-xs text-pink-500 font-bold uppercase">
                        {product.category?.name || 'Hoa Tươi'}
                      </span>
                      <Link to={`/product/${product.id}`}>
                        <h3 className="font-bold text-gray-800 hover:text-pink-600 transition truncate mt-1">
                          {product.name}
                        </h3>
                      </Link>
                      <p className="text-pink-500 font-bold text-lg mt-2 mb-4">
                        {formatVnd(product.price)}
                      </p>
                    </div>

                    <button
                      type="button"
                      onClick={() => addToCart(product.id)}
                      className="w-full bg-pink-400 hover:bg-pink-500 text-white py-2.5 px-4 rounded-full font-semibold text-sm transition transform hover:-translate-y-0.5 cursor-pointer"
                    >
                      Thêm vào giỏ
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}

          {catalog.totalPages > 1 && (
            <div className="flex justify-center mt-12 gap-2">
              {catalog.currentPage > 0 && (
                <button
                  type="button"
                  onClick={() => goToPage(catalog.currentPage - 1)}
                  className="w-10 h-10 rounded-full bg-white border border-gray-200 text-gray-600 hover:bg-pink-50 hover:text-pink-600 flex items-center justify-center transition cursor-pointer"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
              )}

              {[...Array(catalog.totalPages)].map((_, idx) => (
                <button
                  key={idx}
                  type="button"
                  onClick={() => goToPage(idx)}
                  className={`w-10 h-10 rounded-full font-semibold border transition cursor-pointer ${
                    catalog.currentPage === idx
                      ? 'bg-pink-400 text-white border-pink-400'
                      : 'bg-white text-gray-600 border-gray-200 hover:bg-pink-50 hover:text-pink-600'
                  }`}
                >
                  {idx + 1}
                </button>
              ))}

              {catalog.currentPage < catalog.totalPages - 1 && (
                <button
                  type="button"
                  onClick={() => goToPage(catalog.currentPage + 1)}
                  className="w-10 h-10 rounded-full bg-white border border-gray-200 text-gray-600 hover:bg-pink-50 hover:text-pink-600 flex items-center justify-center transition cursor-pointer"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
              )}
            </div>
          )}
        </div>
      </section>
    </Layout>
  );
}
