# newqr

Hệ thống ghi nhận sửa chữa Andon: thợ quét QR, đăng nhập và nhập form báo sửa chữa; quản trị xem và quản lý dữ liệu.

Công nghệ: Java 17, Spring Boot 3.3, Thymeleaf, Apache POI (xuất Excel), MySQL 5.7+/8. Ngôn ngữ giao diện: Việt, English, 中文.

## Cấu trúc

```
newqr/
├── pom.xml
├── database/qrrepair.sql                   tạo database qrrepair (bảng, view, dữ liệu mẫu) - chỉ cần chạy một file này
├── application-local.properties.example    mẫu cấu hình riêng (mật khẩu MySQL, mật khẩu tài khoản mẫu)
└── src/main
    ├── java/com/factory/andon              config, dto, model, repo, web
    └── resources                           application.properties, messages*.properties, static, templates
```

## Chạy dự án

1. Mở `pom.xml` bằng IntelliJ IDEA (Open as Project), SDK JDK 17 trở lên.
2. Chạy `database/qrrepair.sql` một lần trong MySQL.
3. Copy `application-local.properties.example` thành `application-local.properties` (cạnh `pom.xml`), điền tài khoản MySQL.
   Để tạo tài khoản lần đầu, thêm các dòng sau rồi xóa đi sau lần chạy đầu:
   ```
   app.seed.admin-password=...
   app.seed.user-password=...
   app.seed.viewer-password=...
   ```
4. Sửa `app.base-url` trong `application.properties` đúng địa chỉ máy chủ.
5. Chạy class `AndonApplication`, mở http://localhost:8080, đăng nhập admin, vào menu "Mã QR" để thêm Andon và copy link tạo mã QR.

Đóng gói: `mvn package`, rồi chạy từ thư mục có `application-local.properties`:

```
java -jar target/newqr-1.0.0.jar
```

Mở cổng 8080 trên firewall của máy chủ.

## Tạo mã QR

- Mỗi dòng ở "Mã QR" (và mỗi mã tài sản ở trang chi tiết) có nút "Tải QR" để tải ảnh PNG riêng lẻ.
- Nút "Excel QR Andon" / "Excel QR máy" xuất file `andon-qr-labels-<ngày>.xlsx` theo bộ lọc đang chọn, chỉ gồm mục đang dùng (tối đa 1000 mã). Sheet "Nhãn QR" xếp sẵn 3 nhãn mỗi hàng, 4 hàng mỗi trang A4 để in và cắt dán; sheet "Danh sách" để đối chiếu.
- Trang chi tiết Andon có nút xuất QR của Andon đó và các máy thuộc nó.
- Link trong QR lấy từ `app.base-url`; đổi địa chỉ máy chủ thì phải xuất và in lại QR. Nếu server báo lỗi tạo ảnh, chạy thêm `-Djava.awt.headless=true`.

## Phân quyền

| Quyền  | Làm được |
|--------|----------|
| ADMIN  | Xem, thêm, sửa, xóa dữ liệu; quản lý mã QR, mã tài sản, nhân viên, tài khoản |
| USER   | Quét QR và nhập form báo sửa chữa |
| VIEWER | Chỉ xem trang Dữ liệu và Mã QR |
| QR | Như VIEWER, thêm quyền thêm, sửa, xóa Mã QR |

Trang "Phân quyền" (`/admin/users`, chỉ ADMIN): thêm, đổi tên, đặt lại mật khẩu, đổi quyền USER/VIEWER/QR, xóa tài khoản. Tài khoản ADMIN không sửa được trên web. Tài khoản bị thay đổi sẽ bị đăng xuất ngay. Mật khẩu 8-64 ký tự.

## Mã tài sản (máy móc)

- Một Andon có 0, 1 hoặc nhiều mã tài sản; mỗi mã thuộc đúng một Andon và không được trùng. Quản lý tại "Mã QR" > bấm số mã ở cột "Mã tài sản".
- Thêm nhiều mã: mỗi dòng một mã, ghi chú sau dấu phẩy hoặc Tab (dán 2 cột từ Excel được).
- Quét QR Andon: không có mã tài sản thì để trống; có đúng một mã thì tự ghi; nhiều mã thì thợ chọn trong form.
- QR riêng từng máy (`/form?qr=a1m1&asset=A1-001`): tự ghi cả Andon và mã tài sản.
- Mã tài sản đã có dữ liệu sửa chữa thì không xóa được, chỉ tắt.

## Nhân viên sửa chữa (`/admin/technicians`, chỉ ADMIN)

