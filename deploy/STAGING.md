# Vận hành Campus Share & Sell

## Staging độc lập

Dùng máy thử tách biệt với dữ liệu giả. Compose khởi tạo PostgreSQL 16 riêng. Chỉ Caddy công khai cổng 80/443. DNS của STAGE_HOST cần trỏ tới máy thử, cho phép cấp chứng chỉ và giới hạn người truy cập staging tại ingress. Dùng phiên bản Docker Compose v2 hỗ trợ các lệnh dưới đây. Ghi lại SHA nguồn, checksum JAR, bundle SSR và digest image dùng trong từng lần chạy. Giữ bản trước ở thư mục phát hành riêng.

1. Build từ cùng commit CI đã đạt. Trong backend chạy Maven wrapper verify với PostgreSQL tạm như workflow CI hoặc dùng deploy/test-postgres.ps1 -AllTests từ root trên Windows. Trong frontend dùng Node 24 và npm 11.9.0, chạy `npm ci --ignore-scripts --no-audit --no-fund` rồi `npm run build:ci`. Xác nhận có `backend/target/backend-0.0.1-SNAPSHOT.jar` và `frontend/dist/frontend/server/server.mjs` trước khi mount.
2. Tạo file ngoài repo từ staging.env.example, chỉ tài khoản vận hành được đọc. STAGE_HOST chỉ chứa hostname. Dùng hai mật khẩu ngẫu nhiên khác nhau cho chủ DB và campus_app. Chỉ cấp tài khoản Cloudinary thử khi được phép. Nếu để trống, upload sẽ trả 503. Không chia sẻ output config đầy đủ vì Compose thay biến bằng giá trị thật.
3. Từ root trên host đã duyệt, kiểm tra rồi khởi động. Lệnh up có thể tải image và Caddy có thể yêu cầu chứng chỉ công khai.

```sh
docker compose --env-file /secure/campus.env -f deploy/compose.staging.yml config --quiet
docker compose --env-file /secure/campus.env -f deploy/compose.staging.yml up -d --wait
docker compose --env-file /secure/campus.env -f deploy/compose.staging.yml ps
```

Volume mới chạy baseline.sql và staging-role.sql đúng một lần. Bản nền tạo 7 bảng gồm auth_session, ràng buộc phòng duy nhất và chỉ mục chat. Script thứ hai tạo ba danh mục mẫu và role ứng dụng chỉ có quyền dữ liệu. Đổi biến mật khẩu sau khi khởi tạo không tự đổi mật khẩu trong PostgreSQL. Nếu khởi tạo dở, dừng và kiểm tra volume, không tự xóa hoặc chạy lại trên dữ liệu cũ.

## Database đã có dữ liệu và Supabase

Không chạy baseline.sql hoặc staging-role.sql trên database đang dùng. Chuẩn bị bản sao cô lập, xác minh backup đọc được, kiểm tra schema và quyền bằng role ứng dụng. Với Supabase, dùng kết nối JDBC TLS của project staging, thông tin do kho secret cấp, profile production và validate. Không dùng role owner cho server. Kiểm tra Data API và quyền anon/authenticated đối với các bảng public, đặc biệt auth_session, thông tin liên hệ và chat. Chặn truy cập trực tiếp từ client và kiểm tra RLS/quyền trên bản sao trước khi cho phép dữ liệu thật.

```sql
SELECT current_database(), current_schema(), to_regclass('public.auth_session');
SELECT conname, pg_get_constraintdef(oid) FROM pg_constraint
WHERE conrelid = 'public.phong_chat'::regclass;
SELECT indexrelid::regclass, indisvalid, pg_get_indexdef(indexrelid)
FROM pg_index WHERE indrelid = 'public.tin_nhan'::regclass;
```

