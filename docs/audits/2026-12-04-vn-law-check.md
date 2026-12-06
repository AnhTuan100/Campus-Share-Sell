# Rà soát pháp lý sơ bộ — Campus Share & Sell

> 🤖 Báo cáo do AI tạo từ mã nguồn, chỉ để tham khảo, không phải ý kiến pháp lý. Phần lớn mục 🔴 là chỉnh sửa nhỏ trong code, làm được trong vài giờ, không cần quá lo. Việc gì quan trọng thì hỏi lại người làm luật.

Ngày rà soát: **04/12/2026**, Asia/Saigon. Công cụ: [vn-law-check](https://github.com/mhfed/vn-law-check), hướng dẫn [SKILL.md](https://github.com/mhfed/vn-law-check/blob/main/SKILL.md) và triage. Câu mở đầu trên theo mẫu upstream; thời gian thực tế cho consent, backend và dữ liệu cần được ước lượng riêng.

## Phạm vi và cách thực hiện

- Chạy script upstream đã đọc nguồn trên `frontend/src` và `backend/src/main/java`, sau đó đối chiếu form, route, DTO, controller và service thực tế. Hai log và manifest SHA-256 nằm cùng thư mục báo cáo.
- Dùng checklist dữ liệu cá nhân (01), TMĐT (02), an ninh mạng (03), người tiêu dùng (04), giao dịch điện tử (06); sàng lọc quảng cáo (05) và AI (07). Không suy nghĩa vụ từ riêng tên dependency.
- Không chạy installer, không sửa AGENTS.md hoặc mã ứng dụng; bộ hướng dẫn được đọc cho lần rà soát này, chưa cài thành skill tự động cho các chat sau. Chỉ thêm tài liệu báo cáo và log. Không gửi source tới dịch vụ audit bên ngoài, không đọc credential, không kết nối database hoặc chạy website.
- Danh mục luật upstream cập nhật 21/11/2026, chưa quá ba tháng. Đã kiểm tra metadata Công báo cho Luật 91/2025/QH15, Luật 122/2025/QH15 và NĐ 356/2025/NĐ-CP, NĐ 248/2026/NĐ-CP. Không đồng nghĩa đã kiểm tra toàn bộ điều khoản, sửa đổi và tình trạng hiệu lực; mức xác minh nêu ở nguồn cuối báo cáo.

## Phân loại

Script gợi ý **mức 3** vì có đăng nhập và người bán bên thứ ba. Đọc code xác nhận có đăng sản phẩm, mua/thuê, trao đổi người mua/người bán. Đây là **phân loại checklist theo chức năng**, không xác nhận nền tảng có quy mô lớn, doanh nghiệp đang kinh doanh hay đã mở cho công chúng. Bối cảnh repo là project học tập; dữ liệu thật, pháp nhân và triển khai thực tế chưa được xác minh.

Script không phát hiện tracking, AI hoặc mobile app. Không áp nghĩa vụ AI chỉ vì dự án được hỗ trợ viết bằng Codex; chat hiện tại là chat giữa người dùng. Không thấy cổng thanh toán tích hợp trong các luồng đã đọc; `CHUA_THANH_TOAN` là trạng thái nội bộ, không chứng minh có thu tiền trực tuyến.

## Dữ liệu và các nơi có thể nhận dữ liệu

| Dữ liệu | Bằng chứng | Luồng quan sát được |
| --- | --- | --- |
| Tài khoản, mật khẩu, họ tên, số điện thoại, email | `frontend/src/app/register/register.html:11`; `backend/src/main/java/com/campus/share/service/AuthService.java:67` | Đăng ký gửi về backend; mật khẩu được băm trước khi lưu |
| Thông tin liên hệ người bán | `backend/src/main/java/com/campus/share/dto/SanPhamResponse.java:11`; `frontend/src/app/san-pham-detail/san-pham-detail.html:56` | DTO chi tiết/legacy chứa email, điện thoại; trang chi tiết hiển thị cho khách |
| Nội dung chat và tọa độ | `backend/src/main/java/com/campus/share/service/TinNhanService.java:42` | Lưu thành tin nhắn; người trong phòng và ADMIN có thể đọc theo service |
| Tọa độ trên liên kết bản đồ | `frontend/src/app/chat/chat.ts:202`; `frontend/src/app/chat/chat.html:34` | Tọa độ đặt trong URL Google Maps; link mở khi người dùng bấm, không phải SDK bản đồ tự tải |
| Ảnh bài đăng | `backend/src/main/java/com/campus/share/service/CloudinaryService.java:49` | Có đường gọi upload Cloudinary khi cấu hình hợp lệ; ảnh có thể chứa dữ liệu cá nhân, không mặc định mọi ảnh đều chứa |
| IP và metadata kết nối tới bên ngoài | `frontend/src/index.html:12` | Trình duyệt có thể gọi jsDelivr, Google Fonts để tải CSS/font. Không tự gán các tài nguyên này là analytics |

Vùng lưu database, Cloudinary, backup và log triển khai **chưa xác minh**. `FOREIGN_HOST=no` của scanner không loại trừ dịch vụ bên thứ ba hoặc chuyển dữ liệu xuyên biên giới; mẫu dò không nhận diện đầy đủ Cloudinary và cấu hình vận hành.

## Các mục cần xử lý

### 🔴 1. Form đăng ký thu dữ liệu nhưng chưa có thông tin xử lý và cơ chế đồng ý có thể kiểm chứng trong luồng đã đọc

Bằng chứng: toàn bộ form `frontend/src/app/register/register.html:11` đến nút gửi ở dòng 123 thu họ tên, số điện thoại, email; không có thông báo mục đích hoặc lựa chọn đồng ý. `RegisterRequest.java:11` chỉ nhận các trường tài khoản; `AuthService.java:67`–74 lưu người dùng mà không có phiên bản nội dung/mục đích/thời điểm đồng ý trong luồng này.

Rủi ro: người dùng đăng ký chưa được biết rõ dữ liệu dùng cho việc gì, ai tiếp cận và phần nào được công bố. Không dùng việc bấm đăng ký hoặc cấp quyền trình duyệt làm bằng chứng bao trùm mọi mục đích. Đây là khoảng trống code cần ưu tiên, **không phải kết luận mọi xử lý đều phải dựa vào đồng ý**; phải xác định căn cứ phù hợp và ngoại lệ trước khi thiết kế.

Căn cứ: Điều 9 Luật 91/2025/QH15 (ban hành 26/06/2025, hiệu lực 01/01/2026); Điều 6 NĐ 356/2025/NĐ-CP (ban hành 31/12/2025, hiệu lực 01/01/2026; số điều theo checklist, chưa đọc toàn văn trong lượt này). Nội dung cơ bản của Điều 9 được đối chiếu tài liệu giới thiệu của Kiểm toán Nhà nước [S5].

**Prompt sửa:**

```text
Rà luồng đăng ký tại frontend/src/app/register/register.html:11, backend/src/main/java/com/campus/share/dto/RegisterRequest.java:11 và service/AuthService.java:67. Xác định căn cứ và mục đích xử lý; thêm thông tin dữ liệu/mục đích/bên xử lý/quyền người dùng và link chính sách. Nếu dùng đồng ý làm căn cứ, xin đồng ý rõ ràng, không tích sẵn, tách mục đích tùy chọn; backend kiểm tra và lưu nội dung hoặc phiên bản, thời điểm, mục đích cùng chủ thể. Không tự tạo thông tin pháp nhân hay áp dụng migration lên database thật. Không sửa chỗ khác.
```

### 🟡 2. API công khai trả thông tin liên hệ và metadata tài khoản người bán

`SecurityConfig.java:68` cho phép GET sản phẩm công khai; `SanPhamController.java:90` trả `SanPhamResponse` chứa email, điện thoại, tên tài khoản và role (`SanPhamResponse.java:11`). Trang chi tiết dòng 56–57 hiển thị liên hệ. Các endpoint legacy danh sách/tìm kiếm cũng map cùng DTO.

Chưa xác minh người bán đã được thông báo hoặc chọn công khai các trường này ngoài code. Cần xác định dữ liệu tối thiểu để giao dịch, mặc định riêng tư cho phần không cần công khai, và lựa chọn công bố phù hợp; cân nhắc liên hệ qua chat. Thay DTO cần kiểm tra tương thích. Không kết luận dữ liệu đã bị khai thác thực tế.

Căn cứ rà soát: Điều 9 Luật 91/2025/QH15 [S1, S5]; căn cứ cụ thể cho từng mục đích công bố cần kiểm tra riêng.

### 🟡 3. Chia sẻ vị trí gửi ngay sau khi lấy tọa độ, chưa giải thích đầy đủ người nhận/lưu trữ

`chat.ts:180` lấy vị trí chính xác; callback dòng 185 gửi ngay vào phòng. Nút “Gửi vị trí” thể hiện hành động chủ động và trình duyệt còn có cơ chế cấp quyền, nhưng `chat.html:56` không giải thích việc lưu trong lịch sử, quyền đọc của ADMIN, hoặc tọa độ được gửi sang Google Maps khi mở liên kết. Đọc `TinNhanService.java:110` xác nhận ADMIN có quyền truy cập phòng.

Nên có thông báo trước khi gửi, cho xem/xác nhận hoặc hủy, mô tả đối tượng được đọc và chính sách lưu/xóa; nói rõ liên kết dịch vụ ngoài. Không coi quyền geolocation của trình duyệt là sự đồng ý pháp lý cho mọi xử lý sau đó.

Căn cứ rà soát: Điều 9 Luật 91/2025/QH15 [S1, S5]; phân loại dữ liệu nhạy cảm và yêu cầu bổ sung theo NĐ 356/2025/NĐ-CP cần đối chiếu toàn văn [S2].

### 🟡 4. Chưa tìm thấy trang chính sách và kênh thực hiện quyền dữ liệu trong phạm vi đã xem

`app.routes.ts:4`–13 và `app.html:36` chưa có route/link chính sách; tìm kiếm trong source không thấy luồng yêu cầu rút đồng ý/xuất hoặc xóa dữ liệu. `UserController.java:16`–24 hiện có xem/sửa profile, chưa thấy cơ chế tiếp nhận các yêu cầu khác trong controller này. Không suy rằng bên vận hành không có kênh ngoài ứng dụng.

Nên công khai chính sách đúng dữ liệu thực tế, thời gian lưu từng nhóm, bên nhận và một kênh liên hệ có người xử lý. Xóa tài khoản không nhất thiết xóa ngay mọi chứng từ giao dịch; cần quy tắc lưu giữ và xử lý dữ liệu liên quan trước khi triển khai. Không tự hứa thời hạn hoặc điền email giả.

Căn cứ: Điều 4 Luật 91/2025/QH15; Điều 5 NĐ 356/2025/NĐ-CP theo checklist (điều khoản và thời hạn chi tiết chưa xác minh trong lượt này) [S1, S2].

### 🟡 5. Điều kiện thuê và nội dung xác nhận giao dịch cần rõ hơn

`san-pham-detail.html:44` hiển thị một mức giá VND. `san-pham-detail.ts:260` chỉ xác nhận muốn mua/thuê sản phẩm. Backend `GiaoDichService.java:58` tự ấn định thuê 7 ngày và dòng 64 lấy giá sản phẩm làm tổng tiền. Trong UI tĩnh đã đọc chưa thấy giải thích đơn vị giá thuê, thời hạn 7 ngày, phí/giao nhận hoặc đổi trả. Mô tả do người bán nhập có thể bổ sung, chưa có dữ liệu runtime để xác nhận.

Nên cho xem lại thời hạn, tổng tiền, phí áp dụng và điều kiện trước khi chốt. `GiaoDich.java:23` lưu tham chiếu sản phẩm; có tổng tiền và ngày nhưng chưa có bản chụp điều kiện giao dịch/phiên bản điều khoản để đối chiếu khi sản phẩm thay đổi. Không coi đây là bằng chứng hợp đồng vô hiệu.

Căn cứ rà soát từ checklist: Luật 122/2025/QH15 (10/12/2025, hiệu lực 01/07/2026), Luật 19/2023/QH15 (20/06/2023, hiệu lực 01/07/2024), Luật 20/2023/QH15 (22/06/2023, hiệu lực 01/07/2024). Điều khoản thông tin giao dịch và lưu thông điệp dữ liệu cần tra toàn văn trước khi chốt thiết kế pháp lý; không khẳng định đã đối chiếu các điều cụ thể [S3, S4].

### 🟡 6. Chưa tìm thấy thông tin chủ quản, quy chế và kênh khiếu nại cho nền tảng

Các route và nội dung ứng dụng đã xem chưa thể hiện một khu vực công bố chủ quản, quy chế hoạt động, hàng cấm, xử lý tranh chấp hoặc tiếp nhận khiếu nại. Có quyền quản trị không đồng nghĩa có quy trình khiếu nại cho người dùng. Cần phân biệt bản demo học tập với nền tảng vận hành thật trước khi xác định nghĩa vụ cụ thể.

Căn cứ rà soát: Luật 122/2025/QH15, NĐ 248/2026/NĐ-CP (30/06/2026, hiệu lực 01/07/2026). Số điều/nghĩa vụ áp dụng cho mô hình thực tế cần người phụ trách pháp lý đối chiếu; mới xác minh metadata văn bản ở Công báo [S3, S4].

### 🟡 7. Dịch vụ bên thứ ba và hồ sơ vận hành cần xác minh trước khi mở công khai

Đã thấy Cloudinary, CDN/font và liên kết bản đồ; chưa xác minh region DB/backup, dữ liệu thực gửi, hợp đồng nhà cung cấp, thời gian lưu hay hồ sơ pháp nhân. Không kết luận đang chuyển dữ liệu ra nước ngoài chỉ từ thương hiệu dịch vụ.

Nếu có chuyển dữ liệu cá nhân xuyên biên giới, rà Điều 20 Luật 91/2025/QH15 và ngoại lệ; nghĩa vụ đánh giá tác động/nhân sự theo Điều 21, 33, 38 cần xét chủ thể, quy mô và dữ liệu nhạy cảm. Các số điều theo checklist, chưa xác minh toàn văn trong lượt này. Cũng cần kiểm tra quy trình sự cố và xử lý yêu cầu cơ quan chức năng theo phạm vi Luật An ninh mạng 116/2025/QH15 (hiệu lực 01/07/2026 theo checklist; CHƯA XÁC MINH độc lập trong lượt này). Không tự suy thời hạn lưu log hoặc nghĩa vụ lưu tại Việt Nam cho mọi website. Đây là nhóm câu hỏi cần người vận hành và người làm luật xác nhận, không phải kết luận hồ sơ đang thiếu.

## Điểm quan sát được đáp ứng từng tiêu chí hẹp

- 🟢 Có chức năng người dùng xem/sửa profile (`UserController.java:16`, `:21`) — hỗ trợ một phần quyền dữ liệu theo Luật 91/2025/QH15, không chứng nhận đáp ứng mọi quyền.
- 🟢 DTO danh sách phân trang chỉ có ID/tên người bán (`SanPhamSummaryResponse.java:11`), giúp giới hạn dữ liệu công khai. Điểm này không áp dụng cho endpoint legacy/chi tiết nêu ở mục 2.
- 🟢 Vị trí chỉ được lấy sau khi gọi hành động gửi (`chat.ts:162`); code đã đọc không theo dõi liên tục. Đây là tiêu chí hành vi hẹp, không thay thế thông báo xử lý ở mục 3.
- ⚪ Chưa phát hiện analytics/marketing tracker, AI hoặc mobile app trong phạm vi scan và luồng đọc. Không đề xuất banner cookie, nhãn AI hoặc checklist mobile chỉ để hoàn thành hình thức. Quảng cáo/KOL, livestream, chữ ký số và dịch vụ chứng thực chưa được phát hiện; cần rà lại nếu bổ sung sau này.

## Thứ tự khắc phục đề xuất

1. Chốt mục đích, dữ liệu công khai và người nhận; chuẩn bị chính sách cùng luồng đồng ý đăng ký có backend lưu bằng chứng.
2. Rà phạm vi thông tin liên hệ công khai và thông báo vị trí.
3. Hoàn thiện điều kiện mua/thuê, bản ghi điều kiện giao dịch và kênh hỗ trợ/khiếu nại.
4. Trước khi vận hành với dữ liệu thật: xác minh nhà cung cấp, region, lưu giữ/xóa, quy trình sự cố, chủ thể kinh doanh và thủ tục áp dụng.

Có thể yêu cầu: **“soạn chính sách bảo mật cho dự án này”**; bản nháp phải dùng thông tin vận hành thật và đánh dấu chỗ chưa biết, không tự điền pháp nhân hoặc thời hạn lưu.

## Nguồn và mức xác minh

- [S1 — Công báo Luật 91/2025/QH15](https://congbao.chinhphu.vn/van-ban/luat-so-91-2025-qh15-45578.htm): kiểm tra số hiệu, tên, ngày ban hành/hiệu lực. Link tải toàn văn qua CDN không truy cập được bằng công cụ web trong lượt này; không ghi đã đọc toàn văn.
- [S2 — Công báo NĐ 356/2025/NĐ-CP](https://congbao.chinhphu.vn/van-ban/nghi-dinh-so-356-2025-nd-cp-468371.htm): xác minh metadata; các điều cụ thể ở trên được dẫn từ checklist và cần kiểm tra lại.
- [S3 — Công báo Luật 122/2025/QH15](https://congbao.chinhphu.vn/van-ban/luat-so-122-2025-qh15-468683/61714.htm): xác minh metadata.
- [S4 — Công báo NĐ 248/2026/NĐ-CP](https://congbao.chinhphu.vn/van-ban/nghi-dinh-so-248-2026-nd-cp-469983.htm): xác minh metadata.
- [S5 — Kiểm toán Nhà nước, tài liệu giới thiệu Luật Bảo vệ dữ liệu cá nhân](https://sav.gov.vn/vi/page/tongkiemtoan/bai-viet/tai-lieu-gioi-thieu-luat-bao-ve-du-lieu-ca-nhan): đối chiếu yêu cầu biết rõ dữ liệu/mục đích/bên kiểm soát/quyền, sự tự nguyện và phương thức kiểm chứng ở Điều 9; không thay thế văn bản gốc.
- [Checklist và danh mục nguồn upstream](https://github.com/mhfed/vn-law-check/blob/main/sources/legal-references.md): nguồn hướng dẫn, không phải cơ quan ban hành luật. Manifest ghi hash những file đã tải; không khẳng định đã pin commit.

## Giới hạn & Khuyến nghị

Đây là rà soát mã nguồn đang có thay đổi local, không phải bản deploy. Không kiểm tra dữ liệu thật, lưu lượng mạng, quy trình ngoài ứng dụng, hồ sơ hành chính, cloud region, database hoặc mức phạt. Không chạy lại test ứng dụng vì lượt này chỉ tạo tài liệu và log; kết quả 90/90 frontend, 85/85 backend của lượt trước không phải kiểm thử tuân thủ pháp lý.

Không suy “không tìm thấy” thành “không tồn tại”, không kết luận website vi phạm hoặc đạt tuân thủ toàn diện. Những điểm 🟢 chỉ xác nhận hành vi code hẹp, không phải chứng nhận pháp lý. Trước khi dùng dữ liệu thật hoặc mở kinh doanh, nên có người làm luật xem lại căn cứ, ngoại lệ và các mục 🔴. Lỗi bảo mật kỹ thuật, bản quyền và thuế ngoài phạm vi báo cáo này cần kiểm tra riêng khi có yêu cầu.
