# Ứng dụng Đặt Sân Thể Thao – Phân công & quy ước

Android · Java · SQLite (SQLiteOpenHelper) · minSdk 24

Ứng dụng dành cho **nhân viên / chủ sân** dùng: đăng nhập bằng SĐT hoặc email, quản lý sân,
nhập thông tin khách khi khách gọi đặt sân, rồi quản lý các đơn đặt.

**Tài khoản dùng thử** (tạo sẵn khi cài app): `0123456789` (hoặc `admin@datsan.vn`) / `123456` – có sẵn 6 sân + 8 đơn mẫu.

**Dữ liệu riêng theo tài khoản:** mỗi tài khoản là 1 chủ sân, chỉ thấy sân / đơn / thống kê của mình.
Tài khoản đăng ký mới bắt đầu trống. Các DAO tự lọc theo `PhienDangNhap.layId()` – màn hình không cần làm gì thêm.

**Luồng màn hình:** Đăng nhập / Đăng ký → Khung chính 4 tab ở thanh điều hướng dưới
(**Tổng quan** · **Sân** · **Đơn đặt** · **Tài khoản**) → các màn chi tiết (Chi tiết sân, Thêm/Sửa sân,
Đặt lịch sân, Chi tiết đơn, Thống kê).

---

## 1. Ai làm gì

### Tài khoản + khung chính (dùng chung)
| Chức năng | File |
|---|---|
| Đăng nhập, quên mật khẩu | `ui/taikhoan/DangNhapActivity.java`, `activity_dang_nhap.xml`, `dialog_quen_mat_khau.xml` |
| Đăng ký | `ui/taikhoan/DangKyActivity.java`, `activity_dang_ky.xml` |
| Tab Tài khoản (sửa thông tin, đổi mật khẩu, đăng xuất) | `ui/taikhoan/TaiKhoanFragment.java`, `fragment_tai_khoan.xml` |
| Khung 4 tab + thanh điều hướng dưới | `ui/trangchu/MainActivity.java`, `activity_main.xml`, `menu/menu_bottom_nav.xml` |
| Tab Tổng quan (Dashboard) | `ui/trangchu/TongQuanFragment.java`, `fragment_tong_quan.xml` |
| Truy vấn bảng `tai_khoan`, phiên đăng nhập | `data/TaiKhoanDAO.java`, `common/PhienDangNhap.java`, `common/MatKhauUtils.java` |

### Người 1 – Phân hệ 1: Quản lý sân
| Chức năng | File |
|---|---|
| Tab Sân (tìm kiếm, lọc loại bằng chip) | `ui/san/DanhSachSanFragment.java`, `fragment_danh_sach_san.xml`, `item_san.xml`, `ui/san/SanAdapter.java` |
| Thêm sân / Sửa sân (chung 1 màn) | `ui/san/ThemSuaSanActivity.java`, `activity_them_sua_san.xml` |
| Xem chi tiết sân, Xoá sân | `ui/san/ChiTietSanActivity.java`, `activity_chi_tiet_san.xml` |
| Truy vấn bảng `san` | `data/SanDAO.java` ✅ đã viết sẵn |

### Người 2 – Phân hệ 2: Đặt lịch sân
| Chức năng | File |
|---|---|
| Chọn sân, chọn ngày, chọn giờ BD–KT, nhập khách, tính tiền, xác nhận | `ui/datsan/DatSanActivity.java`, `activity_dat_san.xml` |
| Kiểm tra trùng lịch, lưu đơn | `data/DatSanDAO.java` ✅ đã viết sẵn |

### Người 3 – Phân hệ 3: Quản lý đơn đặt + Tích hợp
| Chức năng | File |
|---|---|
| Tab Đơn đặt (tìm, lọc trạng thái / ngày bằng chip) | `ui/dondat/DanhSachDonFragment.java`, `fragment_danh_sach_don.xml`, `item_don_dat.xml`, `ui/dondat/DonDatAdapter.java` |
| Chi tiết đơn, cập nhật trạng thái, huỷ đơn | `ui/dondat/ChiTietDonActivity.java`, `activity_chi_tiet_don.xml` |
| Thống kê số đơn & doanh thu | `ui/dondat/ThongKeActivity.java`, `activity_thong_ke.xml` |
| Truy vấn đọc/sửa/thống kê đơn | `data/DonDatDAO.java` ✅ đã viết sẵn |
| **Tích hợp**: giữ các file chung, nối màn hình, test toàn app | xem mục 2 |

> Trong code, chỗ cần làm đều có ghi `// TODO (Người X)`.
> Android Studio: menu **View → Tool Windows → TODO** để xem hết.

