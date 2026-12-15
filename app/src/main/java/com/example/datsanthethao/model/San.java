package com.example.datsanthethao.model;

import org.json.JSONException;
import org.json.JSONObject;

/** Một sân thể thao – ánh xạ bảng "san". */
public class San {
    private long id;
    private String tenSan;
    private String loaiSan;
    private long giaThue;        // VNĐ / 1 giờ
    private String diaChi;
    private String moTa;
    private String trangThai;    // Constants.SAN_*
    private String ngayTao;

    public San() {
    }

    public San(String tenSan, String loaiSan, long giaThue, String diaChi, String moTa, String trangThai) {
        this.tenSan = tenSan;
        this.loaiSan = loaiSan;
        this.giaThue = giaThue;
        this.diaChi = diaChi;
        this.moTa = moTa;
        this.trangThai = trangThai;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTenSan() { return tenSan; }
    public void setTenSan(String tenSan) { this.tenSan = tenSan; }

    public String getLoaiSan() { return loaiSan; }
    public void setLoaiSan(String loaiSan) { this.loaiSan = loaiSan; }

    public long getGiaThue() { return giaThue; }
    public void setGiaThue(long giaThue) { this.giaThue = giaThue; }

    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String diaChi) { this.diaChi = diaChi; }

    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }

    public String getNgayTao() { return ngayTao; }
    public void setNgayTao(String ngayTao) { this.ngayTao = ngayTao; }

    /** Spinner dùng toString() để hiện tên sân. */
    @Override
    public String toString() {
        return tenSan + " (" + loaiSan + ")";
    }

    /** Đọc từ JSON máy chủ trả về. */
    public static San tuJson(JSONObject o) {
        San s = new San();
        s.id = o.optLong("id");
        s.tenSan = chuoi(o, "tenSan");
        s.loaiSan = chuoi(o, "loaiSan");
        s.giaThue = o.optLong("giaThue");
        s.diaChi = chuoi(o, "diaChi");
        s.moTa = chuoi(o, "moTa");
        s.trangThai = chuoi(o, "trangThai");
        s.ngayTao = chuoi(o, "ngayTao");
        return s;
    }

    /** JSON gửi lên máy chủ khi thêm / sửa sân. */
    public JSONObject sangJson() throws JSONException {
        return new JSONObject()
                .put("tenSan", tenSan)
                .put("loaiSan", loaiSan)
                .put("giaThue", giaThue)
                .put("diaChi", diaChi == null ? "" : diaChi)
                .put("moTa", moTa == null ? "" : moTa)
                .put("trangThai", trangThai == null ? "hoat_dong" : trangThai);
    }

    private static String chuoi(JSONObject o, String k) {
        return o.isNull(k) ? null : o.optString(k);
    }
}
