package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.Khach;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/** Khách quen (gom theo SĐT từ các đơn của tài khoản đang đăng nhập). Chỉ gọi trong ChayNen.chay(...). */
public class KhachDAO {

    private final ApiClient api;

    public KhachDAO(Context context) {
        api = new ApiClient(context);
    }

    /** Tìm theo tên hoặc SĐT; tuKhoa rỗng = tất cả. Khách đặt gần nhất lên đầu. */
    public List<Khach> timKiem(String tuKhoa) throws ApiException {
        String q = tuKhoa == null || tuKhoa.trim().isEmpty() ? "/khach" : "/khach?tuKhoa=" + ApiClient.ma(tuKhoa.trim());
        return docMang(api.getMang(q));
    }

    /** Khách có đúng SĐT này (để tự điền tên khi đặt sân). @return null nếu khách mới. */
    public Khach layTheoSdt(String sdt) throws ApiException {
        List<Khach> ds = docMang(api.getMang("/khach?sdt=" + ApiClient.ma(sdt.trim())));
        return ds.isEmpty() ? null : ds.get(0);
    }

    private static List<Khach> docMang(JSONArray mang) {
        List<Khach> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(Khach.tuJson(mang.optJSONObject(i)));
        return ds;
    }
}
