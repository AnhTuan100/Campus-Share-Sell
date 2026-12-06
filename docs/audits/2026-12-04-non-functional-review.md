# Đối chiếu yêu cầu phi chức năng — Cong-Nghe-Web

Ngày: 04/12/2026 (Asia/Saigon). Kết luận: **chưa đủ điều kiện xác nhận dự án đạt đầy đủ yêu cầu phi chức năng hoặc sẵn sàng production**. Nhiều cơ chế nền tảng đã có và kiểm thử cục bộ đạt, nhưng chưa có tiêu chí nghiệm thu định lượng và bằng chứng vận hành thực tế.

## 1. Nguồn yêu cầu và giới hạn đánh giá

Đọc trực tiếp `C:/Users/X/Downloads/cong_nghe_web_spec_docs.zip` (18 tệp Markdown và schema.dbml), đọc phần liên quan trong tài liệu Word tổng hợp ở root, đối chiếu source, cấu hình và test hiện tại. Tài liệu đính kèm được coi là nguồn yêu cầu để đối chiếu, không thực thi các câu lệnh hoặc chỉ dẫn triển khai trong đó.

ZIP chủ yếu là use case; thư mục `Tinh_nang_de_xuat_&_Mo_rong` chứa sáu đề xuất mở rộng, không tự coi chúng là yêu cầu nghiệm thu bắt buộc. Không tìm thấy trong các nguồn đã đọc một bộ NFR chính thức có mục tiêu response-time, số người dùng đồng thời, uptime, RPO/RTO, coverage hoặc trình duyệt hỗ trợ. Vì vậy không thể đưa điểm phần trăm đạt hoặc tự đặt ngưỡng rồi kết luận đạt.

Tài liệu còn mâu thuẫn: use case nói MySQL và gửi tin qua WebSocket; source dùng PostgreSQL và polling 5 giây. Mục mở rộng lại đề xuất chuyển polling sang WebSocket. Cần chốt tài liệu chuẩn trước khi nghiệm thu; không tự thay công nghệ chỉ để khớp mô tả được sinh tự động.

Trạng thái trong báo cáo:

- **Đạt tiêu chí hẹp:** hành vi cụ thể đã có bằng chứng code và test; không đại diện cho cả nhóm NFR.
- **Đạt một phần:** đã có cơ chế, còn thiếu kiểm thử/biện pháp liên quan.
- **Chưa xác minh:** thiếu mục tiêu hoặc phép đo phù hợp.
- **Chưa đáp ứng trong lần chạy được ghi nhận:** có bằng chứng lỗi cụ thể; không suy tình trạng dịch vụ hiện tại từ log cũ.

## 2. Kết quả kiểm thử chạy lại trong lượt rà soát

| Kiểm tra | Kết quả thực tế | Giới hạn |
| --- | --- | --- |
| Frontend typecheck app/test | Đạt | Không thay thế kiểm tra runtime |
| Frontend test:ci | 106/106 đạt, 17 tệp | HTTP giả lập/DOM; không phải browser E2E, load test hoặc % coverage |
| Backend offline test được chọn | 100/100 đạt | Không mở PostgreSQL/Supabase; không chạy BackendApplicationTests cần DB |
| Build production/JAR/SSR | Kế thừa kết quả phần production-config cùng ngày: build và SSR loopback mock đạt | Không chạy lại build trong lượt này; chưa có proxy HTTPS/DB/Cloudinary thật |
| Khởi động IntelliJ với Supabase | Log người dùng gửi: thất bại EAUTHQUERY | Đã chạy đúng backend/default/8080; chưa xác minh DB đã hồi phục |

Lệnh backend: `mvnw.cmd -o -Dtest=*ServiceTest,*RepositoryTest,*ImageUpdateTest,*ValidationTest,*PerformanceTest,ApiErrorHandlingTest,SanPhamPageSecurityTest,PhongChatUniquenessTest,ProductionConfigurationTest test`. Runtime máy hiện là Java 25; Java 21 vẫn là mục tiêu deploy/CI. Log ở `frontend/.angular/nfr-review-tests.log` và `backend/target/nfr-review-tests.log` (đều ignored).

