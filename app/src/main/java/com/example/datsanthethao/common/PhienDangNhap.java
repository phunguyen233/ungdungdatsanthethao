package com.example.datsanthethao.common;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.datsanthethao.model.TaiKhoan;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Lưu phiên đăng nhập (SharedPreferences) để mở app lần sau không phải đăng nhập lại.
 * Lưu token máy chủ cấp + bản sao thông tin tài khoản, KHÔNG lưu mật khẩu.
 * Máy chủ tự biết tài khoản nào đang gọi nhờ token, các DAO không cần gửi id.
 */
public final class PhienDangNhap {

    private static final String TEN_FILE = "phien_dang_nhap";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_TAI_KHOAN = "tai_khoan";

    private PhienDangNhap() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(TEN_FILE, Context.MODE_PRIVATE);
    }

    /** Gọi sau khi đăng nhập / đăng ký thành công. */
    public static void luu(Context c, String token, TaiKhoan taiKhoan) {
        prefs(c).edit().putString(KEY_TOKEN, token).putString(KEY_TAI_KHOAN, sangJson(taiKhoan)).apply();
    }

    /** Cập nhật bản sao thông tin tài khoản (sau khi sửa họ tên / email). */
    public static void capNhatTaiKhoan(Context c, TaiKhoan taiKhoan) {
        prefs(c).edit().putString(KEY_TAI_KHOAN, sangJson(taiKhoan)).apply();
    }

    public static String layToken(Context c) {
        return prefs(c).getString(KEY_TOKEN, null);
    }

    /** id tài khoản đang đăng nhập; -1 nếu chưa đăng nhập. */
    public static long layId(Context c) {
        TaiKhoan t = layTaiKhoan(c);
        return t == null ? -1 : t.getId();
    }

    public static boolean daDangNhap(Context c) {
        return layToken(c) != null && layTaiKhoan(c) != null;
    }

    /** Tài khoản đang đăng nhập (đọc từ máy, không gọi mạng); null nếu chưa đăng nhập. */
    public static TaiKhoan layTaiKhoan(Context c) {
        String s = prefs(c).getString(KEY_TAI_KHOAN, null);
        if (s == null) return null;
        try {
            return TaiKhoan.tuJson(new JSONObject(s));
        } catch (JSONException e) {
            return null;
        }
    }

    /** Màn chính theo vai trò: khách -> app khách, Super Admin -> app quản trị, còn lại -> app chủ sân. */
    public static Class<?> manChinh(Context c) {
        TaiKhoan t = layTaiKhoan(c);
        if (t != null && t.laKhach()) return com.example.datsanthethao.ui.khachhang.trangchu.KhachMainActivity.class;
        if (t != null && t.laQuanTri()) return com.example.datsanthethao.ui.quantri.trangchu.QuanTriActivity.class;
        return com.example.datsanthethao.ui.chusan.trangchu.MainActivity.class;
    }

    public static void dangXuat(Context c) {
        prefs(c).edit().remove(KEY_TOKEN).remove(KEY_TAI_KHOAN).apply();
    }

    private static String sangJson(TaiKhoan t) {
        try {
            return new JSONObject()
                    .put("id", t.getId())
                    .put("hoTen", t.getHoTen())
                    .put("sdt", t.getSdt())
                    .put("email", t.getEmail())
                    .put("vaiTro", t.getVaiTro())
                    .put("ngayTao", t.getNgayTao())
                    .put("trangThaiChu", t.getTrangThaiChu())
                    .put("lyDoChu", t.getLyDoChu())
                    .toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }
}
