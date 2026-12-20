package com.example.datsanthethao.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Danh mục sân (loại sân) do chủ sân tự quản lý – ánh xạ bảng "danh_muc_san".
 * bieuTuong: bong_da | cau_long | tennis | bong_ro | pickleball | khac
 * mau: xanh_chinh | xanh_duong | cam | hong | tim | mau_do | xanh_ngoc
 */
public class DanhMucSan {
    private long id;
    private String ten;
    private String bieuTuong = "khac";
    private String mau = "xanh_chinh";
    private int soSan;

    public DanhMucSan() {
    }

    public DanhMucSan(String ten, String bieuTuong, String mau) {
        this.ten = ten;
        this.bieuTuong = bieuTuong;
        this.mau = mau;
    }

    public long getId() { return id; }
    public String getTen() { return ten; }
    public void setTen(String ten) { this.ten = ten; }
    public String getBieuTuong() { return bieuTuong; }
    public void setBieuTuong(String bieuTuong) { this.bieuTuong = bieuTuong; }
    public String getMau() { return mau; }
    public void setMau(String mau) { this.mau = mau; }
    /** Số sân đang dùng danh mục này (không tính sân ngừng hoạt động). */
    public int getSoSan() { return soSan; }

    public static DanhMucSan tuJson(JSONObject o) {
        DanhMucSan d = new DanhMucSan();
        d.id = o.optLong("id");
        d.ten = o.optString("ten");
        d.bieuTuong = o.optString("bieuTuong", "khac");
        d.mau = o.optString("mau", "xanh_chinh");
        d.soSan = o.optInt("soSan");
        return d;
    }

    public JSONObject sangJson() throws JSONException {
        return new JSONObject().put("ten", ten).put("bieuTuong", bieuTuong).put("mau", mau);
    }

    // ===== Bộ nhớ tạm: tên loại sân -> danh mục (để tô icon/màu ở mọi màn hình) =====
    private static volatile Map<String, DanhMucSan> theoTen = Collections.emptyMap();
    private static volatile List<DanhMucSan> danhSach = Collections.emptyList();

    private static String khoa(String ten) {
        return ten == null ? "" : ten.trim().toLowerCase(Locale.ROOT);
    }

    /** Gọi mỗi khi vừa tải danh mục từ máy chủ. */
    public static void ghiNho(List<DanhMucSan> ds) {
        Map<String, DanhMucSan> m = new HashMap<>();
        for (DanhMucSan d : ds) m.put(khoa(d.ten), d);
        theoTen = m;
        danhSach = Collections.unmodifiableList(new ArrayList<>(ds));
    }

    /** @return null nếu chưa tải hoặc không có danh mục tên này. */
    public static DanhMucSan timTheoTen(String ten) {
        return theoTen.get(khoa(ten));
    }

    /** Danh mục tải lần gần nhất (có thể rỗng nếu chưa tải). */
    public static List<DanhMucSan> daGhiNho() {
        return danhSach;
    }

    @Override
    public String toString() {
        return ten;
    }
}
