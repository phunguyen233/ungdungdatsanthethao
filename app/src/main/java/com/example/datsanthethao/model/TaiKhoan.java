package com.example.datsanthethao.model;

import org.json.JSONException;
import org.json.JSONObject;

/** Tài khoản nhân viên / quản lý – ánh xạ bảng "tai_khoan". Không chứa mật khẩu. */
public class TaiKhoan {
    private long id;
    private String hoTen;
    private String sdt;
    private String email;
    private String vaiTro;     // Constants.VAI_TRO_*
    private String ngayTao;    // yyyy-MM-dd HH:mm:ss

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }

    public String getSdt() { return sdt; }
    public void setSdt(String sdt) { this.sdt = sdt; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getVaiTro() { return vaiTro; }
    public void setVaiTro(String vaiTro) { this.vaiTro = vaiTro; }

    public String getNgayTao() { return ngayTao; }
    public void setNgayTao(String ngayTao) { this.ngayTao = ngayTao; }

    /** Đọc từ JSON máy chủ trả về. */
    public static TaiKhoan tuJson(JSONObject o) {
        TaiKhoan t = new TaiKhoan();
        t.id = o.optLong("id");
        t.hoTen = chuoi(o, "hoTen");
        t.sdt = chuoi(o, "sdt");
        t.email = chuoi(o, "email");
        t.vaiTro = chuoi(o, "vaiTro");
        t.ngayTao = chuoi(o, "ngayTao");
        return t;
    }

    private static String chuoi(JSONObject o, String k) {
        return o.isNull(k) ? null : o.optString(k);
    }
}
