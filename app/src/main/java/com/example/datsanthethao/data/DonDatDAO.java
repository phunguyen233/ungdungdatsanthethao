package com.example.datsanthethao.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.ThongKe;

import java.util.ArrayList;
import java.util.List;

import static com.example.datsanthethao.data.DatabaseHelper.*;

/**
 * NGƯỜI 3 – Đọc, cập nhật trạng thái, huỷ và thống kê đơn đặt.
 * DỮ LIỆU RIÊNG: chỉ lấy đơn của các sân thuộc tài khoản đang đăng nhập (JOIN san, lọc s.tai_khoan_id).
 */
public class DonDatDAO {

    /** Lấy đơn kèm tên + loại sân (JOIN). */
    private static final String SQL_CHON =
            "SELECT d.*, s." + SAN_TEN + " AS ten_san_join, s." + SAN_LOAI + " AS loai_san_join"
                    + " FROM " + TB_DON + " d JOIN " + TB_SAN + " s ON s." + SAN_ID + " = d." + DON_SAN_ID;

    /** Ghép sau FROM để chỉ lấy đơn thuộc sân của tôi (dùng cho các câu đếm / thống kê). */
    private static final String JOIN_CUA_TOI =
            " d JOIN " + TB_SAN + " s ON s." + SAN_ID + " = d." + DON_SAN_ID + " AND s." + SAN_TAI_KHOAN_ID + " = ?";

    private final DatabaseHelper dbHelper;
    private final Context context;

    public DonDatDAO(Context context) {
        this.context = context.getApplicationContext();
        dbHelper = DatabaseHelper.getInstance(context);
    }

    /** id tài khoản đang đăng nhập (dạng chuỗi để làm tham số SQL). */
    private String chuSan() {
        return String.valueOf(PhienDangNhap.layId(context));
    }

    public List<DonDat> layTatCa() {
        return timKiem(null, null, null);
    }

