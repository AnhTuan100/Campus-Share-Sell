# Campus Share & Sell

[Đánh giá phát hành](docs/production-readiness.md) · [Vận hành staging](deploy/STAGING.md)

Campus Share & Sell là project web giúp sinh viên trong trường đăng bài thanh lý, bán hoặc cho thuê đồ dùng như giáo trình, đồ điện tử, máy ảnh, trang phục, lều trại và các vật dụng học tập/sinh hoạt khác.

## Công nghệ sử dụng

| Phần | Công nghệ |
| --- | --- |
| Frontend | Angular 21, TypeScript, Bootstrap 5, Bootstrap Icons |
| Backend | Java 21, Spring Boot 4.0.10, Spring Web, Spring Data JPA, Spring Security, Cloudinary Java SDK (`cloudinary-http5`) |
| Database | PostgreSQL, dùng Supabase làm database cloud |
| Xác thực | Cookie HttpOnly, phiên PostgreSQL, CSRF, BCrypt |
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
| `SanPhamList` | Hiển thị 12 sản phẩm/trang, tìm kiếm, chuyển trang, sửa/xóa theo quyền; tải lại khi lỗi và lùi trang sau khi xóa hết trang cuối | `GET /api/san-pham/page`, `GET /api/san-pham/my-posts/page`, `DELETE /api/san-pham/{id}` |
| `SanPhamDetail` | Xem chi tiết kèm ảnh, sửa bài, chọn ảnh mới khi cập nhật, xóa bài, đặt mua/thuê, mở chat, xem người mua đang trao đổi nếu là chủ bài | `GET/PUT/DELETE /api/san-pham/{id}`, `POST /api/giao-dich/dat-hang/{id}`, `POST /api/phong-chat` | 
| `Login` | Đăng nhập bằng cookie HttpOnly và khôi phục phiên từ PostgreSQL | `POST /api/auth/login` |
| `Register` | Đăng ký tài khoản sinh viên | `POST /api/auth/register` | 
| `Profile` | Xem/sửa thông tin cá nhân, xem lịch sử mua/thuê, lịch sử bán/cho thuê, bài đăng của tôi | `GET/PUT /api/user/profile`, `GET /api/giao-dich/cua-toi`, `GET /api/giao-dich/ban-ra`, `POST /api/giao-dich/ket-thuc/{id}` | 
| `Chat` | Gửi/nhận tin nhắn text, gửi vị trí, phân trang và nhận tin mới theo con trỏ | `GET /api/tin-nhan/phong-chat/{id}/page`, `POST /api/tin-nhan` |
| `AdminDashboard` | Xem thống kê tổng người dùng, sản phẩm, danh mục, giao dịch | `GET /api/admin/dashboard` | 

## Chức năng Backend

| Controller | Service | Chức năng | Endpoint chính |
| --- | --- | --- | --- |
| `AuthController` | `AuthService`, `AuthSessionService` | Đăng ký, đăng nhập, phiên PostgreSQL, CSRF, đăng xuất | `/api/auth/register`, `/api/auth/login`, `/api/auth/session`, `/api/auth/csrf`, `/api/auth/logout` |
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
| `POST` | `/api/auth/login` | CSRF | Đăng nhập và đặt cookie HttpOnly; JSON không chứa secret |
| `GET` | `/api/san-pham` | Public | Lấy sản phẩm còn sẵn |
| `GET` | `/api/san-pham/page` | Public | Danh sách/tìm kiếm phân trang qua `page`, `size`, `keyword` |
| `GET` | `/api/san-pham/my-posts/page` | Đăng nhập | Bài đăng của tài khoản hiện tại, phân trang qua `page`, `size` |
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

## Kiểm tra dữ liệu và quyền truy cập

