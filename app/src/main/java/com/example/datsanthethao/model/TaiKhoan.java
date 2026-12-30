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
    private boolean biKhoa;
    // Chủ sân: tài khoản chờ / đã được Super Admin duyệt (Constants.CHU_*), lý do khi bị từ chối
    private String trangThaiChu, lyDoChu;
    // Chỉ có khi Super Admin xem danh sách tài khoản / chủ sân
    private int soCoSo, soDonDat, soSan, soDonHuy, soDonNhan;
    private long viSoDu, viChoGioChoi, viTienHoan, viDaRut, viDangChoRut;
    private java.util.List<CoSo> dsCoSo = new java.util.ArrayList<>();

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
    public boolean isBiKhoa() { return biKhoa; }
    public int getSoCoSo() { return soCoSo; }
    public int getSoDonDat() { return soDonDat; }
    public int getSoSan() { return soSan; }
    public int getSoDonHuy() { return soDonHuy; }
    public int getSoDonNhan() { return soDonNhan; }
    /** Số dư ví (gồm cả phần đang chờ rút). */
    public long getViSoDu() { return viSoDu; }
    public long getViChoGioChoi() { return viChoGioChoi; }
    public long getViTienHoan() { return viTienHoan; }
    public long getViDaRut() { return viDaRut; }
    public long getViDangChoRut() { return viDangChoRut; }
    public java.util.List<CoSo> getDsCoSo() { return dsCoSo; }
    public String getTrangThaiChu() { return trangThaiChu; }
    public String getLyDoChu() { return lyDoChu; }
    /** Chủ sân đã được duyệt: khách thấy được sân. */
    public boolean chuSanDaDuyet() { return com.example.datsanthethao.common.Constants.CHU_DA_DUYET.equals(trangThaiChu); }

    public boolean laKhach() { return com.example.datsanthethao.common.Constants.VAI_TRO_KHACH.equals(vaiTro); }
    public boolean laQuanTri() { return com.example.datsanthethao.common.Constants.VAI_TRO_QUAN_TRI.equals(vaiTro); }
    /** Chủ sân (vai trò cũ "quan_ly" / "nhan_vien"). */
    public boolean laChuSan() { return !laKhach() && !laQuanTri(); }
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
        t.biKhoa = o.optBoolean("biKhoa");
        t.soCoSo = o.optInt("soCoSo");
        t.soDonDat = o.optInt("soDonDat");
        t.soSan = o.optInt("soSan");
        t.soDonHuy = o.optInt("soDonHuy");
        t.soDonNhan = o.optInt("soDonNhan");
        JSONObject vi = o.optJSONObject("vi");
        if (vi != null) {
            t.viSoDu = vi.optLong("soDu");
            t.viChoGioChoi = vi.optLong("choGioChoi");
            t.viTienHoan = vi.optLong("tienHoan");
            t.viDaRut = vi.optLong("daRut");
            t.viDangChoRut = vi.optLong("dangChoRut");
        }
        t.trangThaiChu = chuoi(o, "trangThaiChu");
        t.lyDoChu = chuoi(o, "lyDoChu");
        org.json.JSONArray mang = o.optJSONArray("dsCoSo");
        if (mang != null) for (int i = 0; i < mang.length(); i++) t.dsCoSo.add(CoSo.tuJson(mang.optJSONObject(i)));
        return t;
    }

    private static String chuoi(JSONObject o, String k) {
        return o.isNull(k) ? null : o.optString(k);
    }
}
