# Chuẩn bị triển khai — phần 1: cấu hình

Xem [quy trình staging, backup và rollback](STAGING.md) cho cấu hình Compose hiện tại. Các ghi chú bên dưới mô tả giai đoạn chuẩn bị trước đó.

Giữ Angular SSR hiện tại. Chưa chọn hosting, tạo tài khoản, chạy migration hoặc deploy.

## Luồng API dự kiến

Trình duyệt gọi `/api` trên cùng origin HTTPS của website. Reverse proxy phải chuyển nguyên đường dẫn `/api/...` tới Spring Boot; các đường dẫn ứng dụng còn lại đi tới Angular SSR. Đây là hợp đồng cấu hình; reverse proxy/TLS chưa được triển khai trong phần này. Chưa thể đưa riêng frontend lên mạng và mong `/api` tự hoạt động.

SSR gọi URL tuyệt đối từ `API_INTERNAL_URL`, mặc định `http://127.0.0.1:8080/api`. Với hai container/máy khác nhau, đặt địa chỉ backend nội bộ tương ứng. Không lấy URL này từ Host/X-Forwarded-Host do client gửi. HTTP nội bộ chỉ dùng trong mạng tin cậy; nếu không, dùng HTTPS. Không truyền JWT secret, mật khẩu DB hoặc Cloudinary secret vào frontend.

Build production dùng `environment.production.ts` với `/api`; development giữ `http://localhost:8080/api`. Các biến môi trường của shell không tự thay nội dung bundle Angular. SSR và trình duyệt có origin API khác nhau nên hydration có thể tải lại dữ liệu thay vì dùng cache; chưa cấu hình ánh xạ transfer-cache origin.

## Backend

- Chạy với Java 21 và `SPRING_PROFILES_ACTIVE=production`.
- Cấp biến môi trường theo `backend.env.example` bằng secret store/cấu hình hosting. Không commit tệp chứa giá trị thật. Spring Boot không tự đọc tệp mẫu như dotenv.
- URL PostgreSQL phải dùng cấu hình TLS do nhà cung cấp yêu cầu; tài khoản ứng dụng chỉ có quyền cần thiết, không dùng tài khoản quản trị cho vận hành.
- Phiên đăng nhập lưu trong PostgreSQL, chỉ lưu SHA-256 của secret ngẫu nhiên 256 bit; không còn cần `JWT_SECRET`. TTL tuyệt đối mặc định 24 giờ, điều chỉnh bằng `SESSION_TTL_SECONDS` (1..604800 giây). Trước khi nâng cấp DB cũ cần review và áp dụng `backend/db/2026-12-06-auth-session.sql`; code không tự chạy migration này ở production. Bearer JWT cũ bị vô hiệu, người dùng phải đăng nhập lại.
- Cấp ba biến Cloudinary nếu dùng tải ảnh, xác minh upload trên staging. Không dùng credential production cho kiểm thử.
- `PORT` mặc định 8080. Profile production dùng `ddl-auto=validate`: schema chưa tồn tại hoặc không khớp thì startup có thể thất bại, không tự tạo/sửa bảng. Chuẩn bị schema và review migration trên database tạm trước. Không ghi đè bằng `update` hoặc `create-drop` trong môi trường thật.
- Đặt `CORS_ALLOWED_ORIGINS` bằng origin công khai chính xác, chẳng hạn `https://campus.example`; nhiều origin phân tách dấu phẩy. Không có dấu `/` cuối, path, wildcard, credentials, query hoặc fragment. Chuỗi rỗng chặn cross-origin; không tự cho localhost trong profile production. CORS không thay thế xác thực/phân quyền.
- Khi có reverse proxy, xác minh Origin/Host/protocol và chính sách forwarded header trong phần hạ tầng. Chưa bật tin cậy forwarded header toàn cục vì chưa xác định proxy tin cậy. Không mở cổng backend/database trực tiếp ra Internet.

Chạy JAR với biến môi trường đã cấp; không đưa secret vào đối số dòng lệnh:

