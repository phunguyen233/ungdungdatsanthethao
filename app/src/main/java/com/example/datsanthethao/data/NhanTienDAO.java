package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;

import org.json.JSONException;
import org.json.JSONObject;

/** Chủ sân: tài khoản ngân hàng nhận tiền + kết nối SePay (webhook). Chỉ gọi trong ChayNen.chay(...). */
public class NhanTienDAO {

    /** Thông tin nhận tiền. khoaMoi chỉ có ngay sau khi tạo khoá (máy chủ không lưu khoá gốc). */
    public static class NhanTien {
        public String nganHang, soTaiKhoan, chuTaiKhoan, webhookUrl, tienToMa, khoaMoi;
        public boolean coKhoaSepay;

        public boolean daKhai() {
            return nganHang != null && soTaiKhoan != null;
        }

        static NhanTien tuJson(JSONObject o) {
            NhanTien n = new NhanTien();
            n.nganHang = o.isNull("nganHang") ? null : o.optString("nganHang", null);
            n.soTaiKhoan = o.isNull("soTaiKhoan") ? null : o.optString("soTaiKhoan", null);
            n.chuTaiKhoan = o.isNull("chuTaiKhoan") ? null : o.optString("chuTaiKhoan", null);
            n.coKhoaSepay = o.optBoolean("coKhoaSepay");
            n.webhookUrl = o.optString("webhookUrl");
            n.tienToMa = o.optString("tienToMa", "BSP");
            n.khoaMoi = o.isNull("khoa") ? null : o.optString("khoa", null);
            return n;
        }
    }

    private final ApiClient api;

    public NhanTienDAO(Context context) {
        api = new ApiClient(context);
    }

    public NhanTien lay() throws ApiException {
        return NhanTien.tuJson(api.get("/nhan-tien"));
    }

    /** Bỏ trống cả 3 = tắt thu cọc qua app. */
    public NhanTien luu(String nganHang, String soTaiKhoan, String chuTaiKhoan) throws ApiException {
        try {
            return NhanTien.tuJson(api.put("/nhan-tien", new JSONObject().put("nganHang", nganHang)
                    .put("soTaiKhoan", soTaiKhoan).put("chuTaiKhoan", chuTaiKhoan)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Tạo khoá API mới cho webhook SePay (khoá cũ hết hiệu lực). */
    public NhanTien taoKhoaSepay() throws ApiException {
        NhanTien n = NhanTien.tuJson(api.post("/nhan-tien/khoa-sepay", new JSONObject()));
        n.coKhoaSepay = true;
        return n;
    }
}
