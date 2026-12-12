import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { apiRequest } from '../api/client';

export default function ForgotPasswordPage() {
  const navigate = useNavigate();
  const [step, setStep] = useState(1); // 1: email, 2: otp, 3: reset password
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [infoMessage, setInfoMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleRequestOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data = await apiRequest('/api/auth/forgot-password', {
        method: 'POST',
        body: { email },
      });
      setEmail(data.email || email);
      setInfoMessage(data.message);
      setStep(2);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data = await apiRequest('/api/auth/verify-otp', {
        method: 'POST',
        body: { email, otp },
      });
      setResetToken(data.resetToken);
      setInfoMessage('');
      setStep(3);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await apiRequest('/api/auth/reset-password', {
        method: 'POST',
        body: { email, token: resetToken, password, confirmPassword },
      });
      navigate('/login?reset_success=true');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="bg-gray-100 flex items-center justify-center min-h-screen px-4">
      <div className="bg-white p-8 rounded-2xl shadow-lg w-full max-w-md text-center">
        {step === 1 && (
          <>
            <h2 className="text-2xl font-bold text-gray-800 mb-2">Quên Mật Khẩu?</h2>
            <p className="text-gray-500 mb-6">Nhập email của bạn để lấy lại mật khẩu.</p>
            {error && <div className="bg-red-100 text-red-600 p-3 rounded mb-4 text-sm">{error}</div>}
            <form onSubmit={handleRequestOtp}>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="Nhập email của bạn"
                className="w-full border border-gray-300 p-3 rounded-lg mb-4 focus:outline-none focus:border-pink-500"
              />
              <button
                type="submit"
                disabled={loading}
                className="w-full bg-pink-500 text-white font-bold py-3 rounded-lg hover:bg-pink-600 transition cursor-pointer"
              >
                {loading ? 'Đang gửi...' : 'Gửi Yêu Cầu'}
              </button>
            </form>
            <Link to="/login" className="block mt-4 text-gray-500 hover:text-pink-600 text-sm">
              Quay lại đăng nhập
            </Link>
          </>
        )}

        {step === 2 && (
          <>
            <h2 className="text-2xl font-bold text-gray-800 mb-2">Nhập Mã OTP</h2>
            <p className="text-gray-500 mb-4">Nhập mã 6 số đã gửi tới email của bạn.</p>
            {infoMessage && <div className="bg-blue-50 text-blue-700 p-3 rounded mb-4 text-sm">{infoMessage}</div>}
            {error && <div className="bg-red-100 text-red-600 p-3 rounded mb-4 text-sm">{error}</div>}
            <form onSubmit={handleVerifyOtp}>
              <input
                type="text"
                required
                maxLength={6}
                value={otp}
                onChange={(e) => setOtp(e.target.value)}
                placeholder="Nhập mã 6 số (VD: 123456)"
                className="w-full border border-gray-300 p-3 rounded-lg mb-4 text-center text-xl tracking-widest focus:outline-none focus:border-pink-500"
              />
              <button
                type="submit"
                disabled={loading}
                className="w-full bg-pink-500 text-white font-bold py-3 rounded-lg hover:bg-pink-600 transition cursor-pointer"
              >
                {loading ? 'Đang xác thực...' : 'Xác Thực'}
              </button>
            </form>
            <button
              type="button"
              onClick={() => {
                setStep(1);
                setError('');
              }}
              className="mt-4 text-sm text-gray-500 hover:text-pink-600 cursor-pointer"
            >
              Gửi lại mã hoặc đổi email
            </button>
          </>
        )}

        {step === 3 && (
          <>
            <h2 className="text-2xl font-bold text-gray-800 mb-6">Đặt Mật Khẩu Mới</h2>
            {error && <div className="bg-red-100 text-red-600 p-3 rounded mb-4 text-sm">{error}</div>}
            <form onSubmit={handleResetPassword} className="space-y-4">
              <input
                type="password"
                required
                minLength={6}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Nhập mật khẩu mới (tối thiểu 6 ký tự)"
                className="w-full border border-gray-300 p-3 rounded-lg focus:outline-none focus:border-pink-500"
              />
              <input
                type="password"
                required
                minLength={6}
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                placeholder="Nhập lại mật khẩu mới"
                className="w-full border border-gray-300 p-3 rounded-lg focus:outline-none focus:border-pink-500"
              />
              <button
                type="submit"
                disabled={loading}
                className="w-full bg-pink-500 text-white font-bold py-3 rounded-lg hover:bg-pink-600 transition cursor-pointer"
              >
                {loading ? 'Đang lưu...' : 'Lưu Mật Khẩu'}
              </button>
            </form>
          </>
        )}
      </div>
    </div>
  );
}