    /**
     * Lọc đơn. Tham số nào null/rỗng thì bỏ qua.
     * @param tuKhoa    tìm theo tên khách, SĐT hoặc tên sân
     * @param trangThai Constants.DON_*
     * @param ngay      yyyy-MM-dd
     * Sắp xếp: ngày đặt mới nhất trước, cùng ngày thì theo giờ.
     */
    public List<DonDat> timKiem(String tuKhoa, String trangThai, String ngay) {
        StringBuilder where = new StringBuilder(" WHERE s." + SAN_TAI_KHOAN_ID + " = ?");
        List<String> args = new ArrayList<>();
        args.add(chuSan());
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            String k = "%" + tuKhoa.trim() + "%";
            where.append(" AND (d.").append(DON_TEN_KHACH).append(" LIKE ? OR d.").append(DON_SDT)
                    .append(" LIKE ? OR s.").append(SAN_TEN).append(" LIKE ?)");
            args.add(k);
            args.add(k);
            args.add(k);
        }
        if (trangThai != null && !trangThai.isEmpty()) {
            where.append(" AND d.").append(DON_TRANG_THAI).append(" = ?");
            args.add(trangThai);
        }
        if (ngay != null && !ngay.isEmpty()) {
            where.append(" AND d.").append(DON_NGAY).append(" = ?");
            args.add(ngay);
        }
        String sql = SQL_CHON + where + " ORDER BY d." + DON_NGAY + " DESC, d." + DON_GIO_BD + " ASC";
        return truyVan(sql, args.toArray(new String[0]));
    }

    public DonDat layTheoId(long id) {
        List<DonDat> ds = truyVan(SQL_CHON + " WHERE d." + DON_ID + " = ? AND s." + SAN_TAI_KHOAN_ID + " = ?",
                new String[]{String.valueOf(id), chuSan()});
        return ds.isEmpty() ? null : ds.get(0);
    }

    /**
     * Có được chuyển trạng thái từ "cu" sang "moi" không?
     * cho_xac_nhan -> da_xac_nhan | da_huy
     * da_xac_nhan  -> hoan_thanh  | da_huy
     * hoan_thanh, da_huy -> không đổi được nữa
     */
    public static boolean coTheChuyen(String cu, String moi) {
        if (Constants.DON_CHO_XAC_NHAN.equals(cu)) {
            return Constants.DON_DA_XAC_NHAN.equals(moi) || Constants.DON_DA_HUY.equals(moi);
        }
        if (Constants.DON_DA_XAC_NHAN.equals(cu)) {
            return Constants.DON_HOAN_THANH.equals(moi) || Constants.DON_DA_HUY.equals(moi);
        }
        return false;
    }

    /** @return false nếu không tìm thấy đơn hoặc chuyển trạng thái không hợp lệ. */
    public boolean capNhatTrangThai(long donId, String trangThaiMoi) {
        DonDat don = layTheoId(donId);
        if (don == null || !coTheChuyen(don.getTrangThai(), trangThaiMoi)) {
            return false;
        }
        ContentValues v = new ContentValues();
        v.put(DON_TRANG_THAI, trangThaiMoi);
        // điều kiện trạng thái cũ để tránh 2 thao tác cùng lúc ghi đè nhau
        return dbHelper.getWritableDatabase().update(TB_DON, v,
                DON_ID + " = ? AND " + DON_TRANG_THAI + " = ?",
                new String[]{String.valueOf(donId), don.getTrangThai()}) > 0;
    }

    public boolean huyDon(long donId) {
        return capNhatTrangThai(donId, Constants.DON_DA_HUY);
    }

    // ===================== THỐNG KÊ =====================

    /** Thống kê số đơn theo trạng thái + doanh thu (đơn không huỷ) trong [tuNgay, denNgay]. */
    public ThongKe thongKe(String tuNgay, String denNgay) {
        ThongKe tk = new ThongKe();
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT d." + DON_TRANG_THAI + ", COUNT(*), SUM(d." + DON_TONG_TIEN + ") FROM " + TB_DON + JOIN_CUA_TOI
                        + " WHERE d." + DON_NGAY + " BETWEEN ? AND ? GROUP BY d." + DON_TRANG_THAI,
                new String[]{chuSan(), tuNgay, denNgay})) {
            while (c.moveToNext()) {
                String tt = c.getString(0);
                int soDon = c.getInt(1);
                long tien = c.getLong(2);
                tk.tongDon += soDon;
                if (Constants.DON_CHO_XAC_NHAN.equals(tt)) tk.soChoXacNhan = soDon;
                else if (Constants.DON_DA_XAC_NHAN.equals(tt)) tk.soDaXacNhan = soDon;
                else if (Constants.DON_HOAN_THANH.equals(tt)) tk.soHoanThanh = soDon;
                else if (Constants.DON_DA_HUY.equals(tt)) tk.soDaHuy = soDon;
                if (!Constants.DON_DA_HUY.equals(tt)) tk.doanhThu += tien;
            }
        }
        return tk;
    }

    /** Số đơn + doanh thu từng sân trong [tuNgay, denNgay], sân doanh thu cao nhất lên đầu. */
    public List<ThongKe.TheoSan> thongKeTheoSan(String tuNgay, String denNgay) {
        List<ThongKe.TheoSan> ds = new ArrayList<>();
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT s." + SAN_ID + ", s." + SAN_TEN + ", COUNT(d." + DON_ID + "), "
                        + "IFNULL(SUM(d." + DON_TONG_TIEN + "), 0)"
                        + " FROM " + TB_DON + JOIN_CUA_TOI
                        + " WHERE d." + DON_NGAY + " BETWEEN ? AND ? AND d." + DON_TRANG_THAI + " != ?"
                        + " GROUP BY s." + SAN_ID + " ORDER BY 4 DESC",
                new String[]{chuSan(), tuNgay, denNgay, Constants.DON_DA_HUY})) {
            while (c.moveToNext()) {
                ThongKe.TheoSan t = new ThongKe.TheoSan();
                t.sanId = c.getLong(0);
                t.tenSan = c.getString(1);
                t.soDon = c.getInt(2);
                t.doanhThu = c.getLong(3);
                ds.add(t);
            }
        }
        return ds;
    }

    /** Số đơn (chưa huỷ) của 1 ngày – dùng cho Trang chủ. */
    public int demDonTrongNgay(String ngay) {
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TB_DON + JOIN_CUA_TOI
                        + " WHERE d." + DON_NGAY + " = ? AND d." + DON_TRANG_THAI + " != ?",
                new String[]{chuSan(), ngay, Constants.DON_DA_HUY})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /** Số đơn đang chờ xác nhận – dùng cho Trang chủ. */
    public int demDonChoXacNhan() {
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TB_DON + JOIN_CUA_TOI + " WHERE d." + DON_TRANG_THAI + " = ?",
                new String[]{chuSan(), Constants.DON_CHO_XAC_NHAN})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    // ===== nội bộ =====
    private List<DonDat> truyVan(String sql, String[] args) {
        List<DonDat> ds = new ArrayList<>();
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(sql, args)) {
            while (c.moveToNext()) {
                ds.add(docDon(c));
            }
        }
        return ds;
    }

    private static DonDat docDon(Cursor c) {
        DonDat d = new DonDat();
        d.setId(c.getLong(c.getColumnIndexOrThrow(DON_ID)));
        d.setSanId(c.getLong(c.getColumnIndexOrThrow(DON_SAN_ID)));
        d.setTenSan(c.getString(c.getColumnIndexOrThrow("ten_san_join")));
        d.setLoaiSan(c.getString(c.getColumnIndexOrThrow("loai_san_join")));
        d.setTenKhach(c.getString(c.getColumnIndexOrThrow(DON_TEN_KHACH)));
        d.setSdtKhach(c.getString(c.getColumnIndexOrThrow(DON_SDT)));
        d.setGhiChu(c.getString(c.getColumnIndexOrThrow(DON_GHI_CHU)));
        d.setNgayDat(c.getString(c.getColumnIndexOrThrow(DON_NGAY)));
        d.setGioBatDau(c.getString(c.getColumnIndexOrThrow(DON_GIO_BD)));
        d.setGioKetThuc(c.getString(c.getColumnIndexOrThrow(DON_GIO_KT)));
        d.setDonGia(c.getLong(c.getColumnIndexOrThrow(DON_DON_GIA)));
        d.setTongTien(c.getLong(c.getColumnIndexOrThrow(DON_TONG_TIEN)));
        d.setTrangThai(c.getString(c.getColumnIndexOrThrow(DON_TRANG_THAI)));
        d.setNgayTao(c.getString(c.getColumnIndexOrThrow(DON_NGAY_TAO)));
        return d;
    }
}
