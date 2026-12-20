package com.example.datsanthethao.model;

import org.json.JSONException;
import org.json.JSONObject;

/** Một sân thể thao – ánh xạ bảng "san". */
public class San {
    private long id;
    private String tenSan;
    private String loaiSan;      // tên danh mục (máy chủ tự đồng bộ khi đổi tên danh mục)
    private long danhMucId;      // 0 = chưa gắn danh mục
    private long coSoId;         // cơ sở kinh doanh chứa sân
    private String tenCoSo, diaChiCoSo, sdtCoSo;   // khách xem
    private Double khoangCach;                     // khách xem: km tới cơ sở (null = không rõ)
    private int phanTramCoc = 30;                  // khách xem: % cọc của cơ sở
    private boolean nhanChuyenKhoan;               // khách xem: chủ sân nhận chuyển khoản (thu cọc qua app)
    private long giaThue;        // VNĐ / 1 giờ
    private String diaChi;
    private String moTa;
    private String trangThai;    // Constants.SAN_*
    private String ngayTao;
    // Giờ mở cửa riêng của sân + giá giờ vàng (giaGioVang null = không có)
    private String gioMoCua = "06:00";
    private String gioDongCua = "22:00";
    private Long giaGioVang;
    private String gioVangTu = "17:00";
    private String gioVangDen = "22:00";
    private boolean vangCuoiTuan = true;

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
    public long getDanhMucId() { return danhMucId; }
    public long getCoSoId() { return coSoId; }
    public void setCoSoId(long coSoId) { this.coSoId = coSoId; }
    public String getTenCoSo() { return tenCoSo; }
    public String getDiaChiCoSo() { return diaChiCoSo; }
    public String getSdtCoSo() { return sdtCoSo; }
    public Double getKhoangCach() { return khoangCach; }
    public int getPhanTramCoc() { return phanTramCoc; }
    public boolean isNhanChuyenKhoan() { return nhanChuyenKhoan; }
    /** Tiền cọc của 1 đơn (giống máy chủ: % tổng tiền, làm tròn lên nghìn); 0 nếu chủ sân chưa nhận chuyển khoản. */
    public long tinhCoc(long tongTien) {
        if (!nhanChuyenKhoan || phanTramCoc <= 0) return 0;
        return Math.min(tongTien, (long) Math.ceil(tongTien * phanTramCoc / 100.0 / 1000) * 1000);
    }
    public void setDanhMucId(long danhMucId) { this.danhMucId = danhMucId; }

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

    public String getGioMoCua() { return gioMoCua; }
    public void setGioMoCua(String v) { gioMoCua = v; }
    public String getGioDongCua() { return gioDongCua; }
    public void setGioDongCua(String v) { gioDongCua = v; }
    public Long getGiaGioVang() { return giaGioVang; }
    public void setGiaGioVang(Long v) { giaGioVang = v; }
    public String getGioVangTu() { return gioVangTu; }
    public void setGioVangTu(String v) { gioVangTu = v; }
    public String getGioVangDen() { return gioVangDen; }
    public void setGioVangDen(String v) { gioVangDen = v; }
    public boolean isVangCuoiTuan() { return vangCuoiTuan; }
    public void setVangCuoiTuan(boolean v) { vangCuoiTuan = v; }

    public boolean coGioVang() { return giaGioVang != null; }

    /** "Giờ vàng 17:00–22:00 · cả ngày T7, CN" */
    public String moTaGioVang() {
        if (!coGioVang()) return "Không có";
        return gioVangTu + "–" + gioVangDen + (vangCuoiTuan ? " · cả ngày T7, CN" : "");
    }

