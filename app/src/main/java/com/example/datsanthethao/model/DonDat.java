package com.example.datsanthethao.model;

import org.json.JSONException;
import org.json.JSONObject;

import com.example.datsanthethao.common.FormatUtils;

/** Một đơn đặt sân – ánh xạ bảng "don_dat". */
public class DonDat {
    private long id;
    private long sanId;
    private String tenSan;       // KHÔNG lưu trong bảng, lấy bằng JOIN với bảng san
    private String loaiSan;      // KHÔNG lưu trong bảng, lấy bằng JOIN với bảng san
    private String tenKhach;
    private String sdtKhach;
    private String ghiChu;
    private String ngayDat;      // yyyy-MM-dd
    private String gioBatDau;    // HH:mm
    private String gioKetThuc;   // HH:mm
    private long donGia;         // giá 1 giờ TẠI THỜI ĐIỂM ĐẶT (sân đổi giá sau không ảnh hưởng)
    private long tongTien;
    private String trangThai;    // Constants.DON_*
    private String ngayTao;      // yyyy-MM-dd HH:mm:ss

    public DonDat() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getSanId() { return sanId; }
    public void setSanId(long sanId) { this.sanId = sanId; }

    public String getTenSan() { return tenSan; }
    public void setTenSan(String tenSan) { this.tenSan = tenSan; }

    public String getLoaiSan() { return loaiSan; }
    public void setLoaiSan(String loaiSan) { this.loaiSan = loaiSan; }

    public String getTenKhach() { return tenKhach; }
    public void setTenKhach(String tenKhach) { this.tenKhach = tenKhach; }

    public String getSdtKhach() { return sdtKhach; }
    public void setSdtKhach(String sdtKhach) { this.sdtKhach = sdtKhach; }

    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }

    public String getNgayDat() { return ngayDat; }
    public void setNgayDat(String ngayDat) { this.ngayDat = ngayDat; }

    public String getGioBatDau() { return gioBatDau; }
    public void setGioBatDau(String gioBatDau) { this.gioBatDau = gioBatDau; }

    public String getGioKetThuc() { return gioKetThuc; }
    public void setGioKetThuc(String gioKetThuc) { this.gioKetThuc = gioKetThuc; }

    public long getDonGia() { return donGia; }
    public void setDonGia(long donGia) { this.donGia = donGia; }

    public long getTongTien() { return tongTien; }
    public void setTongTien(long tongTien) { this.tongTien = tongTien; }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }

    public String getNgayTao() { return ngayTao; }
    public void setNgayTao(String ngayTao) { this.ngayTao = ngayTao; }

    /** Số phút thuê. */
    public int getSoPhut() {
        return FormatUtils.soPhut(gioBatDau, gioKetThuc);
    }

    /** Đọc từ JSON máy chủ trả về. */
    public static DonDat tuJson(JSONObject o) {
        DonDat d = new DonDat();
        d.id = o.optLong("id");
        d.sanId = o.optLong("sanId");
        d.tenSan = chuoi(o, "tenSan");
        d.loaiSan = chuoi(o, "loaiSan");
        d.tenKhach = chuoi(o, "tenKhach");
        d.sdtKhach = chuoi(o, "sdtKhach");
        d.ghiChu = chuoi(o, "ghiChu");
        d.ngayDat = chuoi(o, "ngayDat");
        d.gioBatDau = chuoi(o, "gioBatDau");
        d.gioKetThuc = chuoi(o, "gioKetThuc");
        d.donGia = o.optLong("donGia");
        d.tongTien = o.optLong("tongTien");
        d.trangThai = chuoi(o, "trangThai");
        d.ngayTao = chuoi(o, "ngayTao");
        return d;
    }

    /** JSON gửi lên máy chủ khi tạo đơn (máy chủ tự tính tổng tiền và trạng thái). */
    public JSONObject sangJson() throws JSONException {
        return new JSONObject()
                .put("sanId", sanId)
                .put("tenKhach", tenKhach)
                .put("sdtKhach", sdtKhach)
                .put("ghiChu", ghiChu == null ? "" : ghiChu)
                .put("ngayDat", ngayDat)
                .put("gioBatDau", gioBatDau)
                .put("gioKetThuc", gioKetThuc)
                .put("donGia", donGia);
    }

    private static String chuoi(JSONObject o, String k) {
        return o.isNull(k) ? null : o.optString(k);
    }
}
