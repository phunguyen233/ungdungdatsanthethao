# Danh sách công việc chi tiết

Đánh dấu `[x]` khi làm xong. Mỗi việc ghi rõ **file cần sửa** và **hàm có sẵn để gọi**.
Phần dữ liệu (DatabaseHelper, DAO, model) đã viết sẵn và đã test. Mỗi người chủ yếu làm **giao diện và xử lý trên màn hình**.

Ký hiệu: 🔴 bắt buộc · 🟡 nên có · 🟢 điểm cộng

---

## 👤 NGƯỜI 1 – Trang chủ + Quản lý sân

### A. Danh sách sân – `ui/san/DanhSachSanFragment.java` (tab Sân)
- [ ] 🔴 **Tạo `ui/san/SanAdapter.java`** (RecyclerView.Adapter) dùng layout `item_san.xml`
  - Hiện: tên sân, loại sân, địa chỉ, giá (`FormatUtils.tien(san.getGiaThue()) + "/giờ"`)
  - Nhãn trạng thái: `Constants.tenTrangThaiSan(...)`, màu xanh = hoạt động, cam = bảo trì
  - Bấm 1 dòng → mở `ChiTietSanActivity`, truyền `Constants.EXTRA_SAN_ID`
- [ ] 🔴 Trong `taiDanhSach()`: gán adapter cho `rvSan`, hiện `tvTrong` khi danh sách rỗng
- [ ] 🔴 Spinner `spLoaiSan`: phần tử đầu là "Tất cả", sau đó là `Constants.LOAI_SAN`
- [ ] 🔴 Chọn loại sân → gọi `taiDanhSach()` (chọn "Tất cả" thì truyền `null`)
- [ ] 🟡 Ô `edtTimKiem`: gõ chữ → lọc ngay (`addTextChangedListener` → `taiDanhSach()`)
- [ ] 🟢 Đếm số sân đang hiển thị, ghi lên tiêu đề, ví dụ "Quản lý sân (5)"

### B. Thêm / sửa sân – `ui/san/ThemSuaSanActivity.java`
- [ ] 🔴 Spinner loại sân lấy từ `Constants.LOAI_SAN`
- [ ] 🔴 Spinner trạng thái lấy từ `Constants.TRANG_THAI_SAN`, hiển thị bằng `Constants.tenTrangThaiSan`
- [ ] 🔴 Chế độ **sửa** (có `EXTRA_SAN_ID`): đổ dữ liệu `sanDangSua` lên các ô và chọn đúng spinner
- [ ] 🔴 Hàm `luuSan()` kiểm tra:
  - Tên không rỗng → báo lỗi bằng `edtTenSan.setError("...")`
  - Giá là số nguyên ≥ 0
- [ ] 🔴 Lưu: `sanDAO.them(san)` khi thêm mới, `sanDAO.capNhat(san)` khi sửa → `thongBao("Đã lưu")` → `finish()`
- [ ] 🟡 Không cho trùng tên sân (gọi `sanDAO.timKiem(ten, null)` để kiểm tra)

### C. Chi tiết sân – `ui/san/ChiTietSanActivity.java`
- [ ] 🔴 Hiển thị đủ: tên, trạng thái (màu nhãn), loại, giá (`FormatUtils.tien`), địa chỉ, mô tả
- [ ] 🔴 Nút **Xoá**: hiện `AlertDialog` hỏi xác nhận → `sanDAO.xoa(sanId)`:
  - `SanDAO.XOA_HAN` → "Đã xoá sân"
  - `SanDAO.XOA_MEM` → "Sân đã có đơn đặt nên được chuyển sang Ngừng hoạt động"
  - Sau đó `finish()`
- [ ] 🟡 Ẩn nút "Đặt sân này" nếu trạng thái sân không phải `Constants.SAN_HOAT_DONG`

### D. Trang chủ – `ui/trangchu/MainActivity.java`, `activity_main.xml`
- [ ] 🟡 Trang trí lại giao diện (icon, màu, ảnh banner…) – **giữ nguyên id các nút** vì Người 3 đã nối sẵn
- [ ] 🟢 Thêm mục "Lịch hôm nay": gọi `new DonDatDAO(this).timKiem(null, null, FormatUtils.homNay())`