    /** Số phút giờ vàng trong [gioBd, gioKt) của ngày (yyyy-MM-dd). */
    public int phutGioVang(String ngay, String gioBd, String gioKt) {
        if (!coGioVang()) return 0;
        int a = com.example.datsanthethao.common.FormatUtils.gioSangPhut(gioBd);
        int b = com.example.datsanthethao.common.FormatUtils.gioSangPhut(gioKt);
        if (vangCuoiTuan && ngay != null) {
            int thu = com.example.datsanthethao.common.UiUtils.ngayDbSangLich(ngay).get(java.util.Calendar.DAY_OF_WEEK);
            if (thu == java.util.Calendar.SATURDAY || thu == java.util.Calendar.SUNDAY) return b - a;
        }
        int tu = com.example.datsanthethao.common.FormatUtils.gioSangPhut(gioVangTu);
        int den = com.example.datsanthethao.common.FormatUtils.gioSangPhut(gioVangDen);
        return Math.max(0, Math.min(b, den) - Math.max(a, tu));
    }

    /** Tiền thuê – công thức y hệt máy chủ (tinhTien trong server/src/app.js). */
    public long tinhTien(String ngay, String gioBd, String gioKt) {
        int tong = com.example.datsanthethao.common.FormatUtils.soPhut(gioBd, gioKt);
        int vang = phutGioVang(ngay, gioBd, gioKt);
        long gv = giaGioVang == null ? 0 : giaGioVang;
        return (giaThue * (tong - vang) + gv * vang) / 60;
    }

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
        s.danhMucId = o.optLong("danhMucId", 0);
        s.coSoId = o.isNull("coSoId") ? 0 : o.optLong("coSoId", 0);
        s.tenCoSo = chuoi(o, "tenCoSo");
        s.diaChiCoSo = chuoi(o, "diaChiCoSo");
        s.sdtCoSo = chuoi(o, "sdtCoSo");
        s.khoangCach = CoSo.so(o, "khoangCach");
        s.phanTramCoc = o.has("phanTramCoc") ? o.optInt("phanTramCoc", 30) : 30;
        s.nhanChuyenKhoan = o.optBoolean("nhanChuyenKhoan");
        s.giaThue = o.optLong("giaThue");
        s.diaChi = chuoi(o, "diaChi");
        s.moTa = chuoi(o, "moTa");
        s.trangThai = chuoi(o, "trangThai");
        s.ngayTao = chuoi(o, "ngayTao");
        if (o.has("gioMoCua")) s.gioMoCua = o.optString("gioMoCua", "06:00");
        if (o.has("gioDongCua")) s.gioDongCua = o.optString("gioDongCua", "22:00");
        s.giaGioVang = o.isNull("giaGioVang") || !o.has("giaGioVang") ? null : o.optLong("giaGioVang");
        if (o.has("gioVangTu")) s.gioVangTu = o.optString("gioVangTu", "17:00");
        if (o.has("gioVangDen")) s.gioVangDen = o.optString("gioVangDen", "22:00");
        s.vangCuoiTuan = o.optBoolean("vangCuoiTuan", true);
        return s;
    }

    /** JSON gửi lên máy chủ khi thêm / sửa sân. */
    public JSONObject sangJson() throws JSONException {
        return new JSONObject()
                .put("tenSan", tenSan)
                .put("loaiSan", loaiSan)
                .put("danhMucId", danhMucId > 0 ? danhMucId : JSONObject.NULL)
                .put("coSoId", coSoId > 0 ? coSoId : JSONObject.NULL)
                .put("giaThue", giaThue)
                .put("diaChi", diaChi == null ? "" : diaChi)
                .put("moTa", moTa == null ? "" : moTa)
                .put("trangThai", trangThai == null ? "hoat_dong" : trangThai)
                .put("gioMoCua", gioMoCua)
                .put("gioDongCua", gioDongCua)
                .put("giaGioVang", giaGioVang == null ? JSONObject.NULL : giaGioVang)
                .put("gioVangTu", gioVangTu)
                .put("gioVangDen", gioVangDen)
                .put("vangCuoiTuan", vangCuoiTuan);
    }

    private static String chuoi(JSONObject o, String k) {
        return o.isNull(k) ? null : o.optString(k);
    }
}
