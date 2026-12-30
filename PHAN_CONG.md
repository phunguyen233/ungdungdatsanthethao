# Booking Sport – Phân công và quy ước

Chia việc **theo luồng nghiệp vụ trọn vẹn**. Mỗi người làm một phân hệ, gồm màn hình Android, lớp DAO, API trên máy chủ và các bảng dữ liệu liên quan. Ba phân hệ có khối lượng tương đương: 12, 11 và 13 use case.

Đường dẫn Java tính từ `app/src/main/java/com/example/datsanthethao/`, máy chủ ở `server/src/`.

---

## 1. Ai làm gì

### Người 1 – Nguyễn Quang Hoàng (B24DCCC127): Phân hệ 1 – Tài khoản, cơ sở, sân và lịch
| Chức năng (use case) | App Android | API / máy chủ |
|---|---|---|
| UC01–04 Đăng ký, đăng nhập, quên mật khẩu (OTP email), sửa thông tin, đổi mật khẩu | `ui/chung/taikhoan/DangNhapActivity`, `DangKyActivity`, `TaiKhoanFragment`; `data/TaiKhoanDAO` | `/auth/dang-ky`, `/auth/dang-nhap`, `/auth/quen-mat-khau`, `/auth/dat-lai-mat-khau`, `/toi`; `mail.js` |
| Khung chính chủ sân, Tổng quan | `ui/chusan/trangchu/MainActivity`, `TongQuanFragment` | `/san/dem`, `/don/dem` (dùng chung) |
| UC05 Quản lý cơ sở (vị trí, % cọc, tạm ngừng) | `ui/chusan/coso/CoSoActivity`, `CoSoAdapter`; `data/CoSoDAO` | `/co-so` |
| UC06–09 Danh sách sân, thêm/sửa/xoá, chi tiết, giờ mở cửa, giờ vàng | `ui/chusan/san/*`, `ui/chung/adapter/SanAdapter`; `data/SanDAO`; `model/San` (`tinhTien`) | `/san`, `/san/:id/lich`; `tinhTien` |
| UC11 Tạo lịch đặt cho khách gọi điện | `ui/chusan/dondat/DatSanActivity`; `data/DatSanDAO` | `POST /don`, `/don/trung-lich` |
| UC12 Lịch cố định hằng tuần | `ui/chusan/dondat/DatSanActivity`; `model/LichCoDinh` | `/lich-co-dinh` |
| UC10 Lịch tổng các sân | `ui/chusan/lichtong/LichTongActivity`, `LichTongView` | `/lich-tong` |
| Bảng dữ liệu | | `tai_khoan`, `ma_dat_lai_mat_khau`, `co_so`, `san`, `lich_co_dinh` |

### Người 2 – Nguyễn Chí Tâm (B24DCCC241): Phân hệ 2 – Đặt sân và quản lý đơn đặt
| Chức năng (use case) | App Android | API / máy chủ |
|---|---|---|
| Khung app khách hàng | `ui/khachhang/trangchu/KhachMainActivity` | |
| UC13 Tìm cơ sở / sân gần nhất, lọc môn | `ui/khachhang/trangchu/KhachTrangChuFragment`; `common/ViTri`; `data/KhachDAO` | `/kh/co-so`, `/kh/san` |
| UC14 Trang cơ sở, giờ còn trống | `ui/khachhang/datsan/KhachCoSoActivity` | `/kh/san/:id`, `/kh/san/:id/lich` |
| UC15 Đặt sân | `ui/khachhang/datsan/KhachDatSanActivity`, `DatSanKhach` | `POST /kh/don` |
| UC17–18 Đơn của tôi, huỷ đơn (hoàn theo hạn 24 giờ) | `ui/khachhang/dondat/KhachDonFragment` | `GET /kh/don`, `/kh/don/:id/huy` |
| UC20–23 Danh sách đơn, xác nhận/từ chối, sửa/huỷ, thu tiền | `ui/chusan/dondat/DanhSachDonFragment`, `ChiTietDonActivity`; `ui/chung/adapter/DonDatAdapter`; `data/DonDatDAO` | `GET /don`, `/don/:id` (GET, PUT, PATCH) |
| UC24 Khách quen | `ui/chusan/khachquen/KhachQuenActivity`; `data/KhachHangDAO` | `/khach` |
| UC25 Thống kê doanh thu | `ui/chusan/dondat/ThongKeActivity`; `model/ThongKe` | `/thong-ke` |
| Bảng dữ liệu | | `don_dat` (đọc `san`, `co_so`, `danh_muc_san`) |

