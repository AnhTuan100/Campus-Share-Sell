# Chạy project trong IntelliJ IDEA

## Thiết lập lần đầu

1. Mở thư mục gốc **Cong-Nghe-Web**. Thư mục `.run/` chỉ có trên máy đã cấu hình và bị Git bỏ qua. Với clone mới, tạo Maven Run Configuration trong `backend` với `spring-boot:run -Dspring-boot.run.profiles=default -Dspring-boot.run.arguments=--spring.jpa.hibernate.ddl-auto=validate`. Tạo npm Run Configuration cho script `start` trong `frontend` và nhóm cả hai bằng Compound.
2. Trong Maven tool window, chọn **Reload All Maven Projects**. Nếu chưa thấy backend, dùng **Add Maven Project** và chọn `backend/pom.xml`.
3. Chọn **JDK 21** tại **File → Project Structure → Project SDK** và kiểm tra JRE của **Settings → Build Tools → Maven → Runner**, cùng SDK của Maven Importer. Project nhắm Java 21; cấu hình IDE hiện tại chọn JDK 25. Các thư mục JDK đã kiểm tra có 25/17/11, chưa thấy 21. Lượt này không cài JDK hoặc đổi SDK hiện có. JDK 25 đã build local được nhưng có vấn đề tương thích một số mock test; 21 vẫn là runtime mục tiêu.
4. Chọn Node.js project interpreter (Node 24) trong Settings. Cấu hình npm cần tính năng Node.js/JavaScript của bản IntelliJ đang dùng. Nếu không có, chạy `npm run start` trong Terminal với working directory là `frontend`. Không tự cài plugin hoặc dependency.

## Chạy ứng dụng

Mở **Run → Edit Configurations**, chọn cấu hình tương ứng:

| Tên | Hành động |
| --- | --- |
| Campus - Backend Local | Maven chạy Spring Boot, working directory `backend`, profile `default`, schema chỉ `validate` |
| Campus - Frontend Local | npm chạy script `start` từ `frontend/package.json` |
| Campus - Full Stack Local | Chạy đồng thời hai cấu hình trên |

Chọn **Campus - Full Stack Local** trên thanh công cụ và bấm ▶. Nếu IDE đang mở chưa cập nhật file ngoài, đồng bộ hoặc mở lại project. Compound không chờ backend sẵn sàng; nếu trang lỗi API lúc mới chạy, tải lại sau khi backend báo Started. Dừng cả hai tiến trình trong Run tool window sau khi dùng.

- Frontend: **http://localhost:4200**.
- Backend: cổng **8080**; `/api` là tiền tố API, không phải trang chủ. Có thể kiểm tra endpoint công khai `/api/san-pham/page` khi server đã chạy.

Backend dùng cấu hình Maven để không phụ thuộc loại run configuration Spring Boot hoặc tên module IntelliJ. Debug Maven không được coi là đã thiết lập breakpoint trong JVM ứng dụng. Nếu cần debug Java, dùng Application/Spring Boot với main class `com.campus.share.BackendApplication`, classpath module `backend`, working directory `$PROJECT_DIR$/backend`, profile `default`, program argument `--spring.jpa.hibernate.ddl-auto=validate`. Cấu hình Spring Boot cũ được giữ nguyên.

## Database và cấu hình local

Profile mặc định đọc `backend/src/main/resources/application-local.properties` khi working directory là `backend`. File local đã tồn tại trên máy lúc kiểm tra; giá trị trong file chưa được đọc hoặc xác minh. Mẫu các key ở `backend/src/main/resources/application-local.properties.example`: datasource PostgreSQL và Cloudinary nếu dùng upload ảnh.

Không đưa giá trị secret vào `.run/*.xml` hoặc commit Git. Các cấu hình không tạo database, cài dependency hoặc thay credential.

**Bấm Run backend sẽ kết nối database đã cấu hình**, có thể là Supabase. Lượt này chỉ tạo cấu hình, chưa khởi động backend hoặc truy cập DB. Cấu hình chạy ghi đè `ddl-auto=validate`: kiểm tra schema, không tự tạo/sửa bảng. Nếu thiếu schema, cần chuẩn bị trên database phù hợp, không đổi sang `create-drop` để chạy tạm. Sau khi khởi động, thao tác ứng dụng vẫn có thể ghi dữ liệu theo chức năng.

