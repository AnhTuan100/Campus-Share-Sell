# Campus Share & Sell

Campus Share & Sell là project web giúp sinh viên trong trường đăng bài thanh lý, bán hoặc cho thuê đồ dùng như giáo trình, đồ điện tử, máy ảnh, trang phục, lều trại và các vật dụng học tập/sinh hoạt khác.

## Công nghệ sử dụng

| Phần | Công nghệ |
| --- | --- |
| Frontend | Angular 21, TypeScript, Bootstrap 5, Bootstrap Icons |
| Backend | Java 21, Spring Boot 3.4.1, Spring Web, Spring Data JPA, Spring Security, Cloudinary Java SDK (`cloudinary-http5`) |
| Database | PostgreSQL, dùng Supabase làm database cloud |
| Xác thực | JWT, BCrypt password encoder |
| Bên thứ ba | Supabase PostgreSQL, Cloudinary, OpenStreetMap Nominatim, Google Maps link |

## Tích hợp bên thứ ba

| Dịch vụ | Mục đích sử dụng |
| --- | --- |
| Supabase PostgreSQL | Lưu dữ liệu chính của hệ thống bằng PostgreSQL cloud |
| Cloudinary | Upload ảnh đại diện sản phẩm, trả về URL ảnh để lưu vào field `hinhAnh` |
| OpenStreetMap Nominatim | Lấy địa chỉ gần đúng khi người dùng gửi vị trí trong chat |
| Google Maps link | Mở vị trí người dùng gửi trong chat bằng Google Maps |

## Chức năng Frontend

| Màn hình / Component | Chức năng | API liên quan |
| --- | --- | --- | 
| `TrangChu` | Hiển thị giới thiệu ngắn, form đăng bài khi đã đăng nhập, chọn 1 ảnh sản phẩm bằng `input type="file"`, nhúng danh sách sản phẩm | `GET /api/danh-muc`, `POST /api/san-pham` | 
| `SanPhamList` | Hiển thị danh sách sản phẩm kèm ảnh từ `hinhAnh`, tìm kiếm, chuyển sang chi tiết, sửa/xóa nếu là chủ bài hoặc admin | `GET /api/san-pham`, `GET /api/san-pham/search`, `DELETE /api/san-pham/{id}` | 
| `SanPhamDetail` | Xem chi tiết kèm ảnh, sửa bài, chọn ảnh mới khi cập nhật, xóa bài, đặt mua/thuê, mở chat, xem người mua đang trao đổi nếu là chủ bài | `GET/PUT/DELETE /api/san-pham/{id}`, `POST /api/giao-dich/dat-hang/{id}`, `POST /api/phong-chat` | 
| `Login` | Đăng nhập, lưu token và thông tin user vào `localStorage` | `POST /api/auth/login` | 
| `Register` | Đăng ký tài khoản sinh viên | `POST /api/auth/register` | 
| `Profile` | Xem/sửa thông tin cá nhân, xem lịch sử mua/thuê, lịch sử bán/cho thuê, bài đăng của tôi | `GET/PUT /api/user/profile`, `GET /api/giao-dich/cua-toi`, `GET /api/giao-dich/ban-ra`, `POST /api/giao-dich/ket-thuc/{id}` | 
| `Chat` | Gửi/nhận tin nhắn text, gửi vị trí, tự tải lại tin nhắn theo chu kỳ | `GET /api/tin-nhan/phong-chat/{id}`, `POST /api/tin-nhan` |
| `AdminDashboard` | Xem thống kê tổng người dùng, sản phẩm, danh mục, giao dịch | `GET /api/admin/dashboard` | 

## Chức năng Backend

| Controller | Service | Chức năng | Endpoint chính |
| --- | --- | --- | --- |
| `AuthController` | `AuthService`, `JwtService` | Đăng ký, đăng nhập, mã hóa mật khẩu, tạo JWT | `POST /api/auth/register`, `POST /api/auth/login` |
| `SanPhamController` | `SanPhamService`, `CloudinaryService` | CRUD sản phẩm, upload 1 ảnh sản phẩm bằng `MultipartFile`, lưu URL ảnh vào `hinhAnh`, tìm kiếm, lọc theo danh mục, bài đăng của tôi | `GET/POST /api/san-pham`, `GET/PUT/DELETE /api/san-pham/{id}`, `GET /api/san-pham/my-posts` |
| `DanhMucController` | `DanhMucService` | Lấy danh mục sản phẩm | `GET /api/danh-muc` |
| `GiaoDichController` | `GiaoDichService` | Đặt hàng, xem lịch sử mua/bán, kết thúc thuê | `POST /api/giao-dich/dat-hang/{sanPhamId}`, `GET /api/giao-dich/cua-toi`, `GET /api/giao-dich/ban-ra`, `POST /api/giao-dich/ket-thuc/{giaoDichId}` |
| `UserController` | `UserService` | Xem và cập nhật thông tin cá nhân | `GET /api/user/profile`, `PUT /api/user/profile` |
| `PhongChatController` | `PhongChatService` | Tạo/lấy phòng chat theo sản phẩm, chủ bài xem danh sách người mua đang trao đổi | `POST /api/phong-chat`, `GET /api/phong-chat/san-pham/{sanPhamId}` |
| `TinNhanController` | `TinNhanService` | Gửi tin nhắn text/vị trí, lấy tin nhắn theo phòng chat | `POST /api/tin-nhan`, `GET /api/tin-nhan/phong-chat/{phongChatId}` |
| `AdminController` | `AdminService` | Thống kê dashboard admin | `GET /api/admin/dashboard` |