### Người 3 – Nguyễn Hoàng Phú (B24DCCC224), trưởng nhóm: Phân hệ 3 – Thanh toán, dòng tiền và quản trị hệ thống + tích hợp
| Chức năng (use case) | App Android | API / máy chủ |
|---|---|---|
| UC16 Thanh toán cọc qua QR, SePay báo tiền tự xác nhận | `ui/khachhang/thanhtoan/ThanhToanActivity`; `model/ThanhToan` | `/kh/don/:id/thanh-toan`, `/sepay/webhook` (`thanh_toan.js`) |
| UC37 Tự huỷ đơn quá 15 phút chưa cọc | | `donDepHetHan` (chạy mỗi 60 giây) |
| UC26–27 Ví chủ sân và ví khách hàng, rút tiền, tài khoản nhận tiền | `ui/chung/taikhoan/ViActivity`, `NhanTienActivity`; `data/ViDAO`, `NhanTienDAO` | `/vi`, `/vi/rut`, `/nhan-tien` (`vi.js`) |
| UC28 Tổng quan hệ thống (biểu đồ, việc cần xử lý) | `ui/quantri/trangchu/QuanTriActivity`, `QtTongQuanFragment`, `BieuDoCot`, `ThanhPhan`; `ui/quantri/adapter/TheQt`; `data/QuanTriDAO` | `/qt/tong-quan` |
| UC29–31 Duyệt chủ sân, khoá cơ sở, khoá tài khoản | `ui/quantri/duyetchusan/QtChuSanFragment`, `ui/quantri/nguoidung/QtTaiKhoanFragment` | `/qt/chu-san`, `/qt/co-so`, `/qt/tai-khoan` |
| UC32–35 Rút tiền của chủ sân và khách, thống kê ví, đối soát, cấu hình SePay | `ui/quantri/taichinh/QtTaiChinhFragment` | `/qt/rut-tien`, `/qt/doi-soat`, `/qt/thanh-toan`, `/qt/tai-chinh/dem` |
| UC36 Danh mục sân dùng chung | `ui/quantri/danhmuc/DanhMucSanActivity`; `data/DanhMucDAO`; `model/DanhMucSan` | `/danh-muc` |
| Tích hợp | File chung (mục 2), `data/ApiClient` | Khung `app.js`, JWT, phân quyền `chiCho`, SQL `server/sql/01–08`, triển khai Render + Supabase |
| Bảng dữ liệu | | `thanh_toan`, `giao_dich_sepay`, `yeu_cau_rut`, `cau_hinh_thanh_toan`, `danh_muc_san` |

### Việc chung
| Việc | Cách làm |
|---|---|
| Use case, Figma, báo cáo, slide | Mỗi người làm phần phân hệ của mình; trưởng nhóm tổng hợp (`tai-lieu/`) |
| Kiểm thử chéo | Phú kiểm phân hệ 1 · Hoàng kiểm phân hệ 2 · Tâm kiểm phân hệ 3 |
| Thuyết trình, demo | Mỗi người demo đúng luồng mình làm, theo thứ tự 1 → 2 → 3 |

---

## 2. File chung (trưởng nhóm giữ, sửa thì nhắn trước)

| File | Nội dung |
|---|---|
| `data/ApiClient.java` | Gọi API HTTPS kèm JWT, đổi mã lỗi sang câu tiếng Việt |
| `model/*` | Lớp dữ liệu |
| `common/Constants.java` | `API_URL`, trạng thái, khoá Intent |
| `common/PhienDangNhap.java` | Lưu token, vai trò; mở đúng giao diện theo vai trò |
| `common/BaseActivity.java`, `BaseFragment.java`, `TabActivity.java` | Thanh tiêu đề, thông báo, tự làm mới khi tab hiện ra |
| `common/ChayNen.java`, `KhungXuong.java` | Gọi mạng trên luồng nền, khung xương khi tải |
| `common/FormatUtils.java`, `KiemTra.java`, `OTimKiem.java`, `UiUtils.java`, `HopThoaiLyDo.java` | Định dạng tiền/ngày/giờ, kiểm tra nhập liệu, ô tìm kiếm, màu và nhãn trạng thái, hộp thoại nhập lý do |
| `AndroidManifest.xml`, `res/values/*`, `res/drawable/ic_*` | Khai báo Activity, màu, style, font Be Vietnam Pro, icon |
| `server/src/app.js` (phần khung), `server/sql/*` | Khung máy chủ, xác thực, cấu trúc CSDL |

