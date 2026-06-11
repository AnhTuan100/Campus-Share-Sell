# Campus Share & Sell

Campus Share & Sell là project web giúp sinh viên trong trường đăng bài thanh lý, bán hoặc cho thuê đồ dùng như giáo trình, đồ điện tử, máy ảnh, trang phục, lều trại và các vật dụng học tập/sinh hoạt khác.

Mục tiêu chính của project là có luồng dễ demo, dễ hiểu và phù hợp với bài thi/vấn đáp môn Công nghệ Web: có frontend Angular, backend Spring Boot, database PostgreSQL, đăng nhập JWT, CRUD sản phẩm, giao dịch thuê/mua, chat và trang cá nhân.

## Công nghệ sử dụng

| Phần | Công nghệ |
| --- | --- |
| Frontend | Angular 21, TypeScript, Bootstrap 5, Bootstrap Icons |
| Backend | Java 21, Spring Boot 3.4.1, Spring Web, Spring Data JPA, Spring Security |
| Database | PostgreSQL, có thể dùng Supabase làm database cloud |
| Xác thực | JWT, BCrypt password encoder |
| Test | Angular/Vitest, JUnit 5, Mockito |
| Bên thứ ba | OpenStreetMap Nominatim để lấy địa chỉ gần đúng, Google Maps link để mở vị trí |

## Luồng hoạt động chính

1. Khách truy cập trang chủ để xem danh sách sản phẩm đang còn sẵn.
2. Người dùng đăng ký hoặc đăng nhập.
3. Người dùng đăng bài bán/thanh lý hoặc cho thuê sản phẩm.
4. Người mua/thuê xem chi tiết sản phẩm, chat với người bán hoặc đặt hàng.
5. Khi đặt hàng, backend tạo giao dịch và đổi trạng thái sản phẩm:
   - `SALE` chuyển sang `SOLD`.
   - `RENT` chuyển sang `RENTED`.
6. Người bán vào trang cá nhân để xem giao dịch bán/cho thuê và xác nhận trả đồ với sản phẩm thuê.
7. Admin có thể xem thống kê tổng quan hệ thống.

## Chức năng Frontend

| Màn hình / Component | Chức năng | API liên quan | Ghi chú demo |
| --- | --- | --- | --- |
| `TrangChu` | Hiển thị giới thiệu ngắn, form đăng bài khi đã đăng nhập, nhúng danh sách sản phẩm | `GET /api/danh-muc`, `POST /api/san-pham` | Nên demo đăng bài mới |
| `SanPhamList` | Hiển thị danh sách sản phẩm, tìm kiếm, chuyển sang chi tiết, sửa/xóa nếu là chủ bài hoặc admin | `GET /api/san-pham`, `GET /api/san-pham/search`, `DELETE /api/san-pham/{id}` | Danh sách chỉ hiện sản phẩm `AVAILABLE` |
| `SanPhamDetail` | Xem chi tiết, sửa bài, xóa bài, đặt mua/thuê, mở chat, xem người mua đang trao đổi nếu là chủ bài | `GET/PUT/DELETE /api/san-pham/{id}`, `POST /api/giao-dich/dat-hang/{id}`, `POST /api/phong-chat` | Đây là màn hình nhiều logic nhất |
| `Login` | Đăng nhập, lưu token và thông tin user vào `localStorage` | `POST /api/auth/login` | Sau login quay về trang chủ |
| `Register` | Đăng ký tài khoản sinh viên | `POST /api/auth/register` | Có validate form cơ bản |
| `Profile` | Xem/sửa thông tin cá nhân, xem lịch sử mua/thuê, lịch sử bán/cho thuê, bài đăng của tôi | `GET/PUT /api/user/profile`, `GET /api/giao-dich/cua-toi`, `GET /api/giao-dich/ban-ra`, `POST /api/giao-dich/ket-thuc/{id}` | Chỉ người bán xác nhận trả đồ |
| `Chat` | Gửi/nhận tin nhắn text, gửi vị trí, tự tải lại tin nhắn theo chu kỳ | `GET /api/tin-nhan/phong-chat/{id}`, `POST /api/tin-nhan` | Gửi vị trí phụ thuộc quyền trình duyệt và mạng |
| `AdminDashboard` | Xem thống kê tổng người dùng, sản phẩm, danh mục, giao dịch | `GET /api/admin/dashboard` | Cần tài khoản role `ADMIN` |