Không cài dependency, không gửi source ra ngoài, không gọi database hoặc dịch vụ tra địa chỉ trong lượt này. Không sửa code ứng dụng để làm báo cáo trông đạt.

## 3. Bảng đánh giá theo thuộc tính chất lượng

| Nhóm | Đánh giá | Đã có bằng chứng | Khoảng trống trước khi kết luận đạt |
| --- | --- | --- | --- |
| Bảo mật xác thực và truy cập | Đạt một phần | BCrypt; JWT kiểm chữ ký/hạn; 401/403; role và ownership; validate đầu vào; CORS exact allowlist; loại secret local khỏi JAR | Chưa có kiểm thử xâm nhập/abuse; chưa thấy rate limit trong repo; token còn ở localStorage; lỗi đăng nhập phân biệt tài khoản không tồn tại/sai mật khẩu; dependency audit chưa chạy ở môi trường thật |
| Hiệu năng và mở rộng | Đạt một phần | Sản phẩm phân trang 12, API size 1–100; EntityGraph; batched buyer lookup; lazy routes; chat không chồng đọc tự động, dừng khi tab ẩn | Chưa có p95/p99, throughput, tải đồng thời, DB query plan hoặc mạng thật; chat vẫn đọc toàn bộ lịch sử; legacy product endpoints không phân trang; chưa có cache danh mục |
| Toàn vẹn và cạnh tranh dữ liệu | Đạt một phần | Transaction khi giao dịch; pessimistic lock hàng sản phẩm; tạo phòng chat READ_COMMITTED và tái sử dụng phòng cũ | Mock repository không chứng minh lock/rollback/commit dưới cạnh tranh PostgreSQL; unique migration phòng chat chưa áp dụng; chưa kiểm thử sự cố giữa upload và lưu DB |
| Khả dụng và phục hồi | Chưa đáp ứng trong lần chạy được ghi nhận; SLA chưa xác minh | Có thông báo lỗi và một số retry/timeout ở UI | Log khởi động Supabase EAUTHQUERY; chưa có bằng chứng khởi động end-to-end thành công, uptime, backup/restore, RPO/RTO, failover hoặc diễn tập rollback |
| Dễ sử dụng và tiếp cận | Đạt một phần | Menu mobile, label, aria, focus-visible, reduced motion, thông báo lỗi; kiểm thử DOM | Chưa kiểm thử màn hình thật theo viewport, trình duyệt mục tiêu, bàn phím/screen reader và không có đánh giá WCAG đầy đủ |
| Bảo trì và kiểm thử | Đạt một phần | Tách controller/service/repository, DTO, test, tài liệu và workflow CI | Số test không phải coverage; chưa có báo cáo coverage, OpenAPI hoặc CI GitHub đã chạy thành công; tài liệu spec lệch công nghệ/hành vi |
| Giám sát và chẩn đoán | Đạt một phần ở log cục bộ; chưa thấy hạ tầng giám sát trong repo | Spring Boot/Hibernate log; phản hồi API có message nhất quán | Handler lỗi tổng quát không ghi nguyên nhân tại điểm xử lý; chưa thấy correlation ID, health/metrics endpoint được cấu hình, tập trung log, alert hoặc kiểm thử không lộ PII. Dịch vụ log bên ngoài repo chưa được kiểm tra |
| Triển khai và cấu hình môi trường | Đạt một phần | Production profile validate schema; API /api; SSR internal URL/allowed host; env templates; JAR secret exclusions; IntelliJ runs | Chưa có staging HTTPS/proxy, mạng riêng, supervisor/health check, migration baseline hoặc proof chạy Java 21/DB thật |
| Quyền riêng tư và kiểm soát dữ liệu | Đạt một phần về giới hạn DTO; chưa đủ nội dung vận hành | Page DTO chỉ ID/tên người bán; quyền phòng chat được kiểm tra | Liên hệ vẫn công khai qua detail/legacy; chưa thấy thông báo/consent/lưu giữ và kênh quyền dữ liệu đủ trong source đã xem; tọa độ gửi tới Nominatim trước khi lưu tin nhắn. Đây là kiểm kê luồng dữ liệu, không phải kết luận vi phạm pháp luật |