```text
java -jar target/backend-0.0.1-SNAPSHOT.jar
```

Profile mặc định dành cho development nhập file ignored `src/main/resources/application-local.properties` theo đường dẫn tương đối từ thư mục `backend`. Chạy Maven/IDE với working directory là `backend`; nếu dùng profile dev tên khác thì phải khai báo local config location rõ ràng. Không đưa profile `default` vào danh sách profile production.

Maven resources và JAR đều loại `application-local*.properties`, `application-secret*.properties`, `.env*`, kể cả file cũ trong target/classes. Lượt này chưa rà mọi lịch sử Git hoặc mọi loại tên file secret. Không thêm secret dưới tên tệp khác; chỉ build artifact production qua pipeline đã kiểm tra.

## Frontend SSR

Build bằng `npm run build:ci` từ `frontend` với dependency đã được cài đúng lockfile. Lệnh này giữ tối ưu production và không tải font khi build; trang vẫn tham chiếu CDN/font bên ngoài lúc người dùng truy cập.

Cấp môi trường theo `frontend.env.example`. Đặt `NG_ALLOWED_HOSTS` bằng hostname công khai thực tế (không scheme/path/port, nhiều host phân tách dấu phẩy), không dùng wildcard. Host chưa được cho phép có thể trả trang CSR dự phòng thay vì SSR ở bản Angular hiện tại; chỉ HTTP 200 chưa chứng minh SSR hoạt động. Sau đó chạy:

```text
node dist/frontend/server/server.mjs
```

`PORT` frontend mặc định 4000, khác backend 8080. Dùng process/container supervisor để restart khi lỗi trong phần hạ tầng sau. Proxy, domain, chứng chỉ HTTPS, xác minh host SSR thực tế, health check, cache và timeouts vẫn cần chuẩn bị và kiểm thử. Không dùng `ng serve` làm server production.

## Giới hạn đăng nhập và đăng ký

### Cookie, CSRF và khôi phục phiên

Profile production luôn cấu hình `app.session.cookie-secure=true`: cookie `__Host-CAMPUS_SESSION` là HttpOnly, Secure, SameSite=Lax, Path=/ và không có Domain. Cookie CSRF `__Host-XSRF-TOKEN` có Secure, Path=/, SameSite=Lax; nó được đọc bởi JavaScript vì không phải credential đăng nhập. Prefix `__Host-` yêu cầu origin HTTPS và chặn cookie Domain do subdomain khác đặt. Development dùng `CAMPUS_SESSION` Path=/api và `XSRF-TOKEN` để kiểm thử loopback HTTP; không dùng profile development làm production.

Trình duyệt lấy `GET /api/auth/csrf`, rồi gửi `X-XSRF-TOKEN` cùng cookie cho mọi thao tác ghi, kể cả login/register/logout. `GET /api/auth/session` trả thông tin hiển thị và thời hạn để khôi phục UI; secret không xuất hiện trong JSON. Frontend xóa credential localStorage của bản cũ và giữ metadata trong RAM. Các API xác thực trả no-store; SSR không nạp, chuyển tiếp hoặc serialize phiên riêng tư. CORS credential chỉ cho origin được cấu hình cụ thể; development cần dùng thống nhất localhost hoặc 127.0.0.1 ở cả hai phía.

Đăng nhập lại đổi secret và thu hồi phiên cookie cũ được gửi kèm. Đăng xuất xóa bản ghi trước khi trả cookie hết hạn; nếu request thất bại, UI báo chưa đăng xuất được. Các phiên trên thiết bị khác còn hiệu lực; đây chưa phải chức năng đăng xuất mọi thiết bị. Request đã được xác thực trước lúc thu hồi có thể hoàn thành. Database là nguồn trạng thái chung nên phiên tồn tại qua restart và việc thu hồi dùng chung giữa replica; rate limit vẫn riêng từng tiến trình.

