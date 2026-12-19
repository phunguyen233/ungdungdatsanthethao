package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.TaiKhoan;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Đăng ký, đăng nhập, đổi mật khẩu, cập nhật thông tin tài khoản (gọi API).
 * Mật khẩu được máy chủ băm (bcrypt), app không lưu mật khẩu.
 * Có gọi mạng => chỉ gọi trong ChayNen.chay(...).
 */
public class TaiKhoanDAO {

    // Kết quả đăng ký / cập nhật
    public static final int DK_THANH_CONG = 0;
    public static final int DK_TRUNG_SDT = 1;
    public static final int DK_TRUNG_EMAIL = 2;
    public static final int DK_LOI = 3;

    private final Context context;
    private final ApiClient api;

    public TaiKhoanDAO(Context context) {
        this.context = context.getApplicationContext();
        api = new ApiClient(context);
    }

    /**
     * Đăng nhập bằng SĐT hoặc email. Thành công thì tự lưu phiên đăng nhập.
     * @return tài khoản nếu đúng, null nếu sai tài khoản hoặc mật khẩu.
     */
    public TaiKhoan dangNhap(String sdtHoacEmail, String matKhau) throws ApiException {
        try {
            JSONObject kq = api.post("/auth/dang-nhap", new JSONObject()
                    .put("taiKhoan", sdtHoacEmail.trim()).put("matKhau", matKhau));
            return luuPhien(kq);
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        } catch (ApiException e) {
            if (e.status == 401) return null;
            throw e;
        }
    }

    /**
     * Đăng ký khách hàng (tenCoSo == null) hoặc chủ sân (kèm cơ sở, chờ Super Admin duyệt).
     * Thành công thì tự đăng nhập. @return DK_*
     */
    public int dangKy(String hoTen, String sdt, String email, String matKhau,
                      String tenCoSo, String diaChiCoSo) throws ApiException {
        try {
            JSONObject body = new JSONObject()
                    .put("hoTen", hoTen).put("sdt", sdt).put("email", email).put("matKhau", matKhau);
            if (tenCoSo != null) {
                body.put("loaiTaiKhoan", "chu_san").put("tenCoSo", tenCoSo).put("diaChiCoSo", diaChiCoSo);
            }
            JSONObject kq = api.post("/auth/dang-ky", body);
            luuPhien(kq);
            return DK_THANH_CONG;
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        } catch (ApiException e) {
            if ("trung_sdt".equals(e.loi)) return DK_TRUNG_SDT;
            if ("trung_email".equals(e.loi)) return DK_TRUNG_EMAIL;
            if (e.status == 400) return DK_LOI;
            throw e;
        }
    }

    /** Tài khoản đang đăng nhập (lấy mới từ máy chủ). */
    public TaiKhoan layToi() throws ApiException {
        TaiKhoan t = TaiKhoan.tuJson(api.get("/toi"));
        PhienDangNhap.capNhatTaiKhoan(context, t);
        return t;
    }

    /** Đổi mật khẩu của tài khoản đang đăng nhập. @return false nếu mật khẩu cũ sai. */
    public boolean doiMatKhau(String matKhauCu, String matKhauMoi) throws ApiException {
        try {
            api.put("/toi/mat-khau", new JSONObject().put("matKhauCu", matKhauCu).put("matKhauMoi", matKhauMoi));
            return true;
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        } catch (ApiException e) {
            if (e.status == 400) return false;
            throw e;
        }
    }

    /** Quên mật khẩu bước 1: máy chủ gửi mã 6 số về email (luôn báo ok dù email không có tài khoản). */
    public void guiMaQuenMatKhau(String email) throws ApiException {
        try {
            api.post("/auth/quen-mat-khau", new JSONObject().put("email", email.trim()));
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        }
    }

    /** Quên mật khẩu bước 2: email + mã 6 số + mật khẩu mới. Mã sai/hết hạn -> ApiException "ma_sai_hoac_het_han". */
    public void datLaiMatKhau(String email, String ma, String matKhauMoi) throws ApiException {
        try {
            api.post("/auth/dat-lai-mat-khau", new JSONObject()
                    .put("email", email.trim()).put("ma", ma.trim()).put("matKhauMoi", matKhauMoi));
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        }
    }

    /** Sửa họ tên + email của tài khoản đang đăng nhập. @return DK_THANH_CONG, DK_TRUNG_EMAIL hoặc DK_LOI */
    public int capNhatThongTin(String hoTen, String email) throws ApiException {
        try {
            TaiKhoan t = TaiKhoan.tuJson(api.put("/toi", new JSONObject().put("hoTen", hoTen).put("email", email)));
            PhienDangNhap.capNhatTaiKhoan(context, t);
            return DK_THANH_CONG;
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        } catch (ApiException e) {
            if (e.status == 409) return DK_TRUNG_EMAIL;
            if (e.status == 400 || e.status == 404) return DK_LOI;
            throw e;
        }
    }

    private TaiKhoan luuPhien(JSONObject kq) {
        TaiKhoan t = TaiKhoan.tuJson(kq.optJSONObject("taiKhoan"));
        PhienDangNhap.luu(context, kq.optString("token"), t);
        return t;
    }
}
