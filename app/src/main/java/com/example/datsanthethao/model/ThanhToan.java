package com.example.datsanthethao.model;

import org.json.JSONObject;

/** 1 lần khách cần chuyển khoản cho đơn: cọc / trả toàn bộ / phần còn lại. Mã chuyển khoản dạng "BSP12". */
public class ThanhToan {
    public static final String LOAI_COC = "coc";
    public static final String LOAI_TOAN_BO = "toan_bo";
    public static final String LOAI_CON_LAI = "con_lai";
    public static final String CHO = "cho";
    public static final String DA_NHAN = "da_nhan";
    public static final String HET_HAN = "het_han";

    private long id;
    private String ma, loai, trangThai, cach, nhanLuc;
    private long soTien, soTienNhan;
    private Integer conGiay; // giây giữ chỗ còn lại (null = không giới hạn)

    public long getId() { return id; }
    public String getMa() { return ma; }
    public String getLoai() { return loai; }
    public String getTrangThai() { return trangThai; }
    /** sepay (tự động) | tay (chủ sân xác nhận) */
    public String getCach() { return cach; }
    public String getNhanLuc() { return nhanLuc; }
    public long getSoTien() { return soTien; }
    public long getSoTienNhan() { return soTienNhan; }
    public Integer getConGiay() { return conGiay; }
    public boolean dangCho() { return CHO.equals(trangThai); }
    public boolean daNhan() { return DA_NHAN.equals(trangThai); }
    /** Số tiền còn phải chuyển (đã chuyển thiếu thì trừ đi). */
    public long conPhaiChuyen() { return Math.max(0, soTien - soTienNhan); }

    public String tenLoai() {
        if (LOAI_COC.equals(loai)) return "Đặt cọc";
        if (LOAI_TOAN_BO.equals(loai)) return "Thanh toán toàn bộ";
        return "Thanh toán phần còn lại";
    }

    public String tenTrangThai() {
        if (DA_NHAN.equals(trangThai)) return "sepay".equals(cach) ? "Đã nhận (tự động)" : "Đã nhận";
        if (HET_HAN.equals(trangThai)) return "Hết hạn";
        if (CHO.equals(trangThai)) return soTienNhan > 0 ? "Chuyển thiếu" : "Chờ chuyển khoản";
        return "Đã huỷ";
    }

    public static ThanhToan tuJson(JSONObject o) {
        ThanhToan t = new ThanhToan();
        t.id = o.optLong("id");
        t.ma = o.optString("ma");
        t.loai = o.optString("loai");
        t.trangThai = o.optString("trangThai");
        t.cach = o.isNull("cach") ? null : o.optString("cach");
        t.nhanLuc = o.isNull("nhanLuc") ? null : o.optString("nhanLuc");
        t.soTien = o.optLong("soTien");
        t.soTienNhan = o.isNull("soTienNhan") ? 0 : o.optLong("soTienNhan");
        t.conGiay = o.isNull("conGiay") || !o.has("conGiay") ? null : o.optInt("conGiay");
        return t;
    }
}