- Khi cập nhật ảnh sản phẩm, backend kiểm tra sản phẩm tồn tại, quyền chủ bài/admin và dữ liệu sản phẩm trước khi gọi Cloudinary. Không chọn ảnh mới thì giữ ảnh hiện tại.
- API `POST /api/tin-nhan` yêu cầu `phongChatId` là số dương. Không truyền `loaiTinNhan` thì mặc định là `TEXT`.
- Tin nhắn `TEXT` phải có nội dung không chỉ gồm khoảng trắng. Nội dung của cả `TEXT` và `LOCATION` tối đa 5.000 đơn vị UTF-16 (`String.length()` trong Java); mô tả vị trí có thể để trống.
- Tin nhắn `LOCATION` phải có vĩ độ hữu hạn trong `[-90, 90]` và kinh độ hữu hạn trong `[-180, 180]`. Backend chỉ lưu tọa độ cho loại `LOCATION`.
- Dữ liệu tin nhắn không hợp lệ trả về HTTP 400; người gửi vẫn phải có quyền truy cập phòng chat.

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
cloudinary.cloud-name=YOUR_CLOUD_NAME
cloudinary.api-key=YOUR_API_KEY
cloudinary.api-secret=YOUR_API_SECRET
```

Lưu ý:

- Xác thực không còn cần `jwt.secret`; phiên được lưu trong PostgreSQL. Database cũ cần review/áp dụng migration `backend/db/2026-12-06-auth-session.sql` trước khi chạy production với schema validate.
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

## API và hiệu năng

Danh sách frontend dùng API phân trang, mặc định 12 sản phẩm/trang. `page` bắt đầu từ 0; `size` từ 1 đến 100; `keyword` tối đa 255 ký tự sau khi trim và chỉ áp dụng cho danh sách công khai. Từ khóa trống trả danh sách không lọc. Thứ tự cố định theo ID giảm dần. Tham số không hợp lệ trả HTTP 400.

Response rỗng mẫu:

```json
{ "items": [], "page": 0, "size": 12, "totalItems": 0, "totalPages": 0 }
```

`items` dùng DTO tóm tắt: thông tin người đăng chỉ gồm `id` và `tenNguoiDung`. Endpoint cá nhân lấy tài khoản từ phiên cookie đã xác thực, không nhận ID người dùng từ client. Chi tiết và danh sách cũ cũng chỉ trả ID và tên hiển thị của người đăng. Controller không nhận/trả trực tiếp entity sản phẩm; trường `id`, `nguoiDung` và tên danh mục do client chèn vào đầu vào bị bỏ qua.

Tìm kiếm mới hoặc tải lại sau khi đăng bài quay về trang đầu. Xóa hết trang cuối sẽ lùi về trang hợp lệ; danh sách rỗng trở về trang 0. Khi lỗi có nút tải lại giữ nguyên truy vấn. Yêu cầu đọc cũ được hủy khi tìm kiếm/đổi chế độ, và nút xóa bị khóa trong lúc một yêu cầu xóa đang chờ.

- Lỗi JSON sai cú pháp/kiểu dữ liệu, path parameter sai kiểu, thiếu query parameter hoặc thiếu multipart part trả HTTP 400 với body `{ "message": "Dữ liệu yêu cầu không hợp lệ" }`.
- API danh sách phòng chat kiểm tra quyền và lấy tên người mua theo batch. Email và điện thoại được loại khỏi kết quả. Phòng thiếu người mua vẫn trả 404.
- Chat chỉ giữ một yêu cầu polling đang chờ; refresh thủ công hoặc refresh sau khi gửi tin nhắn có thể thay yêu cầu cũ. Yêu cầu lỗi nhường chỗ cho lần polling tiếp theo.
- Polling tự động tạm dừng khi tab bị ẩn, tiếp tục theo chu kỳ 5 giây khi tab hiện lại. Khi đổi phòng hoặc rời màn hình, các yêu cầu đọc cũ được hủy để không ghi đè cuộc trò chuyện hiện tại.
- Dòng tin nhắn được giữ theo ID khi nhận lại lịch sử. API lịch sử vẫn trả đầy đủ dữ liệu như trước; chưa chuyển sang cursor hoặc phân trang.
- Các màn hình đăng nhập, đăng ký, chi tiết sản phẩm, chat, hồ sơ và admin được tải theo route; trang chủ vẫn tải ngay.

Các phép đo cục bộ và giới hạn xác minh được ghi trong `docs/superpowers/plans/2026-12-04-api-performance.md`. Chưa đo độ trễ SQL/API hoặc Core Web Vitals trên môi trường thật.

## Giao diện và khả năng truy cập

- Menu mobile do Angular điều khiển, đồng bộ `aria-expanded`, đóng khi chọn mục trong menu và trả focus về nút menu khi nhấn Escape.
- Form đăng nhập, đăng ký, đăng/sửa sản phẩm và hồ sơ có nhãn liên kết với ô nhập. Các lỗi kiểm tra ngay trên form đăng nhập/đăng ký/đăng bài được liên kết bằng `aria-describedby` và `aria-invalid`.
- Thông báo lỗi có `role="alert"`; thông báo thành công có `role="status"`. Lịch sử chat không bị đặt thành live region để tránh đọc lại toàn bộ sau mỗi lần polling.
- Ô chat có nhãn, hướng dẫn và giới hạn 5.000 đơn vị UTF-16, khớp với backend. Tiêu đề trung tính dùng chung cho người mua và người bán.
- Nút mở vị trí dùng chữ tối trên nền trắng; trạng thái focus bàn phím được làm rõ. Hiệu ứng hover thẻ sản phẩm được tắt khi người dùng chọn giảm chuyển động.

## CI trên GitHub Actions

Workflow `.github/workflows/ci.yml` chạy khi push, mở/cập nhật pull request hoặc chạy thủ công. Hai job chạy độc lập:

| Job | Các bước kiểm tra |
| --- | --- |
| Frontend checks | Node 24, npm 11.9.0, cài đúng lockfile với lifecycle scripts bị tắt, định dạng cấu hình CI, typecheck app/test, unit test, build production và `npm audit --audit-level=high` |
| Backend checks | Java 21, PostgreSQL 16 tạm, toàn bộ test (gồm `contextLoads`), Maven verify, schema staging, HTTPS/CSRF, OSV và E2E Chrome với dữ liệu giả |

Backend CI tự sinh và che mật khẩu database trong log; chỉ mở database trên loopback của runner. Workflow không cần thông tin Supabase hoặc Cloudinary thật và không deploy ứng dụng. Chỉ cấp quyền đọc repository cho token của workflow.

Các lệnh frontend chạy từ thư mục `frontend`:

```bash
npm run format:ci
npm run typecheck
npm run test:ci
npm run build:ci
```

`format:ci` chỉ kiểm tra định dạng workflow, `angular.json` và `package.json`; chưa thay thế lint toàn bộ mã nguồn. `build:ci` giữ tối ưu JavaScript/CSS và các ngưỡng bundle production, nhưng tắt tải font bên ngoài lúc build. Lệnh `npm run build` thông thường giữ cấu hình cũ.

Job frontend thất bại nếu audit phát hiện mức high/critical. Audit gửi danh sách dependency tới npm registry, nên chỉ chạy khi cho phép truy cập dịch vụ này. Workflow chưa tự sửa hoặc nâng dependency.

Sau khi workflow đã được commit/push và chạy thành công, có thể chọn `Frontend checks` và `Backend checks` làm required checks trong cấu hình bảo vệ nhánh GitHub. Cấu hình bảo vệ nhánh không nằm trong các thay đổi local này.


## Phiên hết hạn và chống tạo trùng phòng chat

Frontend giữ thông tin hiển thị trong bộ nhớ, khôi phục qua `GET /api/auth/session` khi tải lại trang, không lưu token trong localStorage. Backend kiểm tra cookie phiên và thời hạn từ PostgreSQL; chỉ lưu SHA-256 của secret ngẫu nhiên. Đăng xuất xóa phiên phía server, rồi mới dọn trạng thái trình duyệt; thất bại mạng được hiển thị. HTTP 401 cũ không xóa phiên vừa đăng nhập lại; 403 giữ phiên. Mọi POST/PUT/DELETE cần CSRF, kể cả đăng nhập/đăng ký/đăng xuất. Bearer JWT cũ không còn xác thực được; khi nâng cấp người dùng phải đăng nhập lại. Xem [hướng dẫn phiên](docs/superpowers/plans/2026-12-06-database-sessions.md).

Tạo phòng chat dùng transaction READ_COMMITTED và khóa hàng sản phẩm trước khi kiểm tra phòng cũ hoặc lưu phòng mới. Các instance ứng dụng dùng cùng database và luồng này sẽ tuần tự hóa yêu cầu theo sản phẩm. Kiểm thử tạo phòng đồng thời nằm trong `PostgresIntegrityIntegrationTest` trên PostgreSQL tạm.

SQL chuẩn bị riêng, chưa thực thi:

- `backend/db/phong-chat-preflight.sql`: chỉ đọc để tìm phòng trùng và khóa dữ liệu bị null.
- `backend/db/2026-12-04-phong-chat-unique.sql`: migration một lần thêm unique constraint cho sản phẩm/người mua/người bán; khóa bảng trong transaction và dừng nếu dữ liệu chưa hợp lệ. Không tự xóa hoặc gộp phòng/tin nhắn. Nếu script báo lỗi, rollback transaction trước khi thao tác tiếp. Chỉ chạy sau khi đã review dữ liệu, thử trên database tạm và phê duyệt đúng database đích.

Kết quả local ngày 04/12/2026: frontend 90/90 test (16 tệp), typecheck và build:ci đạt; backend 85/85 test không cần database và Maven offline verify/đóng gói JAR đạt. Backend chọn mẫu `*ServiceTest,*RepositoryTest,*ImageUpdateTest,*ValidationTest,*PerformanceTest,ApiErrorHandlingTest,SanPhamPageSecurityTest,PhongChatUniquenessTest`; không bao gồm contextLoads cần PostgreSQL. Initial bundle 357.15 kB; cảnh báo profile.css 6.56 kB so với ngưỡng khuyến nghị 4 kB vẫn còn. SQL, trình duyệt thật và CI GitHub chưa được chạy. Không cài dependency hoặc kết nối Supabase/Cloudinary.


## Chuẩn bị production — phần 1

Đã tách cấu hình development/production cho API và backend, giữ SSR. Hướng dẫn và mẫu biến môi trường ở [deploy/README.md](deploy/README.md). Trình duyệt production gọi `/api` cùng origin; cần reverse proxy chuyển tới backend. SSR dùng `API_INTERNAL_URL` và cần khai báo hostname công khai qua `NG_ALLOWED_HOSTS`. Production dùng `ddl-auto=validate`, không tự tạo hoặc sửa schema; secret local được loại khỏi JAR.

Kết quả ngày 04/12/2026: frontend 106/106 test, backend 100/100 test không cần database, typecheck, định dạng cấu hình và build/JAR đạt. SSR đã thử với API giả lập loopback. Chưa deploy; proxy HTTPS, PostgreSQL thật, Cloudinary và trình duyệt thật chưa được xác minh. Xem kế hoạch `docs/superpowers/plans/2026-12-04-production-config.md` để biết phạm vi và kết quả chi tiết.

## Nghiệm thu phi chức năng production

Các chỉ tiêu đã thống nhất và bằng chứng cập nhật nằm trong [đặc tả NFR](docs/superpowers/specs/2026-12-04-production-nfr.md) và [báo cáo tiến độ](docs/audits/2026-12-04-production-nfr-progress.md). Chưa đạt toàn bộ NFR; không coi kết quả unit test là chứng nhận production.

Đã thêm lỗi đăng nhập thống nhất, request ID/log chẩn đoán an toàn, mã lỗi HTTP chuẩn và health endpoints. Backend Boot 4.0.10 đạt toàn bộ 140 test với PostgreSQL Docker tạm; frontend đạt 110 unit test và 10 ca Edge desktop/mobile. Browser test phát hiện và đã sửa lỗi thông báo đăng nhập thất bại không cập nhật trong Angular zoneless. Runner `deploy/test-postgres.ps1 -AllTests` không tự tải image, không dùng Supabase và tự dọn container. `GET /api/health/live` kiểm tra tiến trình, `/api/health/ready` kiểm tra kết nối DB; cần giới hạn truy cập/tần suất ở hạ tầng.

Sau migration major được duyệt: npm có 0 critical/0 high/10 moderate; 82/82 thư viện runtime trong JAR được đối chiếu SHA và OSV không có advisory. Bài tải cục bộ 100 người/15 phút hoàn tất 87.588 request, 0 lỗi, p95 tổng 78 ms; restore database giả và kiểm tra API mất 8,03 giây. Đây là baseline localhost trên Java 25, chưa chứng minh tải hoặc RPO/RTO production. Chưa có hosting, tên miền, backup định kỳ/off-site hay bằng chứng uptime. Hướng dẫn chạy lại và giới hạn nằm trong `scripts/nfr/README.md`.