---

## 2. File CHUNG – do Người 3 giữ, người khác muốn sửa thì nhắn trước

| File | Nội dung |
|---|---|
| `data/DatabaseHelper.java` | Tạo bảng + dữ liệu mẫu |
| `model/San.java`, `model/DonDat.java`, `model/ThongKe.java` | Lớp dữ liệu |
| `common/Constants.java` | Loại sân, trạng thái, giờ mở cửa, key Intent |
| `common/FormatUtils.java` | Định dạng tiền / ngày / giờ, tính tổng tiền |
| `common/BaseActivity.java` | Toolbar, nút quay lại, `thongBao()`, `thongBaoNhe()` (Snackbar) |
| `common/BaseFragment.java` | Fragment của các tab, tự gọi `lamMoi()` mỗi khi tab hiện ra |
| `common/UiUtils.java` | Màu + icon theo loại sân / trạng thái, nhãn "soft pill" (`toNhan`), xử lý tràn viền |
| `common/KiemTra.java`, `common/OTimKiem.java` | Kiểm tra SĐT/email, báo lỗi dưới ô nhập; ô tìm kiếm + trạng thái rỗng dùng chung |
| `AndroidManifest.xml` | Khai báo Activity |
| `res/values/colors.xml`, `styles.xml`, `themes.xml` | Màu, style dùng chung (Material 3, bo góc 14–20dp) |
| `res/drawable/ic_*.xml` | Bộ icon vector (Material) dùng toàn app |

Mọi Activity **kế thừa `BaseActivity`** (không cần tự thêm Toolbar vào layout).
Gọi `datTieuDe("Tiêu đề", true)` để đặt tiêu đề + nút ←.
Màn không cần Toolbar (Đăng nhập, khung chính) override `coThanhTieuDe()` trả về `false`.

---

## 3. Cơ sở dữ liệu

File DB: `dat_san_the_thao.db`

**Bảng `san`**

| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | INTEGER PK | tự tăng |
| ten_san | TEXT | bắt buộc |
| loai_san | TEXT | một giá trị trong `Constants.LOAI_SAN` |
| gia_thue | INTEGER | VNĐ / 1 giờ, ≥ 0 |
| dia_chi, mo_ta | TEXT | |
| trang_thai | TEXT | `hoat_dong` · `bao_tri` · `ngung_hoat_dong` |
| ngay_tao | TEXT | `yyyy-MM-dd HH:mm:ss` |
| tai_khoan_id | INTEGER | *(DB_VERSION 3)* chủ sân → `tai_khoan.id`. Đơn đặt thuộc sân nên cũng thuộc chủ sân đó |

**Bảng `tai_khoan`** *(thêm ở DB_VERSION 2)*

| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | INTEGER PK | tự tăng |
| ho_ten | TEXT | bắt buộc |
| sdt | TEXT UNIQUE | 10 số, bắt đầu bằng 0 – dùng để đăng nhập |
| email | TEXT UNIQUE | không phân biệt hoa thường – cũng dùng để đăng nhập |
| mat_khau, muoi | TEXT | SHA-256(muối + mật khẩu), **không lưu mật khẩu gốc** |
| vai_tro | TEXT | `quan_ly` (hiển thị "Chủ sân") · `nhan_vien` – đăng ký mới là chủ sân |
| ngay_tao | TEXT | `yyyy-MM-dd HH:mm:ss` |

**Bảng `don_dat`**

| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | INTEGER PK | tự tăng |
| san_id | INTEGER | khoá ngoại → `san.id` |
| ten_khach, sdt_khach | TEXT | bắt buộc |
| ghi_chu | TEXT | |
| ngay_dat | TEXT | `yyyy-MM-dd` |
| gio_bat_dau, gio_ket_thuc | TEXT | `HH:mm`, KT > BD (DB tự chặn) |
| don_gia | INTEGER | giá/giờ **lúc đặt** – sân đổi giá sau không ảnh hưởng đơn cũ |
| tong_tien | INTEGER | = don_gia × số phút / 60 |
| trang_thai | TEXT | xem mục 4 |
| ngay_tao | TEXT | `yyyy-MM-dd HH:mm:ss` |

**Quy ước:** ngày lưu `yyyy-MM-dd`, giờ lưu `HH:mm` (luôn 2 chữ số) để so sánh chuỗi được.
Hiển thị cho người dùng thì đổi bằng `FormatUtils.ngayDbSangVn()`, `FormatUtils.tien()`.

