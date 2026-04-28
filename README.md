# Cong-Nghe-Web
- Campus Share & Sell - Dự án Thuê đồ & Thanh lý Sinh viên
Dự án xây dựng nền tảng kết nối sinh viên trong trường để thuê đồ dùng (máy ảnh, trang phục, lều trại...) hoặc mua bán thanh lý giáo trình, đồ điện tử cũ.

🛠 Công nghệ sử dụng
Backend: Java Spring Boot 3.x (Maven), Spring Data JPA, Spring Web, Lombok.

Frontend: Angular 17+.

Database: PostgreSQL (Cloud hosting by Supabase).

Quản lý mã nguồn: Git & GitHub.
- Hướng dẫn cài đặt cho thành viên mới
1. Chuẩn bị môi trường
Cài đặt JDK 25.

Cài đặt Node.js (Bản LTS).

Cài đặt IntelliJ IDEA và VS Code.

2. Cài đặt Backend (Spring Boot & Maven)
Mở IntelliJ, chọn Open và trỏ vào thư mục backend.

Đợi IntelliJ tự động nhận diện file pom.xml và tải các thư viện Maven (sẽ mất vài phút ở lần đầu).

Nhấn nút Run (màu xanh) ở file BackendApplication.java để khởi động. API sẽ chạy tại: http://localhost:8080.

Mẹo: Nếu dự án bị lỗi thư viện, hãy chạy lệnh mvnw clean install(chạy không được thì hỏi ông Bụt AI nha!) trong terminal của IntelliJ.

3. Cài đặt Frontend (Angular)
Mở VS Code, trỏ vào thư mục frontend.

Mở Terminal trong VS Code và chạy lệnh để tải các thư viện (bắt buộc):

Lệnh này: npm install

Lệnh này: ng serve

Truy cập để check tại địa chỉ: http://localhost:4200
- Quy trình làm việc nhóm bằng Git
Để dự án không bị xung đột code, mọi thành viên bắt buộc làm theo quy trình sau (nhập lệnh không có dấu ""):
+ Cập nhật code mới nhất
"git checkout main" -
"git pull origin main" -
+ Tạo nhánh riêng để làm tính năng:
"git checkout -b feature/ten-cua-ban" - "git add ." - "git commit -m "ten-cua-ban"" - "git push origin feature/ten-cua-ban"
+ Lưu code sau khi làm xong:
"git add ." -
"git commit -m "Mô tả tính năng đã hoàn thành"" -
"git push origin feature/ten-cua-ban" -
+ Gộp code: Lên GitHub tạo Pull Request để Leader kiểm tra và merge vào nhánh main (Bước này sẽ hơi rối nhớ hỏi ông Bụt AI chỉ nha!).