Không có đủ bằng chứng để đánh dấu cả một nhóm trên là đạt hoàn toàn.

## 4. Bằng chứng code chính

### Bảo mật và phiên

- `backend/src/main/java/com/campus/share/config/SecurityConfig.java:71`: role USER/ADMIN và private endpoints; cùng file có CORS exact origins, JSON 401/403, BCrypt.
- `backend/src/main/java/com/campus/share/service/JwtService.java:46`: verify signature/claims bằng thư viện JWT; token có hạn 24 giờ.
- `backend/src/main/java/com/campus/share/service/AuthService.java:20`: đăng nhập trả hai thông báo khác nhau cho tài khoản không tồn tại và sai mật khẩu; đây là tín hiệu cần rà nguy cơ dò tài khoản, chưa thử tấn công thực tế.
- `frontend/src/app/services/auth-service.ts:100`: token lưu localStorage; timer hết hạn và xử lý stale 401 đã có test ở `session-expiry.spec.ts`.
- `backend/src/test/java/com/campus/share/config/SanPhamPageSecurityTest.java:52`: test private 401 và các ca role/CORS tiếp theo. Các test ownership/image/message cùng nhóm backend đã đạt; không suy ra coverage toàn dự án.

### Hiệu năng và toàn vẹn dữ liệu

- `backend/src/main/java/com/campus/share/service/SanPhamService.java:42`: phân trang và giới hạn size; các phương thức List cũ vẫn tồn tại.
- `backend/src/main/java/com/campus/share/repository/SanPhamRepository.java:19`: EntityGraph và dòng 36–38 có pessimistic lock.
- `backend/src/main/java/com/campus/share/service/PhongChatService.java:32`: transaction READ_COMMITTED, khóa sản phẩm trước khi kiểm tra phòng.
- `backend/src/main/java/com/campus/share/service/GiaoDichService.java:29`: transaction/lock khi tạo giao dịch. Chưa có kiểm thử DB thật cho hai người mua đồng thời hoặc rollback do lỗi DB.
- `frontend/src/app/chat/chat.ts:19`: refresh 5000 ms; `TinNhanRepository.java:10` trả List lịch sử đầy đủ, không có giới hạn trang. Khi dữ liệu tăng, payload/lần đọc vẫn tăng dù đã giảm request chồng.
- `frontend/src/app/app.routes.ts:6`: lazy secondary routes. Lần build production-config trước ghi initial 357.27 kB, transfer ước tính 96.56 kB; profile.css 6.56 kB còn vượt warning 4 kB nhưng chưa vượt error 8 kB. Đây là kích thước artifact, không phải thời gian tải/LCP.

### Vận hành và dữ liệu bên thứ ba

- `backend/src/main/resources/application-production.properties:3`: schema validate, CORS từ env, không đưa stacktrace vào response.
- `.github/workflows/ci.yml:1`: có workflow kiểm tra frontend/backend và bước npm audit; chưa có run GitHub được xác minh. Không gọi npm audit trong lượt này vì cần truy cập registry và gửi metadata dependency.
- `frontend/src/app/services/location-lookup-service.ts:11`: Nominatim reverse geocode với lat/lon; `frontend/src/app/chat/chat.ts:230` gọi trước khi gửi tin, có timeout/fallback. Tọa độ có thể gửi sang bên thứ ba ngay khi chọn gửi vị trí, không chỉ khi mở Google Maps. Bản audit pháp lý trước chỉ nêu Google Maps/Cloudinary/CDN nên phần kiểm kê bên nhận cần bổ sung Nominatim khi sửa chính sách.
- `CloudinaryService.java:28`: kiểm tra MIME header image và upload ngoài; đây chưa phải kiểm tra nội dung file bằng giải mã ảnh/magic bytes. Chưa kiểm thử Cloudinary thật hoặc xử lý ảnh mồ côi sau lỗi DB.
- `docs/intellij.md`: lỗi EAUTHQUERY và các bước kiểm tra DB; không tự sửa port/mật khẩu hoặc tắt schema validate để che lỗi.

