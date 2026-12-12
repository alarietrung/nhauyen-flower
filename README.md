# 🌸 Nhã Uyên Flower - Website Bán Hoa Tươi Spring Boot

Nhã Uyên Flower là website thương mại điện tử kinh doanh hoa tươi, xây dựng theo mô hình Full-stack với **Java (JDK 17+)**, **Spring Boot 4.0.2**, **Spring Security**, **Spring Data JPA**, **Flyway**, và **Thymeleaf**.

---

## 🚀 Công Nghệ Sử Dụng (Tech Stack)

### Backend
- **Ngôn ngữ**: Java 17+ (khuyến nghị JDK 17/21/25; chạy qua Maven Wrapper `./mvnw` / `./mvnw.cmd`)
- **Framework**: Spring Boot 4.0.2 (Web MVC, Data JPA, Validation, Mail, Async)
- **Database & Migration**: MySQL / MariaDB (runtime) + H2 in-memory (test) + **Flyway** (`V1__init_schema.sql`)
- **Bảo mật**: Spring Security (BCrypt, CSRF cho toàn bộ form & fetch POST, kiểm soát quyền `ROLE_ADMIN`, OTP quên mật khẩu `SecureRandom` + hash + hết hạn 5 phút + giới hạn 5 lần thử + one-time reset token)
- **Upload ảnh**: Kiểm tra định dạng, magic bytes/ImageIO, giới hạn 5MB, đổi tên bằng UUID và lưu ra thư mục cấu hình ngoài JAR (`app.upload.dir`)

### Frontend
- **Template Engine**: Thymeleaf + Fragments (`fragments/common.html`, `fragments/admin.html`)
- **Styling**: Tailwind CSS v4 (biên dịch tĩnh ra `static/css/tailwind.css`) + `static/css/style.css`
- **Icons & Fonts**: Font Awesome 6.5.2, Google Fonts (`Quicksand`, `Playfair Display`)
- **JavaScript**: Vanilla JS (`static/js/script.js` — thêm giỏ hàng AJAX kèm CSRF + toast + badge số lượng, mobile drawer admin, hiệu ứng hoa rơi)
- **Tối ưu ảnh**: Ảnh tĩnh định dạng WebP + fallback resolver tự động tại `/images/**` + `loading="lazy"`

---

## ✨ Tính Năng Chính

### 1. Phân hệ Khách Hàng
- Trang chủ, tìm kiếm theo tên, lọc theo danh mục (phân trang giữ nguyên bộ lọc).
- Xem chi tiết sản phẩm, gọi tư vấn trực tiếp (`tel:`).
- Giỏ hàng session: thêm nhanh bằng AJAX (hiển thị badge + toast) hoặc submit form thường; cập nhật/xóa qua `POST` có CSRF.
- Đặt hàng (`@Transactional`): kiểm tra giỏ hàng, validate dữ liệu, tính tổng tiền theo giá hiện hành từ DB (`BigDecimal`), gửi email hóa đơn chi tiết bất đồng bộ (`@Async`).
- Tài khoản: Đăng ký (kiểm tra trùng username & email), Đăng nhập/Đăng xuất, Quên mật khẩu qua OTP email, Hồ sơ cá nhân & Lịch sử đơn hàng.

### 2. Phân hệ Quản Trị (`/admin/**`, yêu cầu `ROLE_ADMIN`)
- **Dashboard**: Thống kê tổng doanh thu (tính trực tiếp bằng query DB, loại trừ đơn `ĐÃ HỦY`), tổng sản phẩm đang bán, danh mục, đơn hàng & số đơn chờ duyệt.
- **Sản phẩm**: Danh sách có tìm kiếm & phân trang, thêm/sửa/upload ảnh an toàn, soft delete (`active = false`) cho sản phẩm đã có trong đơn hàng.
- **Danh mục**: CRUD danh mục, chặn xóa khi vẫn còn sản phẩm.
- **Đơn hàng**: Danh sách có tìm kiếm theo tên/SĐT, lọc theo trạng thái (`OrderStatus`), phân trang và cập nhật trạng thái xử lý.

---

## 🛠️ Hướng Dẫn Cài Đặt & Chạy Dự Án

### Bước 1: Chuẩn bị Database
1. Khởi động MySQL / MariaDB (ví dụ XAMPP).
2. Tạo database mới tên `nhauyen_flower_db` (khi khởi chạy ứng dụng, Flyway sẽ tự tạo bảng từ `src/main/resources/db/migration/V1__init_schema.sql`).

### Bước 2: Cấu hình cục bộ (Không commit thông tin nhạy cảm)
Sao chép file mẫu `application-local.properties.example` thành `application-local.properties` (đã có trong `.gitignore`) và điền thông tin của bạn:
- `spring.datasource.*`: kết nối MySQL/MariaDB.
- `spring.mail.*` & `app.mail.admin-recipient`: Gmail SMTP App Password và email nhận thông báo đơn hàng.
- `app.admin.username` / `app.admin.password`: tài khoản Admin khởi tạo lần đầu (`DataSeeder`).
- `app.upload.dir`: thư mục lưu ảnh upload ngoài project (mặc định `uploads/images`).

*(Hoặc truyền trực tiếp qua biến môi trường: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `ADMIN_ORDER_EMAIL`, `APP_ADMIN_PASSWORD`, `APP_UPLOAD_DIR`, `SHOP_PHONE`).*

### Bước 3: Chạy Test & Khởi động Ứng dụng
- Chạy toàn bộ test (dùng H2 in-memory cô lập, không ảnh hưởng DB thật):
  ```bash
  ./mvnw.cmd test
  ```
- Chạy ứng dụng local (`http://localhost:8081`):
  ```bash
  ./mvnw.cmd spring-boot:run
  ```
- Đóng gói file JAR production:
  ```bash
  ./mvnw.cmd package
  ```
- Build lại Tailwind CSS khi chỉnh sửa class trong template (tùy chọn):
  ```bash
  npm install
  npm run build:css
  ```

---

## 📂 Cấu Trúc Thư Mục Chính
```text
src/main/java/com/nhauyen/flower
├── config          # SecurityConfig, WebConfig, DataSeeder
├── controller      # Web Controllers & GlobalModelAdvice
├── dto             # Form & View DTOs (Bean Validation)
├── entity          # JPA Entities & OrderStatus enum
├── model           # CartItem
├── repository      # Spring Data JPA Repositories (@EntityGraph, @Query)
└── service         # Business Logic (Product, Category, Order, User, Cart, Email, ImageStorage)

src/main/resources
├── db/migration    # Flyway SQL migrations (V1__init_schema.sql)
├── static          # CSS (tailwind.css, style.css), JS, Images (WebP + logo.png)
└── templates       # Thymeleaf fragments, storefront, auth, admin, error pages
```