Khi khôi phục backup hoặc rollback database, cần thu hồi toàn bộ bản ghi `auth_session` trước khi mở lại lưu lượng để tránh làm sống lại phiên đã đăng xuất sau thời điểm backup; người dùng đăng nhập lại. Không khôi phục secret vào localStorage và không tắt CSRF để sửa lỗi proxy. Kiểm thử HTTPS, proxy, CORS, cookie host/path và quy trình khôi phục này trên staging trước phát hành.

Backend áp dụng cửa sổ trượt mặc định 60 giây: 30 POST đăng nhập và 5 POST đăng ký mỗi địa chỉ kết nối. Lần thử có CSRF hợp lệ được tính trước xác thực phiên/controller, kiểm tra dữ liệu và hash mật khẩu, kể cả lần thành công. CSRF không hợp lệ bị chặn sớm bằng 403. Vượt ngân sách trả HTTP 429, JSON thông báo chung, `Retry-After` và `Cache-Control: no-store`; đăng xuất, OPTIONS và các API khác không dùng ngân sách này. Header CORS và request ID được giữ.

Các biến `AUTH_LOGIN_REQUESTS_PER_WINDOW`, `AUTH_REGISTER_REQUESTS_PER_WINDOW`, `AUTH_RATE_WINDOW_SECONDS`, `AUTH_RATE_MAX_ENTRIES` trong template backend điều chỉnh giới hạn; giá trị phải dương. Mặc định tối đa 10.000 mục IP/thao tác trong RAM; khi đầy không loại mục còn hiệu lực để nhận IP mới, mà từ chối tạm thời. Địa chỉ không được ghi vào log của bộ giới hạn. Ngân sách mất khi restart và độc lập giữa các replica.

`server.forward-headers-strategy=none`: không tin `Forwarded`/`X-Forwarded-For` do client gửi. Sau reverse proxy, nhiều người dùng có thể dùng chung địa chỉ kết nối/ngân sách; phải cấu hình và kiểm thử trusted ingress, chặn truy cập backend trực tiếp và giới hạn dùng chung tại gateway trước production. Không bật tin forwarded headers công khai chỉ để lấy IP người dùng. Giới hạn mỗi IP không thay thế bảo vệ chống tấn công phân tán hoặc quản lý phiên.

Runner dữ liệu giả `scripts/nfr/local_acceptance.py` dùng giới hạn 1.000 lần/thao tác/cửa sổ để tạo 101 tài khoản từ loopback. Đây là cấu hình riêng cho fixture/browser/load, không phải mặc định production; kiểm thử giới hạn mặc định nằm trong các bài backend HTTP/security riêng.

## Giới hạn upload ảnh

Upload trực tiếp chỉ nhận JPEG/PNG tĩnh theo nội dung thực tế, tối đa 5 MiB, mỗi chiều 8192 px và tổng 16 triệu pixel. Backend đọc với giới hạn byte cứng, kiểm tra kích thước trước khi giải mã bằng ImageIO trong RAM, kiểm tra chunk/CRC/end của PNG, chặn PNG động và ảnh hỏng/cảnh báo giải mã. Không tin MIME hoặc filename. Multipart cho phép 5 MiB/file và 6 MiB/request để đủ phần JSON/boundary; giới hạn request/connection tại reverse proxy và dung lượng temp của servlet vẫn cần cấu hình ở staging.

Mỗi tiến trình nhận tối đa hai thao tác xác minh/upload đồng thời; yêu cầu vượt ngưỡng trả 503 thay vì tạo hàng chờ không giới hạn. SDK uploader được dùng lại với connection manager tối đa hai kết nối, đóng khi shutdown. `CLOUDINARY_UPLOAD_TIMEOUT_SECONDS` mặc định 15, hợp lệ 1..60: SDK 2.4.0 áp dụng riêng cho connect, lấy kết nối và response, **không phải deadline tổng 15 giây**. Lỗi timeout trả 504, lỗi provider/kết quả không hợp lệ trả 502, thiếu cấu hình trả 503; thông tin nội bộ bị che theo handler chung. Không tự retry ở tầng ứng dụng khi kết quả upload có thể không rõ ràng.