## 5. Sáu mục đề xuất trong ZIP

| Mục trong Tinh_nang_de_xuat_&_Mo_rong | Hiện trạng theo source | Cách nghiệm thu cần bổ sung |
| --- | --- | --- |
| Centralized Logging ELK/Loki | Chưa thấy cấu hình triển khai trong repo | Log tập trung truy vấn được, liên kết request, có alert và kiểm soát PII |
| Caching danh mục | Chưa thấy cơ chế cache backend được khai báo | Chứng minh giảm query/latency, có invalidation khi dữ liệu đổi |
| Tăng độ phủ Unit Test | Đã tăng số lượng và nhóm hành vi được test | Chưa có báo cáo coverage hoặc mục tiêu đã thống nhất; không ghi đạt % |
| Swagger/OpenAPI | Chưa thấy spec/generator/dependency tương ứng | API spec khớp endpoint, DTO, lỗi và xác thực; kiểm tra drift |
| Spring Security Method Security | Chưa thấy EnableMethodSecurity/PreAuthorize | Có thể kiểm tra quyền ở service hiện tại; thiếu annotation không tự có nghĩa mọi endpoint không an toàn. Chỉ đánh dấu mục mở rộng chưa triển khai |
| Chuyển polling sang WebSocket | Chưa triển khai; vẫn polling | Nếu được chốt bắt buộc: đo trễ nhận tin, reconnect, auth và tải; không suy WebSocket tự bảo đảm hiệu năng |

Không tự tính năm mục mở rộng chưa triển khai thành năm lỗi bắt buộc của đề bài khi chưa được xác nhận là phạm vi nghiệm thu.

## 6. Những việc cần làm để nghiệm thu NFR

1. **Khôi phục khả năng chạy end-to-end:** kiểm tra Supabase, cấu hình đúng, server khởi động được với schema validate, luồng đăng nhập/sản phẩm/chat chạy trên staging. Hiện log lỗi là trở ngại trực tiếp.
2. **Chốt một bảng NFR đo được:** nhóm sở hữu yêu cầu xác định tải đồng thời, dataset, p95/p99 và tỷ lệ lỗi; mục tiêu uptime và RPO/RTO; browser/viewport; mức coverage và yêu cầu bảo mật. Chưa gán con số trong báo cáo vì tài liệu chưa có.
3. **Kiểm thử tính đúng dưới cạnh tranh:** DB tạm, hai người mua/tạo phòng đồng thời, rollback và unique constraint, không mất tin nhắn. Không dùng database production để diễn tập.
4. **Đo hiệu năng thực tế:** seed dữ liệu có kích thước xác định, benchmark pagination/search/chat-history, kiểm tra query plan và index dựa trên phép đo. Đặt giới hạn lịch sử chat nếu cần; cân nhắc cache/WebSocket theo kết quả và yêu cầu đã chốt.
5. **Bảo mật, UX và quyền riêng tư:** kiểm tra abuse đăng nhập, secret/dependency trong phạm vi được cho phép, chiến lược token, dữ liệu công khai, Nominatim và Cloudinary; E2E browser, responsive và accessibility trên môi trường mục tiêu.
6. **Diễn tập vận hành:** CI thật, health/metrics/alert, backup và restore, rollback phiên bản/schema, sau đó ghi kết quả theo từng tiêu chí NFR. Có workflow hoặc có backup không thay thế việc kiểm thử phục hồi.

Các bước trên là kế hoạch kiểm chứng, không phải thay đổi yêu cầu đã được duyệt. Báo cáo không sửa source, schema, dependency, credential hoặc hạ tầng; chỉ thêm tài liệu và chạy kiểm thử cục bộ.
