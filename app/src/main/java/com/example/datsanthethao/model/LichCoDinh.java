package com.example.datsanthethao.model;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Lịch đặt cố định hằng tuần (vd: đội bóng thuê 19:00 thứ 3 và thứ 5 suốt 3 tháng). */
public class LichCoDinh {
    public long id;
    public String tenSan;
    public String tenKhach;
    public String sdtKhach;
    public List<Integer> thu = new ArrayList<>(); // 1 = T2 ... 7 = CN
    public String gioBatDau, gioKetThuc, tuNgay, denNgay;
    public int soBuoiSapToi, tongBuoi;

    public static LichCoDinh tuJson(JSONObject o) {
        LichCoDinh l = new LichCoDinh();
        l.id = o.optLong("id");
        l.tenSan = o.optString("tenSan");
        l.tenKhach = o.optString("tenKhach");
        l.sdtKhach = o.optString("sdtKhach");
        JSONArray t = o.optJSONArray("thu");
        for (int i = 0; t != null && i < t.length(); i++) l.thu.add(t.optInt(i));
        l.gioBatDau = o.optString("gioBatDau");
        l.gioKetThuc = o.optString("gioKetThuc");
        l.tuNgay = o.optString("tuNgay");
        l.denNgay = o.optString("denNgay");
        l.soBuoiSapToi = o.optInt("soBuoiSapToi");
        l.tongBuoi = o.optInt("tongBuoi");
        return l;
    }

    /** [1, 3] -> "T2, T4" */
    public static String tenCacThu(List<Integer> thu) {
        StringBuilder sb = new StringBuilder();
        for (int t : thu) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(t == 7 ? "CN" : "T" + (t + 1));
        }
        return sb.toString();
    }

    /** Kết quả tạo / xem trước lịch cố định. */
    public static class KetQua {
        public long id;           // 0 khi chỉ xem trước
        public int soBuoi;
        public long tongTien;
        public List<String> ngayTao = new ArrayList<>();
        public List<String> biTrung = new ArrayList<>();

        public static KetQua tuJson(JSONObject o) {
            KetQua k = new KetQua();
            k.id = o.optLong("id");
            k.soBuoi = o.optInt("soBuoi");
            k.tongTien = o.optLong("tongTien");
            JSONArray a = o.optJSONArray("ngayTao");
            for (int i = 0; a != null && i < a.length(); i++) k.ngayTao.add(a.optString(i));
            JSONArray b = o.optJSONArray("biTrung");
            for (int i = 0; b != null && i < b.length(); i++) k.biTrung.add(b.optString(i));
            return k;
        }
    }
}
