package com.example.datsanthethao.common;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * FILE CHUNG – hàm tiện ích định dạng tiền, ngày, giờ.
 *
 * Quy ước lưu trong SQLite:
 *  - Ngày:  "yyyy-MM-dd"           (vd 2026-12-01)  -> so sánh chuỗi được
 *  - Giờ:   "HH:mm"                (vd 07:30)       -> so sánh chuỗi được
 *  - Thời điểm tạo: "yyyy-MM-dd HH:mm:ss"
 *  - Tiền:  số nguyên VNĐ (long)
 * Ngày hiển thị cho người dùng: "dd/MM/yyyy".
 */
public final class FormatUtils {

    public static final String DINH_DANG_NGAY_DB = "yyyy-MM-dd";
    public static final String DINH_DANG_NGAY_VN = "dd/MM/yyyy";
    public static final String DINH_DANG_THOI_DIEM = "yyyy-MM-dd HH:mm:ss";

    private FormatUtils() {
    }

    // ===== Tiền =====
    /** 150000 -> "150.000 đ" */
    public static String tien(long soTien) {
        DecimalFormatSymbols kyHieu = new DecimalFormatSymbols(Locale.US);
        kyHieu.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,###", kyHieu);
        return df.format(soTien) + " đ";
    }

    // ===== Ngày =====
    public static String homNay() {
        return dinhDang(new Date(), DINH_DANG_NGAY_DB);
    }

    /** Ngày cách hôm nay soNgay ngày (âm = quá khứ), dạng yyyy-MM-dd. */
    public static String ngayCachHomNay(int soNgay) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, soNgay);
        return dinhDang(c.getTime(), DINH_DANG_NGAY_DB);
    }

    public static String thoiDiemHienTai() {
        return dinhDang(new Date(), DINH_DANG_THOI_DIEM);
    }

    /** Từ DatePicker (tháng bắt đầu từ 0) ra "yyyy-MM-dd". */
    public static String taoNgayDb(int nam, int thang0, int ngay) {
        return String.format(Locale.US, "%04d-%02d-%02d", nam, thang0 + 1, ngay);
    }

    /** "2026-12-01" -> "01/12/2026" */
    public static String ngayDbSangVn(String ngayDb) {
        return doiDinhDang(ngayDb, DINH_DANG_NGAY_DB, DINH_DANG_NGAY_VN);
    }

    /** "01/12/2026" -> "2026-12-01" */
    public static String ngayVnSangDb(String ngayVn) {
        return doiDinhDang(ngayVn, DINH_DANG_NGAY_VN, DINH_DANG_NGAY_DB);
    }

    // ===== Giờ =====
    /** Từ TimePicker ra "HH:mm". */
    public static String taoGio(int gio, int phut) {
        return String.format(Locale.US, "%02d:%02d", gio, phut);
    }

    /** "07:30" -> 450 (phút tính từ 0h). */
    public static int gioSangPhut(String gio) {
        String[] p = gio.split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    /** 450 -> "07:30" */
    public static String phutSangGio(int phut) {
        return taoGio(phut / 60, phut % 60);
    }

    /** Số phút giữa 2 mốc giờ "HH:mm". */
    public static int soPhut(String gioBatDau, String gioKetThuc) {
        return gioSangPhut(gioKetThuc) - gioSangPhut(gioBatDau);
    }

    /** 90 -> "1 giờ 30 phút" */
    public static String thoiLuong(int phut) {
        int g = phut / 60, p = phut % 60;
        if (p == 0) return g + " giờ";
        if (g == 0) return p + " phút";
        return g + " giờ " + p + " phút";
    }

    /** Tổng tiền = giá 1 giờ × số phút / 60. */
    public static long tinhTongTien(long giaMotGio, String gioBatDau, String gioKetThuc) {
        return giaMotGio * soPhut(gioBatDau, gioKetThuc) / 60;
    }

    // ===== nội bộ =====
    private static String dinhDang(Date d, String mau) {
        return new SimpleDateFormat(mau, Locale.US).format(d);
    }

    private static String doiDinhDang(String giaTri, String mauVao, String mauRa) {
        if (giaTri == null) return "";
        try {
            Date d = new SimpleDateFormat(mauVao, Locale.US).parse(giaTri);
            return d == null ? giaTri : dinhDang(d, mauRa);
        } catch (ParseException e) {
            return giaTri;
        }
    }
}
