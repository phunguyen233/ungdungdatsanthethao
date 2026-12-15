package com.example.datsanthethao.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;

import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.MatKhauUtils;
import com.example.datsanthethao.model.TaiKhoan;

import static com.example.datsanthethao.data.DatabaseHelper.*;

/** Đăng ký, đăng nhập, đổi mật khẩu, cập nhật thông tin tài khoản. */
public class TaiKhoanDAO {

    // Kết quả đăng ký
    public static final int DK_THANH_CONG = 0;
    public static final int DK_TRUNG_SDT = 1;
    public static final int DK_TRUNG_EMAIL = 2;
    public static final int DK_LOI = 3;

    private final DatabaseHelper dbHelper;

    public TaiKhoanDAO(Context context) {
        dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Đăng nhập bằng SĐT hoặc email.
     * @return tài khoản nếu đúng, null nếu sai tài khoản hoặc mật khẩu.
     */
    public TaiKhoan dangNhap(String sdtHoacEmail, String matKhau) {
        String k = sdtHoacEmail.trim();
        try (Cursor c = dbHelper.getReadableDatabase().query(TB_TAI_KHOAN, null,
                TK_SDT + " = ? OR " + TK_EMAIL + " = ?", new String[]{k, k},
                null, null, null, "1")) {
            if (!c.moveToFirst()) return null;
            String muoi = c.getString(c.getColumnIndexOrThrow(TK_MUOI));
            String bam = c.getString(c.getColumnIndexOrThrow(TK_MAT_KHAU));
            return MatKhauUtils.khop(matKhau, muoi, bam) ? docTaiKhoan(c) : null;
        }
    }

    /** Mỗi tài khoản đăng ký là 1 chủ sân, bắt đầu với dữ liệu trống. @return DK_* */
    public int dangKy(String hoTen, String sdt, String email, String matKhau) {
        if (tonTai(TK_SDT, sdt)) return DK_TRUNG_SDT;
        if (tonTai(TK_EMAIL, email)) return DK_TRUNG_EMAIL;
        String muoi = MatKhauUtils.taoMuoi();
        ContentValues v = new ContentValues();
        v.put(TK_HO_TEN, hoTen);
        v.put(TK_SDT, sdt);
        v.put(TK_EMAIL, email);
        v.put(TK_MAT_KHAU, MatKhauUtils.bam(matKhau, muoi));
        v.put(TK_MUOI, muoi);
        v.put(TK_VAI_TRO, Constants.VAI_TRO_QUAN_LY);
        v.put(TK_NGAY_TAO, FormatUtils.thoiDiemHienTai());
        return dbHelper.getWritableDatabase().insert(TB_TAI_KHOAN, null, v) == -1 ? DK_LOI : DK_THANH_CONG;
    }

    public TaiKhoan layTheoId(long id) {
        try (Cursor c = dbHelper.getReadableDatabase().query(TB_TAI_KHOAN, null,
                TK_ID + " = ?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? docTaiKhoan(c) : null;
        }
    }

    /** @return false nếu mật khẩu cũ sai. */
    public boolean doiMatKhau(long id, String matKhauCu, String matKhauMoi) {
        try (Cursor c = dbHelper.getReadableDatabase().query(TB_TAI_KHOAN,
                new String[]{TK_MUOI, TK_MAT_KHAU}, TK_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (!c.moveToFirst() || !MatKhauUtils.khop(matKhauCu, c.getString(0), c.getString(1))) {
                return false;
            }
        }
        return datMatKhau(TK_ID + " = ?", new String[]{String.valueOf(id)}, matKhauMoi);
    }

    /**
     * Quên mật khẩu: xác minh bằng cặp SĐT + email đã đăng ký rồi đặt mật khẩu mới.
     * @return false nếu không có tài khoản nào khớp cả SĐT và email.
     */
    public boolean datLaiMatKhau(String sdt, String email, String matKhauMoi) {
        return datMatKhau(TK_SDT + " = ? AND " + TK_EMAIL + " = ?",
                new String[]{sdt.trim(), email.trim()}, matKhauMoi);
    }

    /** @return DK_THANH_CONG, DK_TRUNG_EMAIL hoặc DK_LOI */
    public int capNhatThongTin(long id, String hoTen, String email) {
        try (Cursor c = dbHelper.getReadableDatabase().query(TB_TAI_KHOAN, new String[]{TK_ID},
                TK_EMAIL + " = ? AND " + TK_ID + " != ?", new String[]{email, String.valueOf(id)},
                null, null, null)) {
            if (c.moveToFirst()) return DK_TRUNG_EMAIL;
        }
        ContentValues v = new ContentValues();
        v.put(TK_HO_TEN, hoTen);
        v.put(TK_EMAIL, email);
        try {
            return dbHelper.getWritableDatabase().update(TB_TAI_KHOAN, v,
                    TK_ID + " = ?", new String[]{String.valueOf(id)}) > 0 ? DK_THANH_CONG : DK_LOI;
        } catch (SQLiteConstraintException e) {
            return DK_TRUNG_EMAIL;
        }
    }

    // ===== nội bộ =====
    private boolean datMatKhau(String where, String[] args, String matKhauMoi) {
        String muoi = MatKhauUtils.taoMuoi();
        ContentValues v = new ContentValues();
        v.put(TK_MUOI, muoi);
        v.put(TK_MAT_KHAU, MatKhauUtils.bam(matKhauMoi, muoi));
        return dbHelper.getWritableDatabase().update(TB_TAI_KHOAN, v, where, args) > 0;
    }

    private boolean tonTai(String cot, String giaTri) {
        try (Cursor c = dbHelper.getReadableDatabase().query(TB_TAI_KHOAN, new String[]{TK_ID},
                cot + " = ?", new String[]{giaTri}, null, null, null, "1")) {
            return c.moveToFirst();
        }
    }

    private static TaiKhoan docTaiKhoan(Cursor c) {
        TaiKhoan t = new TaiKhoan();
        t.setId(c.getLong(c.getColumnIndexOrThrow(TK_ID)));
        t.setHoTen(c.getString(c.getColumnIndexOrThrow(TK_HO_TEN)));
        t.setSdt(c.getString(c.getColumnIndexOrThrow(TK_SDT)));
        t.setEmail(c.getString(c.getColumnIndexOrThrow(TK_EMAIL)));
        t.setVaiTro(c.getString(c.getColumnIndexOrThrow(TK_VAI_TRO)));
        t.setNgayTao(c.getString(c.getColumnIndexOrThrow(TK_NGAY_TAO)));
        return t;
    }
}