### E. Kiểm thử phần của Người 1
- [ ] Thêm sân mới → sân hiện trong danh sách
- [ ] Sửa giá sân → đơn **cũ** của sân đó vẫn giữ giá cũ
- [ ] Xoá sân chưa có đơn → sân mất hẳn
- [ ] Xoá sân đã có đơn (ví dụ "Sân bóng Thành Công 1") → sân bị ẩn, đơn cũ vẫn xem được
- [ ] Bỏ trống tên / nhập giá là chữ → báo lỗi, không lưu

---

## 👤 NGƯỜI 2 – Đặt lịch sân (`ui/datsan/DatSanActivity.java`)

### A. Chọn sân
- [ ] 🔴 Đổ `dsSan` (đã lấy sẵn bằng `sanDAO.layDangHoatDong()`) vào `spSan` bằng `ArrayAdapter<San>` (tên sân hiện qua `toString()`)
- [ ] 🔴 Nếu có `sanIdTruyenVao` (mở từ Chi tiết sân) → chọn sẵn sân đó
- [ ] 🔴 Khi chọn sân: gán `sanDaChon`, hiện giá ở `tvGiaSan`, gọi `capNhatLichDaDat()` và `capNhatTongTien()`

### B. Chọn ngày – `chonNgay()`
- [ ] 🔴 Mở `DatePickerDialog`, chặn ngày quá khứ bằng `dialog.getDatePicker().setMinDate(System.currentTimeMillis())`
- [ ] 🔴 `ngayDaChon = FormatUtils.taoNgayDb(nam, thang, ngay)`, `tvNgay` hiển thị bằng `FormatUtils.ngayDbSangVn(ngayDaChon)`
- [ ] 🔴 Chọn xong → `capNhatLichDaDat()`

### C. Chọn giờ – `chonGio(boolean laGioBatDau)`
- [ ] 🔴 Mở `TimePickerDialog` ở chế độ 24 giờ
- [ ] 🔴 Làm tròn phút theo `Constants.BUOC_PHUT` (30 phút), ví dụ 07:10 → 07:00, 07:20 → 07:30
- [ ] 🔴 Gán `gioBatDau` / `gioKetThuc = FormatUtils.taoGio(gio, phut)` → gọi `capNhatTongTien()`
- [ ] 🟡 Chọn giờ bắt đầu xong mà chưa có giờ kết thúc → tự gợi ý giờ kết thúc = giờ bắt đầu + 1 tiếng

### D. Hiện các khung giờ đã có người đặt – `capNhatLichDaDat()`
- [ ] 🔴 Đã chọn sân và ngày → gọi `datSanDAO.layLichDaDat(sanId, ngay)`
- [ ] 🔴 Hiện lên `tvLichDaDat`, ví dụ "Đã có người đặt: 17:00–19:00, 19:00–21:00", hoặc "Cả ngày còn trống"

### E. Tính tiền – `capNhatTongTien()`
- [ ] 🔴 Đủ sân và 2 mốc giờ → `FormatUtils.tinhTongTien(sanDaChon.getGiaThue(), gioBatDau, gioKetThuc)`
- [ ] 🔴 `tvThoiLuong` = `FormatUtils.thoiLuong(FormatUtils.soPhut(bd, kt))`, `tvTongTien` = `"Tổng tiền: " + FormatUtils.tien(...)`

### F. Kiểm tra hợp lệ – `kiemTraHopLe()` (trả `null` nếu hợp lệ, ngược lại trả câu báo lỗi)
- [ ] 🔴 Đã chọn sân, ngày, giờ bắt đầu, giờ kết thúc
- [ ] 🔴 Giờ kết thúc > giờ bắt đầu
- [ ] 🔴 Nằm trong khung `Constants.GIO_MO_CUA` – `Constants.GIO_DONG_CUA` (06:00–22:00)
- [ ] 🔴 Thời lượng ≥ `Constants.THOI_LUONG_TOI_THIEU_PHUT` (60 phút)
- [ ] 🔴 Nếu đặt cho **hôm nay** thì giờ bắt đầu phải sau giờ hiện tại
- [ ] 🔴 Họ tên khách không rỗng
- [ ] 🔴 SĐT gồm 10 số, bắt đầu bằng 0 (`sdt.matches("0\\d{9}")`)

