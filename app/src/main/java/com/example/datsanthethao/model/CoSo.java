package com.example.datsanthethao.model;

import org.json.JSONException;
import org.json.JSONObject;

/** Cơ sở kinh doanh sân – ánh xạ bảng "co_so". Một chủ sân có 1 hoặc nhiều cơ sở, mỗi sân thuộc 1 cơ sở. */
public class CoSo {
    private long id;
    private String ten, diaChi, sdt, moTa;
    private String trangThai;   // Constants.CO_SO_*
    private boolean tamNgung;
    private String lyDo;        // lý do từ chối / khoá
    private int soSan;
    private long giaTu;         // khách xem: giá thấp nhất
    private Double viDo, kinhDo; // vị trí đã ghim (null = chưa ghim)
    private Double khoangCach;   // khách xem: km tới vị trí khách (null = không rõ)
    private int phanTramCoc = 30; // % cọc khi khách đặt qua app (0 = trả tại sân)
    // Trạng thái duyệt tài khoản chủ sân (chỉ có ở "Cơ sở của tôi"): cho_duyet / da_duyet / tu_choi
    private String trangThaiChu, lyDoChu;
    private String ngayTao;
    // Super Admin xem: thông tin chủ sân
    private long chuId;
    private String tenChu, sdtChu, emailChu;

    public long getId() { return id; }
    public String getTen() { return ten; }
    public void setTen(String ten) { this.ten = ten; }
    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String diaChi) { this.diaChi = diaChi; }
    public String getSdt() { return sdt; }
    public void setSdt(String sdt) { this.sdt = sdt; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public String getTrangThai() { return trangThai; }
    public boolean isTamNgung() { return tamNgung; }
    public String getLyDo() { return lyDo; }
    public int getSoSan() { return soSan; }
    public long getGiaTu() { return giaTu; }
    public Double getViDo() { return viDo; }
    public Double getKinhDo() { return kinhDo; }
    public boolean coViTri() { return viDo != null && kinhDo != null; }
    public void datViTri(Double viDo, Double kinhDo) {
        this.viDo = viDo;
        this.kinhDo = kinhDo;
    }
    public Double getKhoangCach() { return khoangCach; }
    public int getPhanTramCoc() { return phanTramCoc; }
    public String getTrangThaiChu() { return trangThaiChu; }
    public String getLyDoChu() { return lyDoChu; }
    /** Chủ sân chưa được duyệt (chờ duyệt / bị từ chối): khách chưa thấy cơ sở này. */
    public boolean chuChuaDuyet() {
        return trangThaiChu != null && !com.example.datsanthethao.common.Constants.CHU_DA_DUYET.equals(trangThaiChu);
    }
    public void setPhanTramCoc(int p) { phanTramCoc = p; }
    public String getNgayTao() { return ngayTao; }
    public long getChuId() { return chuId; }
    public String getTenChu() { return tenChu; }
    public String getSdtChu() { return sdtChu; }
    public String getEmailChu() { return emailChu; }

    /** Khách đang thấy được sân của cơ sở này. */
    public boolean dangMoChoKhach() {
        return com.example.datsanthethao.common.Constants.CO_SO_HOAT_DONG.equals(trangThai) && !tamNgung;
    }

    public static CoSo tuJson(JSONObject o) {
        CoSo c = new CoSo();
        c.id = o.optLong("id");
        c.ten = chuoi(o, "ten", "");
        c.diaChi = chuoi(o, "diaChi", "");
        c.sdt = chuoi(o, "sdt", "");
        c.moTa = chuoi(o, "moTa", "");
        c.trangThai = chuoi(o, "trangThai", "");
        c.tamNgung = o.optBoolean("tamNgung");
        c.lyDo = chuoi(o, "lyDo", null);
        c.soSan = o.optInt("soSan");
        c.giaTu = o.optLong("giaTu");
        c.viDo = so(o, "viDo");
        c.kinhDo = so(o, "kinhDo");
        c.khoangCach = so(o, "khoangCach");
        c.phanTramCoc = o.has("phanTramCoc") ? o.optInt("phanTramCoc", 30) : 30;
        c.trangThaiChu = o.isNull("trangThaiChu") ? null : o.optString("trangThaiChu", null);
        c.lyDoChu = o.isNull("lyDoChu") ? null : o.optString("lyDoChu", null);
        c.ngayTao = chuoi(o, "ngayTao", null);
        c.chuId = o.optLong("chuId");
        c.tenChu = chuoi(o, "tenChu", null);
        c.sdtChu = chuoi(o, "sdtChu", null);
        c.emailChu = chuoi(o, "emailChu", null);
        return c;
    }

    /** Số thực có thể null. */
    public static Double so(JSONObject o, String k) {
        return o.isNull(k) || !o.has(k) ? null : o.optDouble(k);
    }

    /** optString trả "null" cho giá trị null của JSON: tự xử lý. */
    private static String chuoi(JSONObject o, String k, String macDinh) {
        return o.isNull(k) ? macDinh : o.optString(k, macDinh);
    }

    public JSONObject sangJson() throws JSONException {
        return new JSONObject().put("ten", ten).put("diaChi", diaChi).put("sdt", sdt == null ? "" : sdt)
                .put("moTa", moTa == null ? "" : moTa)
                .put("phanTramCoc", phanTramCoc)
                .put("viDo", viDo == null ? JSONObject.NULL : viDo)
                .put("kinhDo", kinhDo == null ? JSONObject.NULL : kinhDo);
    }
}
