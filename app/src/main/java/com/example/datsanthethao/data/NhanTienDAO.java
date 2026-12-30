package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Tài khoản ngân hàng. Chỉ gọi trong ChayNen.chay(...).
 * - Chủ sân / khách hàng (heThong = false): tài khoản nhận tiền RÚT từ ví.
 * - Super Admin (heThong = true): tài khoản nhận tiền của cả hệ thống (khách quét QR chuyển vào) + khoá webhook SePay.
 */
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
    private final String duongDan;

    public NhanTienDAO(Context context, boolean heThong) {
        api = new ApiClient(context);
        duongDan = heThong ? "/qt/thanh-toan" : "/nhan-tien";
    }

    public NhanTien lay() throws ApiException {
        return NhanTien.tuJson(api.get(duongDan));
    }

    /** Bỏ trống cả 3 = xoá tài khoản (hệ thống: tắt thanh toán qua app). */
    public NhanTien luu(String nganHang, String soTaiKhoan, String chuTaiKhoan) throws ApiException {
        try {
            return NhanTien.tuJson(api.put(duongDan, new JSONObject().put("nganHang", nganHang)
                    .put("soTaiKhoan", soTaiKhoan).put("chuTaiKhoan", chuTaiKhoan)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Super Admin: tạo khoá API mới cho webhook SePay của hệ thống (khoá cũ hết hiệu lực). */
    public NhanTien taoKhoaSepay() throws ApiException {
        NhanTien n = NhanTien.tuJson(api.post("/qt/thanh-toan/khoa-sepay", new JSONObject()));
        n.coKhoaSepay = true;
        return n;
    }
}