### G. Xác nhận đặt sân – `xacNhanDatSan()` (khung đã viết sẵn)
- [ ] 🟡 Trước khi lưu: hiện `AlertDialog` tóm tắt đơn (sân, ngày, giờ, khách, tổng tiền) → "Xác nhận" / "Huỷ"
- [ ] ✅ Kiểm tra trùng lịch, lưu đơn, chuyển sang Chi tiết đơn – **đã có sẵn**, chỉ cần không làm hỏng

### H. Kiểm thử phần của Người 2
Dữ liệu mẫu: **Sân bóng Thành Công 1** hôm nay đã có đơn 19:00–21:00.
- [ ] Đặt 18:00–19:00 → **được** (đặt sát giờ không tính là trùng)
- [ ] Đặt 20:00–21:30 → **báo trùng**
- [ ] Đặt 18:00–22:00 → **báo trùng**
- [ ] Huỷ đơn 19:00–21:00 (bên Người 3) rồi đặt lại 19:00–21:00 → **được**
- [ ] Đặt 30 phút / đặt 05:00 / đặt giờ đã qua / SĐT 9 số → đều **báo lỗi**
- [ ] Đặt 07:00–08:30 sân 300.000 đ/giờ → tổng tiền **450.000 đ**

---

## 👤 NGƯỜI 3 – Quản lý đơn đặt + Thống kê + Tích hợp

### A. Danh sách đơn – `ui/dondat/DanhSachDonFragment.java` (tab Đơn đặt)
- [x] 🔴 **Tạo `ui/dondat/DonDatAdapter.java`** dùng layout `item_don_dat.xml`
  - `tvMaDon` = "#" + id · `tvTenSan` · `tvThoiGian` = "dd/MM/yyyy · 17:00–19:00"
  - `tvKhachHang` = "Tên khách · SĐT" · `tvTongTien` = `FormatUtils.tien(...)`
  - Nhãn trạng thái `Constants.tenTrangThaiDon(...)` có màu: chờ = `cam`, đã xác nhận = `xanh_duong`, hoàn thành = `xanh_chinh`, huỷ = `mau_do`
    (dùng `tv.setBackgroundTintList(ColorStateList.valueOf(mau))`)
  - Bấm 1 dòng → mở `ChiTietDonActivity` kèm `Constants.EXTRA_DON_ID`
- [x] 🔴 Spinner `spTrangThai`: "Tất cả" + 4 trạng thái → gán `trangThaiLoc` → `taiDanhSach()`
- [x] 🔴 Ô tìm kiếm: gõ chữ → `taiDanhSach()` (lọc theo tên khách, SĐT, tên sân – DAO đã hỗ trợ)
- [x] 🟡 `tvLocNgay`: bấm → `DatePickerDialog` → `ngayLoc`; nhấn giữ → bỏ lọc ngày (`ngayLoc = null`)
- [x] 🟢 Thêm nút lọc nhanh "Hôm nay" / "Sắp tới"

### B. Chi tiết đơn – `ui/dondat/ChiTietDonActivity.java`
- [x] 🔴 `hienThi()` hiện đủ các trường:
  - Sân: tên + loại · Ngày giờ: `ngayDbSangVn` + giờ BD–KT
  - Khách: tên + SĐT · Ghi chú (trống thì ghi "Không có")
  - `tvDonGia` = "300.000 đ/giờ × 2 giờ" (`FormatUtils.tien`, `FormatUtils.thoiLuong(don.getSoPhut())`)
  - Tổng tiền · Thời điểm tạo đơn
- [x] 🔴 Màu nhãn trạng thái giống danh sách đơn
- [x] 🔴 Ẩn/hiện nút theo trạng thái hiện tại, dùng `DonDatDAO.coTheChuyen(trangThaiHienTai, ...)`:
  - Chờ xác nhận → hiện **Xác nhận** + **Huỷ**
  - Đã xác nhận → hiện **Hoàn thành** + **Huỷ**
  - Hoàn thành / Đã huỷ → ẩn hết
