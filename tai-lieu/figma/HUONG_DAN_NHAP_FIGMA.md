# Thiết kế giao diện Booking Sport – file Figma (bản mới, 3 vai trò)

Bộ khung vẽ lại theo giao diện **app hiện tại** (nhánh `main`): đăng nhập theo vai trò, Khách hàng, Chủ sân, Quản trị hệ thống. Mỗi file `.svg` là **vector**: kéo vào Figma sẽ thành các layer sửa được (chữ, khung, nút, icon), đã đặt tên tiếng Việt.

File Figma của nhóm (chia 3 trang: Design System + Khách hàng · Chủ sân · Quản trị):
https://www.figma.com/design/LOTl8oduPs7oukTC7XZHZO/Booking-Sport-–-Giao-diện

Khi có ví khách hàng, 7 khung đã đổi hoặc mới thêm: `09`, `24`, `26`, `27`, `29`, `30` và `33`. Nếu file Figma trên web còn khung cũ, xoá các khung đó rồi kéo lại 7 file SVG này vào đúng trang.
(Muốn giảng viên xem được: trong Figma bấm **Share** → quyền **Anyone with the link · can view** → Copy link.)

## Danh sách khung (360 × 800, cỡ điện thoại Android)

| File | Màn hình |
|---|---|
| `00_TongQuan_LuongManHinh.svg` | Cả 33 khung xếp theo vai trò, có mũi tên luồng chuyển màn |
| `00_DesignSystem.svg` | Màu, kiểu chữ, nút, chip, nhãn trạng thái, ô nhập, ô khung giờ, icon |
| `01_DangNhap`, `02_DangKy` | Chung: đăng nhập, đăng ký (chọn Khách hàng / Chủ sân) |
| `03`–`09` `KH_…` | Khách hàng: trang chủ (cơ sở gần nhất), trang cơ sở, đặt sân, xác nhận, thanh toán cọc QR, đơn của tôi, tài khoản (có mục Ví của tôi) |
| `33_KH_ViCuaToi` | Khách hàng: ví cá nhân (tiền hoàn khi huỷ đơn, tài khoản nhận tiền, yêu cầu rút) |
| `10`–`25` `CS_…` | Chủ sân: tổng quan, danh sách / chi tiết / thêm sân, tạo lịch, lịch tổng, danh sách / chi tiết đơn, huỷ đơn, thu tiền, khách hàng, thống kê, cơ sở, sửa cơ sở (% cọc), ví, tài khoản |
| `26`–`32` `QT_…` | Quản trị: tổng quan (biểu đồ, việc cần xử lý), tổng quan cuộn (tiền thu hộ), duyệt chủ sân, tài chính, người dùng, danh mục sân, cá nhân |

Ảnh xem nhanh (không cần mở Figma): `00_XemTruoc_TongQuan.png`, `00_XemTruoc_DesignSystem.png`.

## Cách đưa vào Figma

1. Mở Figma → tạo file Design mới (ví dụ "Booking Sport – UI").
2. Kéo thả các file `.svg` vào canvas (hoặc **File → Import…**). Mỗi file thành một khung có các layer bên trong.
3. Nên tạo 4 trang: **Tổng quan**, **Khách hàng**, **Chủ sân**, **Quản trị**, rồi kéo khung tương ứng vào từng trang.
4. Chọn khung vừa nhập → bấm chuột phải → **Frame selection** (Ctrl/Cmd + Alt + G) nếu Figma nhập thành Group, để có khung chuẩn 360 × 800.
5. Font dùng là **Be Vietnam Pro** (có sẵn trong Figma, giống font trong app). Nếu Figma báo thiếu font, chọn Be Vietnam Pro trong hộp thoại thay font.
6. Muốn làm prototype: chế độ **Prototype**, kéo nối nút sang khung đích theo mũi tên trong `00_TongQuan_LuongManHinh.svg`.

## Ghi chú

- Màu và icon lấy đúng từ app (`res/values/colors.xml`, `res/drawable/ic_*.xml`).
- Dữ liệu trong khung là **dữ liệu mẫu** (tên, số điện thoại, số tài khoản minh hoạ), không phải dữ liệu thật của người dùng.
- Vẽ bằng script (Python sinh SVG), đối chiếu từng khung với ảnh chụp app chạy trên máy ảo Pixel 8.
