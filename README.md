# Cong-Nghe-Web
- Campus Share & Sell - Dự án Thuê đồ & Thanh lý Sinh viên
Dự án xây dựng nền tảng kết nối sinh viên trong trường để thuê đồ dùng (máy ảnh, trang phục, lều trại...) hoặc mua bán thanh lý giáo trình, đồ điện tử cũ.

🛠 Công nghệ sử dụng
Backend: Java Spring Boot 3.x (Maven), Spring Data JPA, Spring Web, Lombok, Spring Security.

Frontend: Angular 17+.

Database: PostgreSQL (Cloud hosting by Supabase).

Quản lý mã nguồn: Git & GitHub.
- Hướng dẫn cài đặt cho thành viên mới
1. Chuẩn bị môi trường
Cài đặt JDK 21.

Cài đặt Node.js (Bản LTS).

Cài đặt IntelliJ IDEA và VS Code.

2. Cài đặt Backend (Spring Boot & Maven)
Mở IntelliJ, chọn Open và trỏ vào thư mục backend.

Đợi IntelliJ tự động nhận diện file pom.xml và tải các thư viện Maven (sẽ mất vài phút ở lần đầu).

**Cấu hình database & JWT (bắt buộc):**
```text
cd backend/src/main/resources
copy application-local.properties.example application-local.properties
```
Mở `application-local.properties` và điền `spring.datasource.*` và `jwt.secret` (tối thiểu 32 ký tự). File này **không** được commit (đã có trong `.gitignore`).

Nhấn nút Run (màu xanh) ở file BackendApplication.java để khởi động. API sẽ chạy tại: http://localhost:8080.

**Tài liệu báo cáo & Postman:** xem `docs/PHU-LUC-BAO-CAO.md` và import `docs/postman/Campus-Share-Sell.postman_collection.json`.

Mẹo: Nếu dự án bị lỗi thư viện, hãy chạy lệnh mvnw clean install(chạy không được thì hỏi ông Bụt AI nha!) trong terminal của IntelliJ.

3. Cài đặt Frontend (Angular)
Mở VS Code, trỏ vào thư mục frontend.

Mở Terminal trong VS Code và chạy lệnh để tải các thư viện (bắt buộc):

Lệnh này: npm install

Lệnh này: ng serve

Truy cập để check tại địa chỉ: http://localhost:4200
- Quy trình làm việc nhóm bằng Git (Chuẩn)
+ Để dự án không bị xung đột (Conflict), mọi thành viên hãy tuân thủ 3 giai đoạn sau:

+ Giai đoạn 1: Bắt đầu ngày mới (Cập nhật code)
Trước khi bắt đầu gõ code, hãy đảm bảo máy bạn có bản mới nhất của cả nhóm:

Chuyển về nhánh chính: "git checkout main"

Kéo code mới về: "git pull origin main"

+ Giai đoạn 2: Làm tính năng mới (Tạo nhánh riêng)
Tuyệt đối không code trên nhánh main. Hãy tạo một "Bành trướng lãng địa" cho mình:

Tạo và chuyển sang nhánh mới: "git checkout -b ten-cua-ban"

Nếu đã có nhánh thì của bản thân thì: "git checkout nhanh-cua-ban"

Sau khi tạo hãy đẩy nhánh này lên: "git push origin ten-cua-ban"

+ Giai đoạn 3: Lưu và đẩy code lên GitHub
Sau khi đã code xong và chạy thử trên máy mình thấy ổn:

Đóng gói các file đã sửa: "git add ."

Dán nhãn nội dung đã làm: git commit -m "Mô tả ngắn gọn việc đã làm"

Đẩy nhánh này lên Nhóm kín: "git push origin ten-cua-ban"

+ Giai đoạn 4: Gộp code vào bản gốc (Pull Request - PR)
Đây là bước "ông Bụt AI" nhắc bạn nè. Sau khi push xong, làm như sau:

Lên trang GitHub của dự án, bạn sẽ thấy một dòng thông báo màu vàng hiện lên kèm nút Compare & pull request. Bấm vào đó!

Viết vài dòng nhắn gửi cho Thầy Leader.

Bấm nút Create pull request.

Leader sẽ vào mục "Pull requests" trên GitHub, xem code có ổn không rồi mới bấm Merge để gộp vào main. (Luôn nhớ làm đúng cách, nếu làm sai có thể ảnh hưởng cả nhóm)