- [x] 🔴 Nút **Huỷ đơn**: `AlertDialog` "Bạn chắc chắn muốn huỷ đơn #…?" → mới gọi `doiTrangThai(DON_DA_HUY)`
- [x] 🟢 Nút "Gọi khách": `Intent.ACTION_DIAL` với `tel:` + SĐT

### C. Thống kê – `ui/dondat/ThongKeActivity.java`
- [x] 🔴 Hiện `tk.tongDon` ("Tổng 12 đơn") và 4 ô số đơn theo trạng thái
- [x] 🔴 `tvTuNgay` / `tvDenNgay`: bấm → `DatePickerDialog` → `taiThongKe()`, chặn trường hợp từ ngày > đến ngày
- [x] 🔴 "Doanh thu theo sân": duyệt `theoSan`, mỗi sân thêm 1 dòng vào `layoutTheoSan` ("Tên sân – 3 đơn – 900.000 đ"); không có dữ liệu thì ghi "Chưa có dữ liệu"
- [x] 🟡 Nút chọn nhanh: Hôm nay / 7 ngày / Tháng này
- [x] 🟢 Thanh ngang tỉ lệ doanh thu (dùng `ProgressBar` ngang) hoặc thư viện biểu đồ MPAndroidChart

### D. Tích hợp (việc riêng của Người 3)
- [x] 🔴 Tạo repo GitHub, mời 2 bạn, hướng dẫn mỗi người tạo nhánh riêng
- [ ] 🔴 Xem và gộp Pull Request của Người 1 và Người 2 vào `main`
- [ ] 🔴 Quản lý file chung (`DatabaseHelper`, model, `Constants`, `FormatUtils`, `BaseActivity`, `AndroidManifest`, `colors`/`styles`). Ai cần sửa thì nhắn bạn
- [ ] 🔴 Sau mỗi lần gộp: chạy app, đi hết luồng **Trang chủ → Sân → Chi tiết → Đặt sân → Chi tiết đơn → Danh sách đơn → Thống kê**
- [ ] 🟡 Nút quay lại sau khi đặt sân: về Danh sách đơn hoặc Trang chủ cho hợp lý
- [ ] 🟡 Thống nhất giao diện: font, khoảng cách, màu nhãn trạng thái giữa các màn hình

### E. Kiểm thử phần của Người 3
- [x] Lọc "Chờ xác nhận" → ra đúng 2 đơn mẫu
- [x] Xác nhận → Hoàn thành một đơn → nút ẩn đúng, danh sách cập nhật khi quay lại
- [x] Huỷ đơn → doanh thu ở Thống kê **giảm** đúng bằng tiền đơn đó
- [ ] Đơn đã huỷ không còn chặn khung giờ bên màn Đặt sân
- [x] Thống kê 30 ngày với dữ liệu mẫu ban đầu: doanh thu **1.900.000 đ**

---

## 📅 Tiến độ chung gợi ý

| Tuần | Người 1 | Người 2 | Người 3 |
|---|---|---|---|
| 1 | SanAdapter, danh sách sân | Chọn sân, ngày, giờ | DonDatAdapter, danh sách đơn, tạo repo |
| 2 | Thêm/sửa sân, chi tiết, xoá | Tính tiền, kiểm tra hợp lệ, xác nhận | Chi tiết đơn, đổi trạng thái, huỷ |
| 3 | Trang chủ, lọc/tìm kiếm | Lịch đã đặt, dialog tóm tắt | Thống kê, gộp code tuần 1–2 |
| 4 | Sửa lỗi, test | Sửa lỗi, test | Test toàn app, gộp bản cuối, báo cáo |

**Báo cáo cuối:** mỗi người viết phần của mình (mô tả chức năng, ảnh chụp màn hình, đoạn code chính). Người 3 ghép lại thành bản hoàn chỉnh và viết phần CSDL + kiến trúc.
