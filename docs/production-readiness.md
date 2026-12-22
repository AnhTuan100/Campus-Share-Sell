# Campus Share & Sell — quyết định phát hành

**NOT READY** cho production công khai có dữ liệu thật. [Draft PR #26](https://github.com/AnhTuan100/Campus-Share-Sell/pull/26) chỉ thay đổi nhánh codex/production-readiness. Chưa có xác nhận sửa schema Supabase, staging qua proxy thật, chuỗi backup vận hành hoặc uptime theo tháng. Không chạy migration thật, không cấp hạ tầng, không merge.

CI sau commit `f118382` phát hiện advisory critical `GHSA-hjgg-fgrg-v37h` ở Tomcat 11.0.27. Đã nâng Tomcat lên 11.0.29; Maven verify cục bộ đạt và OSV kiểm tra 82/82 thư viện runtime, không trả advisory. Chờ CI của commit mới xác nhận trên Linux. Lỗi HTTP 429 của lần CI trước được xử lý bằng retry có giới hạn; HTTP 429 kéo dài vẫn làm audit thất bại.

## Thay đổi cần review

- [07a8ca6](https://github.com/AnhTuan100/Campus-Share-Sell/commit/07a8ca6) giới hạn dữ liệu giao dịch. Test cũ tái hiện email, điện thoại và tài khoản trong JSON. Xóa bài đã kết thúc thuê từng trả 500 do khóa ngoại. Nay kiểm tra dưới khóa sản phẩm và trả 409, giữ lịch sử. Bổ sung schema, proxy, phân quyền và kiểm tra thu hồi phiên sau restore.
- [8e2e022](https://github.com/AnhTuan100/Campus-Share-Sell/commit/8e2e022) kiểm tra giới hạn cột tên/email, định dạng điện thoại và 72 byte UTF-8 cho mật khẩu đăng ký. MockMvc trước sửa trả 200 cho email quá dài. CI khởi động profile production trên Java 21 với role giới hạn và chứng chỉ TLS tạm.
- [d14a5b8](https://github.com/AnhTuan100/Campus-Share-Sell/commit/d14a5b8) bỏ email, số điện thoại, tài khoản và role khỏi thông tin người bán công khai. Danh sách phòng không còn trả liên hệ người hỏi mua. Chọn chat làm kênh liên hệ vì chưa có cơ chế đồng ý công bố thông tin. Client ngoài Angular cần cập nhật. Bổ sung xác minh HTML SSR và trao đổi vị trí giữa hai bên.
- [1970636](https://github.com/AnhTuan100/Campus-Share-Sell/commit/1970636) hiển thị ảnh dự phòng cục bộ khi nguồn lỗi, kể cả lỗi trước hydration, và giới hạn referrer. Bổ sung [runbook staging và rollback](../deploy/STAGING.md).
- Ảnh JPEG/PNG được giải mã và mã hóa lại trước khi gửi Cloudinary để loại metadata do client cung cấp. Kiểm thử hồi quy dùng PNG `tEXt` và JPEG comment; chưa xác minh CDN thật hoặc vòng đời xóa ảnh.

## Ma trận chức năng

Mỗi dòng chỉ đánh giá phạm vi nêu trong cột bằng chứng. HTTP dùng PostgreSQL 16 tạm với dữ liệu giả. E2E dùng hai viewport Chromium, không giả lập thiết bị vật lý. Xem [kiểm thử HTTP](../backend/src/test/java/com/campus/share/service/PostgresIntegrityIntegrationTest.java), [E2E](../frontend/e2e/nfr.spec.ts), [TLS](../scripts/nfr/https_smoke.py).

| Luồng | Trạng thái | Bằng chứng hoặc giới hạn |
|---|---|---|
| Đăng ký, đăng nhập, sai mật khẩu | Hoạt động có bằng chứng | E2E và AuthServiceTest kiểm tra cả tài khoản không tồn tại, dữ liệu quá dài |
| Tải lại trang, đăng xuất, hết hạn | Hoạt động có bằng chứng | E2E kiểm tra reload, cookie HttpOnly, không có token trong JSON, CSRF và thu hồi phiên ở server |
| Hồ sơ và USER/ADMIN | Hoạt động có bằng chứng | PUT/GET hồ sơ, gán role qua profile không thành công, dashboard trả 403 với USER và 200 với ADMIN |
| Trang quản trị và sửa hồ sơ trên thiết bị thật | Chưa kiểm chứng | Mới có API, test thành phần và routing |
| Đăng, sửa, xóa bài bằng JSON | Hoạt động có bằng chứng | Chủ sở hữu tạo, sửa, đọc lại, xóa 204. Người khác bị chặn. Bài có giao dịch đã hoàn thành trả 409 |
| Danh sách, tìm kiếm, phân trang, chi tiết | Hoạt động có bằng chứng | E2E đổi trang, kết quả rỗng, tiêu đề chi tiết, kiểm tra HTML ban đầu |
| Ảnh giả, lỗi nhà cung cấp | Hoạt động có bằng chứng | HTTP 415/503, không thay bản ghi, phục hồi form. Unit test kiểm tra định dạng, giới hạn byte/pixel và loại metadata PNG/JPEG trước upload |
| Hiển thị ảnh khi nguồn bị lỗi | Hoạt động có bằng chứng | Chrome xác minh src chuyển sang SVG cục bộ và naturalWidth lớn hơn 0 trên cả hai viewport |
| Upload thành công, thay và xóa ảnh trên Cloudinary | Chưa kiểm chứng | Chưa dùng tài khoản staging hoặc mạng CDN thật |
| Vòng đời ảnh cũ và ảnh mồ côi | Lỗi/thiếu | Chưa có tác vụ đối soát và xóa theo thời hạn |
| Mua, thuê, lịch sử hai bên, trả đồ | Hoạt động có bằng chứng | Hai người mua cạnh tranh chỉ tạo một giao dịch, rollback khi ghi lỗi, chủ cho thuê mới được kết thúc, từ chối kết thúc lần hai |
| Thanh toán bên ngoài | Chưa kiểm chứng | Tạo giao dịch đặt trạng thái chưa thanh toán. Không có chứng cứ thu tiền thật |
| Phòng chat, nhắn tin, lịch sử | Hoạt động có bằng chứng | Tạo đồng thời, chặn người ngoài, hai sender theo thứ tự commit, xem lịch sử tối đa 500 tin hiển thị và giữ bản nháp |
| Gửi và nhận tọa độ | Hoạt động có bằng chứng | HTTP LOCATION tọa độ giả, unit test dữ liệu sai và callback muộn |
| GPS, dịch vụ tra địa chỉ, bản đồ trên điện thoại | Chưa kiểm chứng | Cần kiểm tra cấp/từ chối quyền, thời hạn lưu và việc gửi vị trí sang bên thứ ba |
| Desktop/mobile, rỗng, lỗi, bàn phím | Hoạt động có bằng chứng | 1366×768 và 390×844, Escape và focus menu, ảnh lỗi, tìm kiếm rỗng. Chưa kiểm tra trình đọc màn hình, Safari hoặc Firefox |

## Kiểm chứng và cách chạy lại

[CI bản ứng dụng 1970636](https://github.com/AnhTuan100/Campus-Share-Sell/actions/runs/50849540692) đã chạy lại tất cả các bước trên Linux. Kết quả 183/183 backend, 125/125 frontend, E2E Chrome thành công, TLS thành công, 82/82 thư viện runtime được kiểm tra, npm còn 15 moderate. Secret database và khóa TLS ngẫu nhiên chỉ dùng trong runner. Trình duyệt Chrome CI dùng chung bộ test với Edge local, tên project Playwright vẫn có hậu tố edge.

Mốc [CI trên d14a5b8](https://github.com/AnhTuan100/Campus-Share-Sell/actions/runs/50848756667) đạt 183 backend, 0 bỏ qua, Maven verify, Chrome E2E, TLS, frontend và OSV. [Workflow](../.github/workflows/ci.yml) dùng Java 21, PostgreSQL 16, Node 24. Kiểm tra thực tế nhánh main trả protected=false. Cần quản trị viên xác nhận và bắt buộc Frontend checks, Backend checks trước merge. Không thay quyền trong PR.

| Môi trường và lệnh | Kết quả |
|---|---|
| Windows, Java 25.0.4.1, target 21, Docker PostgreSQL 16, `./deploy/test-postgres.ps1 -AllTests` | 181 đạt ở mốc đầu. Migration phòng, phiên và index chat trên schema tạm. Hai test bổ sung sau đó được xác minh riêng trên CI |
| JAR local trên Temurin 21.0.13.1 với baseline.sql và profile production | 7 bảng, khởi động 12,108 giây, ready 200 UP, no-store và X-Request-ID. Kiểm thử riêng xác nhận role ứng dụng không là superuser, có INSERT phiên và không có CREATE schema public |
| `python3 scripts/nfr/https_smoke.py` trong CI | TLS loopback, từ chối origin khác, cookie Secure HttpOnly SameSite=Lax Path=/ không Domain, cookie CSRF đọc được, thiếu CSRF bị 403, sau logout bị 401 |
| Frontend trong frontend/, `npm run format:ci`, `npm run typecheck`, `npm run typecheck:e2e`, `npm run test:ci`, `npm run build:ci` | Typecheck và build đạt. 125 test cục bộ sau bổ sung ảnh. Cảnh báo profile.css 6,56 kB vượt mức cảnh báo 4 kB, dưới mức lỗi 8 kB |
| `python scripts/nfr/local_acceptance.py --browser-only --acknowledge-disposable-local` | Edge 14/14 trong 59,8 giây trước thay đổi ảnh. Từ điều hướng tới 12 thẻ sản phẩm là 809/792 ms desktop/mobile, mỗi loại một mẫu, chưa đo LCP thực địa |
| `python -m unittest discover -s scripts/nfr -p 'test_*.py'` | 13 đạt |
| `npm audit --audit-level=high` và `python scripts/nfr/audit_backend.py --jar backend/target/backend-0.0.1-SNAPSHOT.jar --output backend/target/final-osv.json --allow-network` | npm 15 moderate, 0 high/critical. OSV 82/82 JAR, không có advisory trả về. Chỉ bao phủ dependency đã nêu. Không có .env, khóa PEM/key hay application-local.properties thật trong danh sách Git. Chưa kiểm toán lịch sử Git hoặc image đầy đủ |
| Docker Compose v2 với config --quiet và biến giả | Phân tích cấu hình đạt. Chưa kiểm tra Caddy và cả stack trên host đích |

## Hiệu năng và phục hồi

**Đạt ngưỡng tải cục bộ** với 100 người đồng thời trong 900 giây, 86.985 yêu cầu, 0 lỗi (0% < 1%), p95 chung 78 ms (≤ 2.000 ms). Tổng báo cáo bao gồm hai yêu cầu hoàn tất sau dòng tiến độ cuối. JAR SHA-256 `ec1d9d447d609f1098a112b51a52c92d357141ae5e3781ad241695dbd8e90ff8`.

| API | Yêu cầu | p95 (ms) | Lỗi |
|---|---:|---:|---:|
| Danh sách | 34.800 | 63 | 0 |
| Tìm kiếm | 17.398 | 94 | 0 |
| Danh mục | 8.695 | 47 | 0 |
| Bài của tôi | 8.696 | 63 | 0 |
| Đọc chat | 8.697 | 78 | 0 |
| Gửi chat | 8.699 | 78 | 0 |

Diễn tập sau tải mất **8,42 giây** từ khi tạo DB đích đến khi xác minh API. pg_dump chạy trước đồng hồ. Số dòng và checksum cả 7 bảng trùng khớp trước khi xóa phiên ở bản phục hồi. Cookie cũ bị từ chối 401, đăng nhập lại và đọc bài cá nhân thành công. Đã xác nhận dọn container và các cổng tạm. Thời gian này chưa gồm phát hiện sự cố, chuyển lưu lượng, ảnh, tải bản sao từ xa hoặc đối soát phát sinh.

Chạy `python scripts/nfr/local_acceptance.py --duration 900 --acknowledge-disposable-local` trên loopback. 101 tài khoản giả, 10.000 sản phẩm, 100 phòng, 100.000 tin ban đầu. Docker 8 CPU và 8 GiB RAM. Mỗi người chờ một giây giữa các yêu cầu. Đọc chat lấy 50 tin gần nhất, không mô phỏng con trỏ trình duyệt. Đăng nhập, upload, mua hàng và dịch vụ ngoài nằm ngoài mẫu tải. EXPLAIN dùng ix_tin_nhan_room_id, đọc 51 hàng, 0,125 ms trong một lần chạy cục bộ.

Đợt chạy dùng snapshot JAR trước thay đổi kiểm tra đăng ký và thu hẹp DTO công khai. Một số build/test cục bộ khác chạy cùng lúc. Kết quả không đại diện cho bản phát hành qua mạng HTTPS. Xem bằng chứng tạm tại backend/target/nfr-local-acceptance/ và chạy lại trên máy staging cô lập.

## Điều kiện còn mở

| Mức | Tác động | Điều kiện xử lý |
|---|---|---|
| Chặn | Supabase từng báo thiếu auth_session, backend không khởi động | Kiểm tra bản sao, preflight, schema, quyền và RLS/Data API theo runbook. Xác nhận giới hạn quyền đọc trực tiếp. Chưa chạy SQL thật |
| Chặn đến khi CI đạt | Tomcat 11.0.27 trong artifact cũ có advisory critical GHSA-hjgg-fgrg-v37h | Bản mới đóng gói 11.0.29, audit cục bộ không còn advisory; cần CI xác nhận artifact Linux trước khi phát hành |
| Chặn | Chưa có môi trường nghiệm thu tương đương | Cấp host riêng và DNS thử, kiểm tra TLS, proxy, SSR, origin, restart, timeout, tải 100 người trong 900 giây trên đúng artifact, p95 ≤ 2 giây và lỗi < 1% |
| Chặn | Chưa chứng minh RPO ≤ 24 giờ, RTO ≤ 4 giờ và uptime ≥ 99,5%/tháng | Lên lịch backup mã hóa ngoài máy, kiểm tra tuổi, phục hồi DB và ảnh, duyệt rollback, diễn tập và thu số liệu monitor theo tháng |
| Cao | Ảnh, tọa độ và dữ liệu liên hệ có thể lưu quá lâu | Thử Cloudinary staging, duyệt chính sách lưu/xóa và thông báo chia sẻ, xác minh metadata ảnh sau upload thực tế và xử lý tài sản mồ côi trước dùng dữ liệu thật |
| Cao | Proxy có thể gom người dùng vào cùng hạn mức IP, nhiều replica có hạn mức riêng | Kiểm tra giới hạn tại ingress, tin cậy đúng proxy và chặn đường vào trực tiếp. Mặc định 30 login, 5 đăng ký mỗi 60 giây. Fixture nâng riêng lên 1.000 nên không đo năng lực đăng nhập |
| Vừa | Có thể bỏ qua CI, dependency moderate và truy vấn danh sách cũ chưa giới hạn | Bắt buộc checks, phân loại advisory, chuyển client cũ sang pagination, kiểm thử lịch sử giao dịch lớn |

Chỉ xem xét phát hành sau khi đánh giá lại điều kiện còn thiếu và duyệt đích triển khai. Quy trình chuẩn bị, smoke, backup, thu hồi phiên, cảnh báo và rollback nằm trong [STAGING.md](../deploy/STAGING.md).