## Khi gặp lỗi

- Không thấy cấu hình: mở đúng root, đồng bộ file và kiểm tra Maven/Node.js support.
- Maven thiếu dependency: tải dependency trong một bước được cho phép; không thêm tự động cài dependency vào Before launch.
- Không tìm thấy main class: reload Maven, kiểm tra SDK/module. Cấu hình cũ có thể cần chọn lại module backend.
- Thiếu datasource: kiểm tra working directory và file local hoặc biến môi trường, không gửi secret lên chat.
- Nếu thiếu `auth_session`, kiểm tra đúng database/schema. Đối chiếu `backend/db/2026-12-06-auth-session.sql` và hướng dẫn migration trong [runbook](../deploy/STAGING.md) trước khi áp dụng. Giữ `validate`.
- Cổng 8080/4200 đã dùng: dừng phiên cũ; đổi port phải cập nhật API/CORS tương ứng.
- Frontend lỗi API: đợi backend sẵn sàng. Development dùng localhost:8080 và CORS mặc định localhost:4200; kiểm tra biến `CORS_ALLOWED_ORIGINS` nếu máy đang giữ cấu hình production.

### Supabase báo EAUTHQUERY khi khởi động

Log ngày 04/12/2026 đã xác nhận đúng working directory `backend`, profile `default` và Tomcat bắt đầu ở cổng 8080. Ứng dụng dừng ở bước mở kết nối PostgreSQL với thông báo `authentication query failed: connection to database not available`. Metadata cấu hình local cho thấy dùng Supabase transaction pooler cổng 6543, có tùy chọn SSL và các trường username/password; việc có giá trị không chứng minh credential hợp lệ.

Đây là lỗi tại bước kết nối/xác thực database, chưa phải lỗi schema hoặc bằng chứng sai JDK. Không đổi `validate` thành `update`, không reset mật khẩu hoặc đổi cổng chỉ từ thông báo này.

1. Kiểm tra project trong Supabase Dashboard có đang paused, khởi động lại hoặc báo lỗi dịch vụ không. Nếu paused, chủ project có thể Resume theo hướng dẫn Supabase.
2. Trong SQL Editor của đúng project, kiểm tra khả năng chạy `SELECT 1;`. Nếu chưa chạy được, cần xử lý tình trạng database trước; thay cấu hình IntelliJ không làm database hoạt động lại.
3. Nếu SQL Editor chạy được nhưng ứng dụng vẫn lỗi, đối chiếu nguyên bộ thông số trong Connect với file local: host, database, user, port/mode và mật khẩu database. Không dùng anon/service-role API key thay mật khẩu PostgreSQL.
4. Với backend chạy lâu dài, tài liệu Supabase hướng dẫn direct connection hoặc session pooler khi cần IPv4; lấy đầy đủ thông số từ Connect, không chỉ sửa 6543 thành 5432 rồi coi là đã khắc phục. Lỗi availability có thể vẫn tồn tại sau khi đổi mode.

Chưa đăng nhập Dashboard, chạy SQL hoặc thử lại kết nối thật trong lượt chẩn đoán này; nguyên nhân sâu hơn của database/pooler chưa được xác minh. Tham khảo [Supabase connection modes](https://supabase.com/docs/guides/database/connecting-to-postgres) và [khôi phục project paused](https://supabase.com/docs/guides/platform/free-project-pausing).

## Xác minh

Kiểm tra XML, đường dẫn, script, liên kết compound và profile local. Chưa kiểm tra giao diện IntelliJ hoặc chạy ứng dụng với DB thật. Không ghi đè `.idea`, không sửa mã ứng dụng; không cần chạy lại unit test cho thay đổi cấu hình IDE này.

Tham khảo: [JetBrains run configurations](https://www.jetbrains.com/help/idea/run-debug-configuration.html), [npm configuration](https://www.jetbrains.com/help/idea/run-debug-configuration-npm.html), [compound configurations](https://www.jetbrains.com/help/idea/run-debug-multiple.html).
