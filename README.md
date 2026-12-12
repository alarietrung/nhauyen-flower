# 🌸 Nhã Uyên Flower - Website Bán Hoa Tươi (React + Spring Boot)

Nhã Uyên Flower là website thương mại điện tử kinh doanh hoa tươi, xây dựng theo kiến trúc **React SPA (JavaScript/JSX + Vite + Tailwind CSS v4)** kết hợp **Spring Boot 4.0.2 REST API**, **Spring Security (Session Cookie + CSRF)**, **Spring Data JPA** và **Flyway**.

---

## 🚀 Công Nghệ Sử Dụng (Tech Stack)

### Frontend (JavaScript / React SPA)
- **Framework**: React 19 + React Router 7 + Vite 6 (`frontend/`)
- **Styling & Icons**: Tailwind CSS v4 (`@tailwindcss/vite`), Lucide Icons (`lucide-react`), Google Fonts (`Quicksand`, `Playfair Display`)
- **Đóng gói**: Build tĩnh vào `src/main/resources/static/` để chạy chung một cổng `8081` với Spring Boot (và hỗ trợ Vite dev server proxy cổng `5173`)
- **Tối ưu ảnh**: Ảnh tĩnh định dạng WebP + fallback resolver tại `/images/**` + `loading="lazy"`

### Backend (Spring Boot REST API)
- **Ngôn ngữ**: Java 17+ (chạy qua Maven Wrapper `./mvnw` / `./mvnw.cmd`)
- **Framework**: Spring Boot 4.0.2 (Web MVC, REST API `/api/**`, Data JPA, Validation, Mail, Async)
- **Database & Migration**: MySQL / MariaDB (runtime) + H2 in-memory (test) + **Flyway** (`V1__init_schema.sql`)
- **Bảo mật**: Spring Security (Session Cookie + `CookieCsrfTokenRepository` `XSRF-TOKEN` / `X-XSRF-TOKEN`, BCrypt, phân quyền `ROLE_ADMIN`, OTP quên mật khẩu `SecureRandom` + hash + hết hạn 5 phút + giới hạn 5 lần thử + one-time reset token)
- **Upload ảnh**: Kiểm tra định dạng, magic bytes/ImageIO, giới hạn 5MB, đổi tên bằng UUID và lưu ra thư mục cấu hình ngoài JAR (`app.upload.dir`)

---

## ✨ Tính Năng Chính

### 1. Phân hệ Khách Hàng (`/`, `/product/:id`, `/cart`, `/checkout`, `/profile`)
- Trang chủ, tìm kiếm theo tên, lọc theo danh mục, phân trang giữ nguyên bộ lọc.
- Xem chi tiết sản phẩm, gọi tư vấn trực tiếp (`tel:`).
- Giỏ hàng session: thêm nhanh bằng API với toast thông báo & badge số lượng đồng bộ trực tiếp trên Header.
- Đặt hàng (`@Transactional`): kiểm tra giỏ hàng, validate dữ liệu, tính tổng tiền theo giá hiện hành từ DB (`BigDecimal`), gửi email hóa đơn chi tiết bất đồng bộ (`@Async`).
- Tài khoản: Đăng ký, Đăng nhập/Đăng xuất, Quên mật khẩu 3 bước OTP qua email, Hồ sơ cá nhân & Lịch sử đơn hàng.

### 2. Phân hệ Quản Trị (`/admin/**`, yêu cầu `ROLE_ADMIN`)
- **Dashboard**: Thống kê tổng doanh thu (tính trực tiếp bằng query DB, loại trừ đơn `CANCELLED`), tổng sản phẩm đang bán, danh mục, đơn hàng & số đơn chờ duyệt.
- **Sản phẩm**: Tìm kiếm & phân trang, thêm/sửa/upload ảnh an toàn, soft delete (`active = false`) cho sản phẩm đã từng có trong đơn hàng.
- **Danh mục**: Thêm/sửa/xóa trực tiếp, chặn xóa khi vẫn còn sản phẩm.
- **Đơn hàng**: Tìm kiếm theo tên/SĐT, lọc theo trạng thái (`OrderStatus`), phân trang và cập nhật trạng thái xử lý.

---

## 🛠️ Hướng Dẫn Cài Đặt & Chạy Dự Án

### Bước 1: Chuẩn bị Database
1. Khởi động MySQL / MariaDB (ví dụ XAMPP).
2. Tạo database mới tên `nhauyen_flower_db` (Flyway sẽ tự tạo bảng từ `src/main/resources/db/migration/V1__init_schema.sql`).

### Bước 2: Cấu hình cục bộ
Sao chép file mẫu `application-local.properties.example` thành `application-local.properties` (đã có trong `.gitignore`) và điền cấu hình DB, Gmail App Password và `app.admin.password`.

### Bước 3: Build Frontend, Chạy Test & Khởi động
- Build React SPA vào `src/main/resources/static/` (chỉ cần chạy khi sửa code `frontend/`):
  ```bash
  cd frontend
  npm install
  npm run build
  ```
- Hoặc chạy Vite dev mode (cổng `5173`, tự proxy `/api` và `/images` sang Spring Boot `8081`):
  ```bash
  cd frontend
  npm run dev
  ```
- Chạy toàn bộ test (dùng H2 in-memory cô lập):
  ```bash
  ./mvnw.cmd test
  ```
- Chạy ứng dụng (chung 1 cổng `http://localhost:8081`):
  ```bash
  ./mvnw.cmd spring-boot:run
  ```
- Đóng gói file JAR production:
  ```bash
  ./mvnw.cmd clean package
  ```

---

## 📂 Cấu Trúc Thư Mục Chính
```text
frontend/src
├── api/            # Fetch client tự động gửi X-XSRF-TOKEN cookie/header
├── components/     # Layout (Storefront Header/Footer/Toast) & AdminLayout
├── context/        # AppContext (Auth state, Cart state, Categories, Toast)
├── pages/          # Home, ProductDetail, Cart, Checkout, Auth/OTP, Profile, Admin/*
└── utils/          # Định dạng tiền VND, ngày giờ, URL ảnh

src/main/java/com/nhauyen/flower
├── config/         # SecurityConfig (SPA Cookie CSRF), WebConfig, DataSeeder
├── controller/     # REST Controllers (/api/**), ApiExceptionHandler, SpaForwardController
├── dto/            # Form & API Response DTOs
├── entity/         # JPA Entities & OrderStatus enum
├── model/          # CartItem
├── repository/     # Spring Data JPA Repositories (@EntityGraph, @Query)
└── service/        # Business Logic (Product, Category, Order, User, Cart, Email, ImageStorage)
```