Chỉ áp dụng phần còn thiếu sau khi duyệt. Chạy backend/db/phong-chat-preflight.sql, xử lý khóa rỗng và phòng trùng có bảo toàn tin nhắn trước 2026-12-04-phong-chat-unique.sql. Tạo bảng phiên bằng 2026-12-06-auth-session.sql nếu chưa có. Chạy 2026-12-06-chat-history-index.sql ngoài transaction, xác nhận indisvalid và định nghĩa cột. Dừng writer cũ trước chuyển phiên bản. Tất cả writer cần giữ khóa phòng khi cấp ID đến commit. Không bật Hibernate update để lách lỗi schema.

## Kiểm tra ngay sau triển khai

Thay hostname bằng staging đã duyệt. Không bỏ xác minh TLS. Sau up cần kiểm tra cả đường đi qua proxy.

```sh
curl --fail --show-error -i https://stage.example.invalid/api/health/live
curl --fail --show-error -i https://stage.example.invalid/api/health/ready
curl --fail --show-error https://stage.example.invalid/
curl --fail --show-error 'https://stage.example.invalid/api/san-pham/page?page=0&size=12'
```

Yêu cầu cả hai probe trả 200 UP, no-store và X-Request-ID. Kiểm tra HTML thô có tiêu đề trang chủ, trình duyệt không báo lỗi hydration và request đi cùng origin qua /api. Đăng ký hai tài khoản giả, đăng nhập, tải lại, thử truy cập admin bằng USER, tạo bài kèm ảnh thử, sửa, tìm kiếm, chat, thuê và trả đồ. Kiểm tra người ngoài phòng bị từ chối, logout vô hiệu cookie cũ. Kiểm tra lại sau restart API và SSR. Không ghi cookie, payload riêng tư hoặc tọa độ vào báo cáo.

Theo dõi từ bên ngoài mỗi phút. Báo trực khi readiness lỗi liên tiếp 3 lần, p95 vượt 2 giây hoặc lỗi đạt 1% trong 5 phút, backup gần 24 giờ, hết dung lượng hoặc chứng chỉ sắp hết hạn. Đối chiếu request ID với log route, status và duration. Đo uptime theo tháng, mục tiêu 99,5%. Kiểm tra gateway theo IP thực trước khi mở lưu lượng vì backend thấy chung IP proxy. Tách timeout và lỗi upload khỏi API thường.

## Sao lưu, phục hồi và rollback

Lên lịch tối đa 12 giờ giữa hai bản sao, mã hóa trước khi lưu ngoài máy, kiểm tra tuổi và checksum. Với PostgreSQL tự quản dùng PGSERVICE và passfile được bảo vệ. Ví dụ trên máy vận hành đã duyệt, đường dẫn file mới và database đích trống cô lập. Không khôi phục đè nguồn.

```sh
PGSERVICE=campus_source pg_dump -Fc --no-owner --no-acl -f /secure/new-snapshot.dump
pg_restore --list /secure/new-snapshot.dump
pg_restore --exit-on-error --no-owner --no-acl -d 'service=campus_isolated_restore' /secure/new-snapshot.dump
```

Ghi thời điểm bắt đầu, đối chiếu số hàng và checksum 7 bảng trước khi thay đổi phiên. Trong database đích cô lập, thu hồi mọi phiên bằng `DELETE FROM auth_session` trước khi mở traffic. Cấp lại quyền role ứng dụng, xác minh validate, cookie cũ trả 401, đăng nhập mới và kiểm tra giao dịch. Khôi phục tài sản Cloudinary theo kế hoạch riêng. Đo đến khi smoke đạt, RTO tối đa 4 giờ và RPO tối đa 24 giờ.

Nếu sai phân quyền, mất dữ liệu, lỗi schema hoặc smoke thất bại, chặn ghi và ngừng chuyển lưu lượng. Giữ snapshot hiện tại và log đã che dữ liệu. Dùng lại bộ JAR, SSR và cấu hình trước đã kiểm tra tương thích với schema. Không chuyển về bản dùng JWT hoặc chạy lẫn các writer khác quy tắc khóa. Nếu schema không tương thích, phục hồi sang DB cô lập, đối soát phần phát sinh sau snapshot và xin duyệt chuyển DB. Chỉ mở lại sau khi smoke đạt. Không dùng down -v trong rollback.
