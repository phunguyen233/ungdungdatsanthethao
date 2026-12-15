package com.example.datsanthethao.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.model.DonDat;

import java.util.ArrayList;
import java.util.List;

import static com.example.datsanthethao.data.DatabaseHelper.*;

/**
 * NGƯỜI 2 – Tạo đơn đặt sân và kiểm tra trùng lịch.
 * (Đọc/sửa/thống kê đơn là việc của Người 3, nằm ở DonDatDAO.)
 */
public class DatSanDAO {

    private final DatabaseHelper dbHelper;
    private final Context context;

    public DatSanDAO(Context context) {
        this.context = context.getApplicationContext();
        dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Có bị TRÙNG lịch không?
     * Hai khoảng [bd1, kt1) và [bd2, kt2) chồng nhau khi bd1 < kt2 VÀ kt1 > bd2.
     * Đơn đã huỷ không chiếm chỗ. Giờ dạng "HH:mm" nên so sánh chuỗi là đúng.
     *
     * @return true nếu đã có đơn khác chiếm (một phần) khung giờ này.
     */
    public boolean kiemTraTrungLich(long sanId, String ngay, String gioBatDau, String gioKetThuc) {
        return kiemTraTrungLich(dbHelper.getReadableDatabase(), sanId, ngay, gioBatDau, gioKetThuc);
    }

    /** Các đơn (chưa huỷ) của 1 sân trong 1 ngày – để hiện "khung giờ đã có người đặt". */
    public List<DonDat> layLichDaDat(long sanId, String ngay) {
        List<DonDat> ds = new ArrayList<>();
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT " + DON_GIO_BD + ", " + DON_GIO_KT + " FROM " + TB_DON
                        + " WHERE " + DON_SAN_ID + " = ? AND " + DON_NGAY + " = ? AND " + DON_TRANG_THAI + " != ?"
                        + " ORDER BY " + DON_GIO_BD,
                new String[]{String.valueOf(sanId), ngay, Constants.DON_DA_HUY})) {
            while (c.moveToNext()) {
                DonDat d = new DonDat();
                d.setGioBatDau(c.getString(0));
                d.setGioKetThuc(c.getString(1));
                ds.add(d);
            }
        }
        return ds;
    }

    /**
     * Lưu đơn mới. Kiểm tra trùng lịch lại 1 lần nữa trong transaction cho chắc.
     * Tự tính tong_tien từ don_gia, đặt trạng thái "chờ xác nhận".
     *
     * @return id đơn mới; -1 nếu trùng lịch, sân không thuộc tài khoản đang đăng nhập, hoặc lỗi.
     */
    public long taoDon(DonDat don) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            // DỮ LIỆU RIÊNG: chỉ được tạo đơn cho sân của mình
            try (Cursor c = db.rawQuery("SELECT 1 FROM " + TB_SAN + " WHERE " + SAN_ID + " = ? AND "
                    + SAN_TAI_KHOAN_ID + " = ?", new String[]{String.valueOf(don.getSanId()),
                    String.valueOf(PhienDangNhap.layId(context))})) {
                if (!c.moveToFirst()) return -1;
            }
            if (kiemTraTrungLich(db, don.getSanId(), don.getNgayDat(), don.getGioBatDau(), don.getGioKetThuc())) {
                return -1;
            }
            don.setTongTien(FormatUtils.tinhTongTien(don.getDonGia(), don.getGioBatDau(), don.getGioKetThuc()));
            don.setTrangThai(Constants.DON_CHO_XAC_NHAN);
            don.setNgayTao(FormatUtils.thoiDiemHienTai());

            ContentValues v = new ContentValues();
            v.put(DON_SAN_ID, don.getSanId());
            v.put(DON_TEN_KHACH, don.getTenKhach());
            v.put(DON_SDT, don.getSdtKhach());
            v.put(DON_GHI_CHU, don.getGhiChu());
            v.put(DON_NGAY, don.getNgayDat());
            v.put(DON_GIO_BD, don.getGioBatDau());
            v.put(DON_GIO_KT, don.getGioKetThuc());
            v.put(DON_DON_GIA, don.getDonGia());
            v.put(DON_TONG_TIEN, don.getTongTien());
            v.put(DON_TRANG_THAI, don.getTrangThai());
            v.put(DON_NGAY_TAO, don.getNgayTao());
            long id = db.insert(TB_DON, null, v);
            if (id != -1) {
                don.setId(id);
                db.setTransactionSuccessful();
            }
            return id;
        } finally {
            db.endTransaction();
        }
    }

    private static boolean kiemTraTrungLich(SQLiteDatabase db, long sanId, String ngay,
                                            String gioBatDau, String gioKetThuc) {
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + TB_DON
                        + " WHERE " + DON_SAN_ID + " = ? AND " + DON_NGAY + " = ?"
                        + " AND " + DON_TRANG_THAI + " != ?"
                        + " AND " + DON_GIO_BD + " < ? AND " + DON_GIO_KT + " > ?",
                new String[]{String.valueOf(sanId), ngay, Constants.DON_DA_HUY, gioKetThuc, gioBatDau})) {
            return c.moveToFirst() && c.getInt(0) > 0;
        }
    }
}