## Bảng API chính

| Method | Endpoint | Quyền | Mục đích |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Đăng ký tài khoản |
| `POST` | `/api/auth/login` | Public | Đăng nhập và nhận JWT |
| `GET` | `/api/san-pham` | Public | Lấy sản phẩm còn sẵn |
| `GET` | `/api/san-pham/{id}` | Public | Xem chi tiết sản phẩm |
| `GET` | `/api/san-pham/search?keyword=...` | Public | Tìm kiếm theo tiêu đề |
| `POST` | `/api/san-pham` | Đăng nhập | Đăng bài sản phẩm; hỗ trợ JSON cũ hoặc `multipart/form-data` có ảnh |
| `PUT` | `/api/san-pham/{id}` | Chủ bài hoặc admin | Cập nhật bài đăng; hỗ trợ JSON cũ hoặc `multipart/form-data` khi đổi ảnh |
| `DELETE` | `/api/san-pham/{id}` | Chủ bài hoặc admin | Xóa bài đăng |
| `GET` | `/api/san-pham/my-posts` | Đăng nhập | Lấy bài đăng của tôi |
| `GET` | `/api/danh-muc` | Public | Lấy danh mục |
| `POST` | `/api/giao-dich/dat-hang/{sanPhamId}` | Đăng nhập | Tạo giao dịch mua/thuê |
| `GET` | `/api/giao-dich/cua-toi` | Đăng nhập | Lịch sử mua/thuê |
| `GET` | `/api/giao-dich/ban-ra` | Đăng nhập | Lịch sử bán/cho thuê |
| `POST` | `/api/giao-dich/ket-thuc/{giaoDichId}` | Người bán/chủ bài | Xác nhận kết thúc thuê, trả sản phẩm về `AVAILABLE` |
| `GET` | `/api/user/profile` | Đăng nhập | Xem thông tin cá nhân |
| `PUT` | `/api/user/profile` | Đăng nhập | Cập nhật thông tin cá nhân |
| `POST` | `/api/phong-chat` | Đăng nhập | Tạo hoặc lấy phòng chat theo sản phẩm |
| `GET` | `/api/phong-chat/san-pham/{sanPhamId}` | Chủ bài hoặc admin | Xem người mua đang trao đổi |
| `GET` | `/api/tin-nhan/phong-chat/{phongChatId}` | Người trong phòng hoặc admin | Lấy tin nhắn |
| `POST` | `/api/tin-nhan` | Người trong phòng hoặc admin | Gửi tin nhắn |
| `GET` | `/api/admin/dashboard` | Admin | Xem thống kê hệ thống |

## Entity chính

| Entity | Ý nghĩa |
| --- | --- |
| `NguoiDung` | Tài khoản người dùng, gồm `USER` và `ADMIN` |
| `SanPham` | Bài đăng sản phẩm bán hoặc cho thuê |
| `DanhMuc` | Danh mục sản phẩm |
| `GiaoDich` | Giao dịch mua/thuê |
| `PhongChat` | Phòng chat giữa người mua và người bán theo sản phẩm |
| `TinNhan` | Tin nhắn text hoặc vị trí |

## Cài đặt và chạy project

### 1. Chuẩn bị

- JDK 21.
- Node.js bản LTS.
- PostgreSQL hoặc Supabase PostgreSQL.
- IntelliJ IDEA cho backend, VS Code cho frontend.

### 2. Cấu hình backend

Tạo file local config:

```bash
cd backend/src/main/resources
copy application-local.properties.example application-local.properties
```

Mở `application-local.properties` và điền:

```properties
spring.datasource.url=jdbc:postgresql://YOUR_HOST:5432/YOUR_DB
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD
jwt.secret=your-secret-key-at-least-32-characters-long
cloudinary.cloud-name=YOUR_CLOUD_NAME
cloudinary.api-key=YOUR_API_KEY
cloudinary.api-secret=YOUR_API_SECRET
```

Lưu ý:

- `jwt.secret` cần tối thiểu 32 ký tự.
- `cloudinary.api-secret` chỉ đặt ở backend, không đưa vào frontend.
- File `application-local.properties` không được commit.

Chạy backend:

```bash
cd backend
.\mvnw.cmd spring-boot:run
```

API chạy tại:

```text
http://localhost:8080/api
```

### 3. Chạy frontend

```bash
cd frontend
npm install
npm start
```

Frontend chạy tại:

```text
http://localhost:4200
```

Frontend đang gọi API qua:

```ts
http://localhost:8080/api
```

## Chạy test

Backend:

```bash
cd backend
.\mvnw.cmd test
```

Frontend:

```bash
cd frontend
npm test -- --watch=false
```
