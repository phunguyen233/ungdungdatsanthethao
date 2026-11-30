# Ứng dụng Đặt Sân Thể Thao – Phân công & quy ước

Android · Java · SQLite (SQLiteOpenHelper) · minSdk 24

Ứng dụng dành cho **nhân viên / chủ sân** dùng (không có đăng nhập): nhân viên quản lý sân,
nhập thông tin khách khi khách gọi đặt sân, rồi quản lý các đơn đặt.

---

## 1. Ai làm gì

### Người 1 – Phân hệ 1: Trang chủ + Quản lý sân
| Chức năng | File |
|---|---|
| Trang chủ | `ui/trangchu/MainActivity.java`, `layout/activity_main.xml` |
| Danh sách sân (tìm kiếm, lọc loại) | `ui/san/DanhSachSanActivity.java`, `activity_danh_sach_san.xml`, `item_san.xml`, *(tự tạo)* `ui/san/SanAdapter.java` |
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
| Danh sách đơn (tìm, lọc trạng thái / ngày) | `ui/dondat/DanhSachDonActivity.java`, `activity_danh_sach_don.xml`, `item_don_dat.xml`, *(tự tạo)* `ui/dondat/DonDatAdapter.java` |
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
| `common/BaseActivity.java` | Toolbar, nút quay lại, `thongBao()` |
| `AndroidManifest.xml` | Khai báo Activity |
| `res/values/colors.xml`, `styles.xml`, `themes.xml` | Màu, style dùng chung |

Mọi Activity **kế thừa `BaseActivity`** (không cần tự thêm Toolbar vào layout).
Gọi `datTieuDe("Tiêu đề", true)` để đặt tiêu đề + nút ←.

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

**Đổi cấu trúc bảng:** sửa `DatabaseHelper` → tăng `DB_VERSION` (hoặc gỡ app trên máy ảo rồi cài lại).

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

**Xoá sân** (`SanDAO.xoa`)
- Sân chưa có đơn nào → xoá hẳn.
- Sân đã có đơn → **không xoá**, chuyển sang `ngung_hoat_dong` (ẩn khỏi danh sách) để đơn cũ vẫn xem được.

**Doanh thu** = tổng `tong_tien` các đơn **không bị huỷ** trong khoảng ngày.

---

## 5. Các điểm nối giữa phân hệ (đã nối sẵn)

| Từ | Đến | Truyền |
|---|---|---|
| Trang chủ (N1) | Danh sách sân / Đặt sân / Đơn đặt / Thống kê | – |
| Chi tiết sân (N1) – nút "Đặt sân này" | Đặt sân (N2) | `Constants.EXTRA_SAN_ID` |
| Đặt sân thành công (N2) | Chi tiết đơn (N3) | `Constants.EXTRA_DON_ID` |
| Danh sách đơn (N3) | Chi tiết đơn (N3) | `Constants.EXTRA_DON_ID` |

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