**Dữ liệu mẫu:** 6 sân + 8 đơn (hôm kia → ngày mai) được tạo tự động lần đầu mở app.

**Đổi cấu trúc bảng:** sửa `DatabaseHelper` → tăng `DB_VERSION` và viết bước nâng cấp trong `onUpgrade`
(v1 → v2 chỉ thêm bảng `tai_khoan`; v2 → v3 thêm cột `san.tai_khoan_id` và giao toàn bộ sân cũ
cho tài khoản mặc định `0123456789`. Dữ liệu sân + đơn cũ được giữ nguyên).

---

## 4. Quy tắc nghiệp vụ đã thống nhất

**Trạng thái đơn**
```
cho_xac_nhan ──► da_xac_nhan ──► hoan_thanh
      │                │
      └──────►  da_huy ◄┘
```
- Đơn mới tạo (Người 2) luôn là `cho_xac_nhan`.
- `hoan_thanh` và `da_huy` là trạng thái cuối, không đổi được nữa.
- Kiểm tra bằng `DonDatDAO.coTheChuyen(cu, moi)`.

**Trùng lịch** (`DatSanDAO.kiemTraTrungLich`)
- Cùng sân, cùng ngày, khoảng giờ chồng nhau: `BD_cũ < KT_mới AND KT_cũ > BD_mới`.
- **Đơn đã huỷ không tính** → huỷ xong thì khung giờ đó đặt lại được.
- Đặt sát nhau được: 17:00–19:00 và 19:00–21:00 **không** trùng.

**Đặt sân** – giờ mở cửa 06:00–22:00, tối thiểu 60 phút, bước 30 phút, không đặt ngày/giờ đã qua.
Giao diện chọn giờ là **lưới ô 30 phút**: ô đã có người đặt / đã qua giờ bị khoá; chạm 1 ô = chọn giờ bắt đầu
(tự lấy 60 phút), chạm ô phía sau = kéo dài.

**Tài khoản** – mật khẩu tối thiểu 6 ký tự; quên mật khẩu: nhập đúng cặp SĐT + email đã đăng ký để đặt lại.

**Xoá sân** (`SanDAO.xoa`)
- Sân chưa có đơn nào → xoá hẳn.
- Sân đã có đơn → **không xoá**, chuyển sang `ngung_hoat_dong` (ẩn khỏi danh sách) để đơn cũ vẫn xem được.

**Doanh thu** = tổng `tong_tien` các đơn **không bị huỷ** trong khoảng ngày.

---

## 5. Các điểm nối giữa phân hệ (đã nối sẵn)

| Từ | Đến | Truyền |
|---|---|---|
| Đăng nhập / Đăng ký | Khung chính (MainActivity) | – (lưu phiên trong `PhienDangNhap`) |
| Tab Tổng quan | Tab Sân / Tab Đơn đặt (lọc sẵn) / Đặt sân / Thêm sân / Thống kê | `MainActivity.chonTab()`, `moDonDat(trangThai, chiHomNay)` |
| Chi tiết sân (N1) – nút "Đặt sân này" | Đặt sân (N2) | `Constants.EXTRA_SAN_ID` |
| Đặt sân thành công (N2) | Chi tiết đơn (N3) | `Constants.EXTRA_DON_ID` |
| Tab Đơn đặt / Lịch hôm nay (Dashboard) | Chi tiết đơn (N3) | `Constants.EXTRA_DON_ID` |

Nhận dữ liệu: `getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1)`.

---

## 6. Làm việc với Git

1. Một người tạo repo GitHub, đẩy bộ khung này lên nhánh `main`, mời 2 bạn còn lại.
2. Mỗi người làm trên nhánh riêng:
   - `nguoi1-quanlysan`
   - `nguoi2-datsan`
   - `nguoi3-dondat`
3. **Chỉ sửa file của mình.** File chung (mục 2) nhắn Người 3 trước.
4. Xong một màn hình → Pull Request vào `main` → Người 3 xem rồi gộp.
5. Trước khi bắt đầu làm mỗi buổi: `git pull origin main` vào nhánh mình để lấy code mới.

Lịch gợi ý: Tuần 1 làm giao diện + adapter · Tuần 2–3 làm chức năng, gộp vào `main` mỗi tuần · Tuần 4 test toàn app, sửa lỗi, viết báo cáo.

---

## 7. Mở dự án

Android Studio → **File → Open** → chọn thư mục `ungdungdatsanthethao` → đợi Gradle sync → Run ▶.
Xem dữ liệu SQLite khi app đang chạy: **View → Tool Windows → App Inspection → Database Inspector**.