Mọi màn hình chỉ gọi DAO, **không gọi API trực tiếp**. Mọi gọi mạng phải chạy qua `ChayNen`.

---

## 3. Quy tắc nghiệp vụ

**Trạng thái đơn:** `cho_xac_nhan` → `da_xac_nhan` → `hoan_thanh`. Đơn có thể chuyển sang `da_huy` hoặc `tu_choi` (có lý do).
- Đơn `da_huy` / `tu_choi` không giữ chỗ và không tính doanh thu.
- Doanh thu = đơn `da_xac_nhan` + `hoan_thanh`.

**Trùng lịch:** cùng sân, cùng ngày, `BD_cũ < KT_mới AND KT_cũ > BD_mới`.
- Đặt nối tiếp được, ví dụ 18:00–19:00 rồi 19:00–20:00.
- Máy chủ khoá dòng sân (`SELECT … FOR UPDATE`) trong giao dịch rồi mới kiểm tra.

**Giá:** mỗi sân có giờ mở/đóng cửa, có thể có giá giờ vàng (khung giờ trong tuần hoặc cả ngày T7/CN).
- Tiền tính theo từng phút: `⌊(giá_thường × phút_thường + giá_vàng × phút_vàng) / 60⌋`.
- Công thức viết giống nhau ở `tinhTien` (máy chủ) và `San.tinhTien` (app).

**Cọc:** mỗi cơ sở tự đặt % cọc (mặc định 30%).
- Tiền cọc làm tròn lên hàng nghìn.
- Khách đặt qua app được giữ chỗ **15 phút**. Quá hạn chưa có tiền thì đơn tự huỷ.
- Nội dung chuyển khoản là `BSP<mã>`.

**Huỷ và hoàn tiền:**
- Khách huỷ trước giờ chơi **từ 24 giờ** được hoàn toàn bộ; sát giờ hơn mất phần cọc.
- Chủ sân huỷ hoặc từ chối thì khách được hoàn toàn bộ.
- Tiền hoàn vào **ví khách** ngay và trừ khỏi ví chủ sân. Khách khai tài khoản ngân hàng rồi yêu cầu rút.

**Ví chủ sân và ví khách:** không lưu số dư mà tính từ các đơn.
- Chủ sân: đơn đã qua giờ chơi thì tiền vào số dư khả dụng.
- Rút tối thiểu 10.000 đ, mỗi lúc chỉ một yêu cầu đang chờ.
- Quản trị chuyển khoản tay, nội dung `RUT<mã>`, rồi nhập mã giao dịch.
- Quản trị chỉ xem số liệu tổng của từng tài khoản, không xem từng đơn.

**Tài khoản:**
- Mật khẩu tối thiểu 6 ký tự, băm bằng bcrypt.
- Mã OTP hết hạn sau 10 phút, sai 5 lần thì bị huỷ, 60 giây mới gửi lại được.
- Chủ sân phải được quản trị duyệt thì khách mới thấy sân.

Chi tiết API và cấu hình SePay: xem [server/README.md](server/README.md).

---

## 4. Làm việc với Git

1. Mỗi người làm trên nhánh riêng, trước mỗi buổi chạy `git pull origin main` để lấy mã mới.
2. Chỉ sửa file thuộc phân hệ của mình. File chung (mục 2) thì nhắn trưởng nhóm trước.
3. Xong một chức năng thì mở **Pull Request vào `main`**. Trưởng nhóm xem lại, chạy thử rồi mới gộp.
4. Không commit khoá bí mật (`DATABASE_URL`, `JWT_SECRET`, khoá gửi email, khoá SePay): chỉ đặt chúng trong biến môi trường trên Render.