- Bảng `technician`: `id` tự sinh, `emp_code` (mã, không trùng), `full_name` (tên), `department` (bộ phận) và `job_title` (chức vụ); hai cột cuối có thể để trống.
- Thêm, sửa, xóa từng người hoặc dán nhiều dòng (mã, tên, bộ phận, chức vụ cách nhau dấu phẩy hoặc Tab; bộ phận và chức vụ có thể bỏ trống).
- Trong form báo sửa chữa, gõ vào ô Tên nhân viên hoặc Mã nhân viên sẽ hiện tối đa 8 gợi ý; chọn một dòng sẽ điền cả hai ô. Vẫn có thể nhập tay. Form không hiển thị bộ phận và chức vụ.
- Trang Dữ liệu hiển thị bộ phận và chức vụ của nhân viên theo mã nhân viên trong bản ghi (không có trong danh sách thì để trống).
- Sửa hoặc xóa nhân viên không làm thay đổi tên và mã đã lưu trong dữ liệu sửa chữa.

## Thu thập dữ liệu sửa chữa

Việc gọi thợ do hệ thống riêng đảm nhận; ứng dụng này chỉ ghi dữ liệu sửa chữa.

Form gồm 5 mục gấp/mở: Sự cố, Ảnh trước, Xử lý, Ảnh hưởng sản xuất, Ảnh sau và hoàn thành. Ô chi tiết chỉ hiện khi chọn đúng mục.

1. Quét QR, nhập sự cố, chụp **ảnh trước** (bắt buộc). Ảnh tải lên ngay và tạo phiếu nháp.
2. Sửa máy, quét lại QR: phiếu nháp mở lại (trong 24 giờ), giữ giờ quét ban đầu. Nội dung đã gõ được nhớ trên điện thoại đó.
3. Nhập xử lý, ảnh hưởng sản xuất, **ảnh sau** (bắt buộc), người thực hiện, giờ xong.

Mỗi mục tối đa 3 ảnh. Phiếu nháp bỏ dở quá 48 giờ bị xóa khi có phiếu mới. Chi phí do ADMIN nhập ở trang sửa bản ghi; trang này không bắt buộc các mục mới và ảnh (để sửa được dữ liệu cũ).

Ảnh lưu tại `app.upload-dir` (mặc định `./uploads`). **Sao lưu thư mục này cùng với database.**

FineReport cấp thêm `GRANT SELECT ON qrrepair.v_repair_part TO 'fr_read'@'%';`.

## Xuất Excel

Nút "Xuất Excel" ở góc trên bên phải của các trang:

| Trang | File | Nội dung |
|-------|------|----------|
| Dữ liệu | `repair-data-<ngày>.xlsx` | Theo đúng bộ lọc đang chọn (tối đa 100.000 dòng), kèm bộ phận và chức vụ |
| Mã QR | `andon-qr-<ngày>.xlsx` | 2 sheet: Mã QR và Mã tài sản, theo bộ lọc đang chọn |
| Nhân viên | `technicians-<ngày>.xlsx` | Theo ô tìm kiếm đang chọn |

ADMIN và VIEWER xuất được Dữ liệu và Mã QR; chỉ ADMIN xuất được Nhân viên. Tiêu đề cột theo ngôn ngữ đang chọn.

## Đa ngôn ngữ

Nút VI | EN | 中文 trên thanh đầu trang, lưu trong cookie `lang` 1 năm. Chữ hiển thị nằm trong `messages.properties` (vi), `messages_en.properties`, `messages_zh.properties`.

## FineReport

Kết nối tới database `qrrepair`, đọc view `v_repair` (cột `asset_code` nằm cuối).

## Bảo mật

- Không dùng tài khoản root cho ứng dụng:
  ```sql
  CREATE USER 'andon_app'@'localhost' IDENTIFIED BY 'mat-khau-manh';
  GRANT SELECT,INSERT,UPDATE,DELETE ON qrrepair.* TO 'andon_app'@'localhost';
  ```
- FineReport chỉ cần đọc:
  ```sql
  CREATE USER 'fr_read'@'%' IDENTIFIED BY 'mat-khau-khac';
  GRANT SELECT ON qrrepair.v_repair TO 'fr_read'@'%';
  ```
- Không gửi `application-local.properties` cho người khác; mật khẩu đã lộ thì phải đổi.
- Nên đặt sau Nginx/IIS có HTTPS, rồi bật `server.servlet.session.cookie.secure=true` và đổi `app.base-url` sang `https://`.
- Chỉ mở cổng 8080 cho mạng nhà máy; không mở cổng MySQL 3306 ra ngoài máy chủ.
