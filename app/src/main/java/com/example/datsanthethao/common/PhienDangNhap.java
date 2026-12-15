package com.example.datsanthethao.common;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.datsanthethao.data.TaiKhoanDAO;
import com.example.datsanthethao.model.TaiKhoan;

/**
 * Lưu tài khoản đang đăng nhập (SharedPreferences) để mở app lần sau không phải đăng nhập lại.
 * Chỉ lưu id tài khoản, KHÔNG lưu mật khẩu.
 */
public final class PhienDangNhap {

    private static final String TEN_FILE = "phien_dang_nhap";
    private static final String KEY_ID = "tai_khoan_id";

    private PhienDangNhap() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(TEN_FILE, Context.MODE_PRIVATE);
    }

    public static void luu(Context c, long taiKhoanId) {
        prefs(c).edit().putLong(KEY_ID, taiKhoanId).apply();
    }

    /** id tài khoản đang đăng nhập (không truy vấn DB); -1 nếu chưa đăng nhập. Các DAO dùng để lọc dữ liệu. */
    public static long layId(Context c) {
        return prefs(c).getLong(KEY_ID, -1);
    }

    public static boolean daDangNhap(Context c) {
        return layTaiKhoan(c) != null;
    }

    /** Tài khoản đang đăng nhập; null nếu chưa đăng nhập hoặc tài khoản không còn trong DB. */
    public static TaiKhoan layTaiKhoan(Context c) {
        long id = prefs(c).getLong(KEY_ID, -1);
        return id == -1 ? null : new TaiKhoanDAO(c).layTheoId(id);
    }

    public static void dangXuat(Context c) {
        prefs(c).edit().remove(KEY_ID).apply();
    }
}
