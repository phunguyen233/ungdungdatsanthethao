package com.example.datsanthethao.common;

/**
 * FILE CHUNG – các hằng số cả nhóm dùng. Do Người 3 (tích hợp) giữ.
 * Muốn thêm/sửa giá trị thì báo cả nhóm trước.
 */
public final class Constants {

    private Constants() {
    }

    // ===== Máy chủ =====
    /** API trên Render (server/ trong repo), dữ liệu nằm ở CSDL Supabase. Không có dấu / ở cuối. */
    public static final String API_URL = "https://datsanthethao-api.onrender.com";

    // Loại sân: không còn viết cứng – lấy từ danh mục sân (DanhMucDAO / bảng danh_muc_san).

    // ===== Trạng thái sân (cột san.trang_thai) =====
    public static final String SAN_HOAT_DONG = "hoat_dong";
    public static final String SAN_BAO_TRI = "bao_tri";
    /** Sân đã "xoá mềm" vì từng có đơn đặt – không hiện trong danh sách nữa. */
    public static final String SAN_NGUNG = "ngung_hoat_dong";

    public static final String[] TRANG_THAI_SAN = {SAN_HOAT_DONG, SAN_BAO_TRI};

    // ===== Trạng thái đơn đặt (cột don_dat.trang_thai) =====
    // Luồng: cho_xac_nhan -> da_xac_nhan -> hoan_thanh
    //        cho_xac_nhan / da_xac_nhan -> da_huy
    public static final String DON_CHO_XAC_NHAN = "cho_xac_nhan";
    public static final String DON_DA_XAC_NHAN = "da_xac_nhan";
    public static final String DON_HOAN_THANH = "hoan_thanh";
    public static final String DON_DA_HUY = "da_huy";
    /** Chủ sân từ chối đơn khách đặt qua app (không giữ chỗ). */
    public static final String DON_TU_CHOI = "tu_choi";

    public static final String[] TRANG_THAI_DON = {
            DON_CHO_XAC_NHAN, DON_DA_XAC_NHAN, DON_HOAN_THANH, DON_DA_HUY, DON_TU_CHOI
    };

    // ===== Cơ sở kinh doanh (cột co_so.trang_thai) =====
    // Cơ sở không cần duyệt: hoạt động ngay, Super Admin chỉ khoá / mở khoá
    public static final String CO_SO_HOAT_DONG = "da_duyet";
    public static final String CO_SO_BI_KHOA = "bi_khoa";

    // Tài khoản chủ sân: Super Admin duyệt 1 lần, sau đó chủ sân tự thêm bao nhiêu cơ sở cũng được
    public static final String CHU_CHO_DUYET = "cho_duyet";
    public static final String CHU_DA_DUYET = "da_duyet";
    public static final String CHU_TU_CHOI = "tu_choi";

    // ===== Quy định đặt sân =====
    /** Giờ mở / đóng cửa MẶC ĐỊNH khi thêm sân mới (mỗi sân có giờ riêng: San.getGioMoCua()). */
    public static final String GIO_MO_CUA = "06:00";
    public static final String GIO_DONG_CUA = "22:00";
    public static final int THOI_LUONG_TOI_THIEU_PHUT = 60;
    /** Giá thuê tối đa 1 giờ (giống máy chủ). */
    public static final int GIA_TOI_DA = 10_000_000;
    /** Giờ đặt phải tròn 30 phút: 07:00, 07:30, ... */
    public static final int BUOC_PHUT = 30;

    // ===== Tài khoản =====
    public static final String VAI_TRO_QUAN_LY = "quan_ly";
    public static final String VAI_TRO_NHAN_VIEN = "nhan_vien";
    /** Khách hàng: tìm và đặt sân ở mọi cơ sở. */
    public static final String VAI_TRO_KHACH = "khach_hang";
    /** Super Admin: quản trị toàn nền tảng. */
    public static final String VAI_TRO_QUAN_TRI = "quan_tri";
    /** Tài khoản quản lý tạo sẵn khi cài app (đăng nhập bằng SĐT hoặc email). */
    public static final String TK_MAC_DINH_SDT = "0123456789";
    public static final String TK_MAC_DINH_EMAIL = "admin@datsan.vn";
    public static final String TK_MAC_DINH_MAT_KHAU = "123456";
    public static final int MAT_KHAU_TOI_THIEU = 6;

    // ===== Key truyền dữ liệu qua Intent =====
    public static final String EXTRA_SAN_ID = "extra_san_id";
    public static final String EXTRA_DON_ID = "extra_don_id";
    /** Mở màn đặt sân để SỬA đơn có id này. */
    public static final String EXTRA_SUA_DON_ID = "extra_sua_don_id";
    /** Chọn sẵn ngày (yyyy-MM-dd) / giờ bắt đầu (HH:mm) / khách khi mở màn đặt sân. */
    public static final String EXTRA_NGAY = "extra_ngay";
    public static final String EXTRA_GIO = "extra_gio";
    public static final String EXTRA_TEN_KHACH = "extra_ten_khach";
    public static final String EXTRA_SDT_KHACH = "extra_sdt_khach";
    /** MainActivity: mở sẵn tab nào (R.id.nav_*). */
    public static final String EXTRA_TAB = "extra_tab";

    // ===== Đổi mã trạng thái sang chữ hiển thị =====
    public static String tenTrangThaiSan(String ma) {
        if (SAN_HOAT_DONG.equals(ma)) return "Đang hoạt động";
        if (SAN_BAO_TRI.equals(ma)) return "Đang bảo trì";
        if (SAN_NGUNG.equals(ma)) return "Ngừng hoạt động";
        return ma;
    }

    public static String tenVaiTro(String ma) {
        if (VAI_TRO_QUAN_LY.equals(ma)) return "Chủ sân";
        if (VAI_TRO_NHAN_VIEN.equals(ma)) return "Nhân viên";
        if (VAI_TRO_KHACH.equals(ma)) return "Khách hàng";
        if (VAI_TRO_QUAN_TRI.equals(ma)) return "Quản trị hệ thống";
        return ma;
    }

    public static String tenTrangThaiDon(String ma) {
        if (DON_CHO_XAC_NHAN.equals(ma)) return "Chờ xác nhận";
        if (DON_DA_XAC_NHAN.equals(ma)) return "Đã xác nhận";
        if (DON_HOAN_THANH.equals(ma)) return "Hoàn thành";
        if (DON_DA_HUY.equals(ma)) return "Đã huỷ";
        if (DON_TU_CHOI.equals(ma)) return "Bị từ chối";
        return ma;
    }

    public static String tenTrangThaiCoSo(String ma) {
        if (CO_SO_BI_KHOA.equals(ma)) return "Bị khoá";
        return "Đang hoạt động";
    }

    public static String tenTrangThaiChu(String ma) {
        if (CHU_DA_DUYET.equals(ma)) return "Đã duyệt";
        if (CHU_TU_CHOI.equals(ma)) return "Bị từ chối";
        return "Chờ duyệt";
    }
}
