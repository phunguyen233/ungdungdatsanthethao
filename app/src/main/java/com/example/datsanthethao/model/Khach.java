package com.example.datsanthethao.model;

import org.json.JSONObject;

/** Khách quen – gom từ các đơn theo số điện thoại. */
public class Khach {
    public String sdt;
    public String tenKhach;
    public int soDon;
    public int soDonHuy;
    /** Tổng tiền các đơn đã xác nhận / hoàn thành. */
    public long tongChi;
    /** Còn nợ (tổng tiền - đã thu) của các đơn đó. */
    public long conNo;
    /** Ngày đặt gần nhất (yyyy-MM-dd). */
    public String lanCuoi;

    public static Khach tuJson(JSONObject o) {
        Khach k = new Khach();
        k.sdt = o.optString("sdt");
        k.tenKhach = o.optString("tenKhach");
        k.soDon = o.optInt("soDon");
        k.soDonHuy = o.optInt("soDonHuy");
        k.tongChi = o.optLong("tongChi");
        k.conNo = o.optLong("conNo");
        k.lanCuoi = o.optString("lanCuoi");
        return k;
    }
}