Chỉ gửi byte ảnh và filename chuẩn, resource_type=image, jpg/png allowlist. Kết quả phải là URL HTTPS mặc định res.cloudinary.com, đường dẫn image/upload, phần mở rộng jpg/jpeg/png, không userinfo/fragment/path traversal/percent escapes và dài tối đa 255 ký tự theo cột DB. Custom CDN/chuyển đổi định dạng khác cần review riêng. Không dùng thông tin tên file để đọc file hoặc fetch URL phía server.

Byte ảnh gốc và EXIF/orientation được giữ; không phải công cụ xóa GPS/metadata hoặc quét malware. URL ảnh trực tiếp ở các API JSON cũ vẫn theo hợp đồng hiện có và không qua bộ giải mã upload này. Upload thành công nhưng DB lỗi, ảnh cũ sau thay thế, quota và lịch xóa tài sản Cloudinary cần quy trình vòng đời riêng. Chưa gọi Cloudinary thật trong đợt này; phải kiểm tra tài khoản/quota/CDN và failure paths thật trên staging trước dùng dữ liệu thật.

## Các phần tiếp theo

### Triển khai phân trang chat

Trước khi mở lưu lượng staging, áp dụng `backend/db/2026-12-06-chat-history-index.sql` bằng kết nối cho phép `CREATE INDEX CONCURRENTLY` ngoài transaction. Kiểm tra `pg_index.indisvalid` của `ix_tin_nhan_room_id`; sau lần tạo bị gián đoạn, `IF NOT EXISTS` không sửa được index invalid, cần xử lý có review rồi tạo lại. Script chỉ mới được kiểm thử trên PostgreSQL tạm, chưa chạy trên database thật.

Tất cả tiến trình ghi tin nhắn phải dùng phiên bản giữ khóa dòng phòng chat từ trước INSERT đến commit. Dừng/drain writer cũ khi chuyển phiên bản; SQL/import riêng cũng phải phối hợp khóa cùng phòng. Chạy lẫn writer cũ có thể khiến con trỏ ID bỏ sót tin commit muộn.

Endpoint mảng cũ chỉ trả 50 tin mới nhất và công bố giới hạn qua header; client cần toàn bộ lịch sử phải chuyển sang endpoint `/page` với `beforeId`/`afterId`. Giao diện giữ tối đa 500 tin, tạm dừng nhận/gửi khi xem lịch sử và cho quay về tin mới nhất, giữ bản nháp. Giới hạn hiển thị không phải chính sách xóa dữ liệu. Xem bằng chứng tại `docs/audits/2026-12-06-chat-pagination.md`; cần đo tải lại trên staging sau thay đổi phiên đăng nhập và chat.

1. Hạ tầng staging: reverse proxy HTTPS, host tin cậy, mạng riêng, health check, khởi động lại và log.
2. Database: schema/migration có review, kiểm thử cạnh tranh, backup và khôi phục.
3. CI trên GitHub và kiểm thử trình duyệt thật; kiểm tra dependency trong phạm vi được cho phép.
4. Quyền riêng tư và điều kiện giao dịch theo báo cáo audit trước khi nhận người dùng thật.
5. Kiểm thử staging đầy đủ, kế hoạch rollback và duyệt trước khi publish production.

## Kiểm tra phần cấu hình

Kết quả thực tế được ghi trong kế hoạch `docs/superpowers/plans/2026-12-04-production-config.md`. Kiểm thử cấu hình không chứng minh hệ thống đã deploy hoặc database production tương thích.

Tham khảo: [Angular environments](https://angular.dev/tools/cli/environments), [Spring Boot profiles](https://docs.spring.io/spring-boot/3.4/reference/features/profiles.html), [Spring CORS](https://docs.spring.io/spring-framework/reference/web/webmvc-cors.html).