## Chức năng Backend

| Controller | Service | Chức năng | Endpoint chính |
| --- | --- | --- | --- |
| `AuthController` | `AuthService`, `JwtService` | Đăng ký, đăng nhập, mã hóa mật khẩu, tạo JWT | `POST /api/auth/register`, `POST /api/auth/login` |
| `SanPhamController` | `SanPhamService` | CRUD sản phẩm, tìm kiếm, lọc theo danh mục, bài đăng của tôi | `GET/POST /api/san-pham`, `GET/PUT/DELETE /api/san-pham/{id}`, `GET /api/san-pham/my-posts` |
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
| `POST` | `/api/san-pham` | Đăng nhập | Đăng bài sản phẩm |
| `PUT` | `/api/san-pham/{id}` | Chủ bài hoặc admin | Cập nhật bài đăng |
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

## Trạng thái cần nhớ khi vấn đáp

| Nhóm | Giá trị | Ý nghĩa |
| --- | --- | --- |
| Loại sản phẩm | `SALE` | Sản phẩm bán/thanh lý |
| Loại sản phẩm | `RENT` | Sản phẩm cho thuê |
| Trạng thái sản phẩm | `AVAILABLE` | Còn sẵn, đang được hiển thị ở danh sách chính |
| Trạng thái sản phẩm | `SOLD` | Đã bán |
| Trạng thái sản phẩm | `RENTED` | Đang được thuê |
| Trạng thái giao dịch | `DANG_THUE` | Giao dịch thuê đang diễn ra |
| Trạng thái giao dịch | `HOAN_THANH` | Giao dịch đã hoàn thành |
| Trạng thái thanh toán | `CHUA_THANH_TOAN` | Chưa có thanh toán thật, chỉ lưu trạng thái |

## Ảnh sản phẩm

Project hiện tại **chưa có upload file ảnh thật**. Khi đăng hoặc sửa sản phẩm, người dùng nhập `URL Hình ảnh`, backend lưu vào field `hinhAnh` dạng `String`.

Nếu muốn mở rộng sau khi bảo vệ, hướng dễ hiểu nhất là dùng Cloudinary:

1. Frontend chọn file ảnh.
2. Upload ảnh lên Cloudinary.
3. Cloudinary trả về URL.
4. Lưu URL đó vào `hinhAnh` như hiện tại.

Không nên thêm upload ảnh thật ngay trước buổi bảo vệ nếu chưa có thời gian test kỹ tài khoản, secret và lỗi mạng.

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
```

Lưu ý: `jwt.secret` cần tối thiểu 32 ký tự. File `application-local.properties` không được commit.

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

## Gợi ý demo cuối kỳ

Nên demo theo thứ tự:

1. Mở trang chủ, xem danh sách sản phẩm.
2. Đăng ký hoặc đăng nhập.
3. Đăng bài sản phẩm mới bằng URL ảnh.
4. Tìm kiếm sản phẩm.
5. Xem chi tiết sản phẩm.
6. Dùng tài khoản khác để mua/thuê hoặc chat với người bán.
7. Vào trang cá nhân để xem lịch sử mua/thuê và bán/cho thuê.
8. Với giao dịch thuê, người bán xác nhận trả đồ để sản phẩm quay lại `AVAILABLE`.
9. Nếu có tài khoản admin, mở trang admin để xem thống kê.

Nên tránh demo nếu chưa chuẩn bị kỹ:

- Upload ảnh thật, vì project hiện chưa hỗ trợ upload file.
- Thanh toán thật, vì project chỉ lưu trạng thái thanh toán.
- Gửi vị trí nếu trình duyệt chưa cấp quyền vị trí hoặc mạng không ổn định.

## Ghi chú bảo vệ

- Project có đủ luồng cơ bản: đăng ký, đăng nhập, CRUD sản phẩm, tìm kiếm, giao dịch, profile, chat, admin dashboard.
- JWT được dùng để xác định người đang đăng nhập. Backend lấy người dùng từ token, không tin user id do client gửi lên.
- Quyền sửa/xóa bài thuộc về chủ bài hoặc admin.
- Quyền kết thúc thuê thuộc về người bán/chủ bài, vì người bán là người xác nhận đã nhận lại đồ.
