package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.PhienDangNhap;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Gọi API trên Render (Constants.API_URL). Dữ liệu thật nằm ở CSDL Supabase, không còn ở SQLite trong máy.
 * Các hàm ở đây CHẠY ĐỒNG BỘ và có mạng => KHÔNG gọi trên luồng giao diện, luôn gọi qua ChayNen.
 */
public class ApiClient {

    /** Máy chủ free trên Render "ngủ" sau 15 phút không dùng, lần gọi đầu có thể mất ~50 giây để thức dậy. */
    private static final int TIMEOUT_KET_NOI = 20_000;
    private static final int TIMEOUT_DOC = 70_000;

    private final Context context;

    public ApiClient(Context context) {
        this.context = context.getApplicationContext();
    }

    public JSONObject get(String duongDan) throws ApiException {
        return (JSONObject) goi("GET", duongDan, null);
    }

    public JSONArray getMang(String duongDan) throws ApiException {
        return (JSONArray) goi("GET", duongDan, null);
    }

    public JSONObject post(String duongDan, JSONObject body) throws ApiException {
        return (JSONObject) goi("POST", duongDan, body);
    }

    public JSONObject put(String duongDan, JSONObject body) throws ApiException {
        return (JSONObject) goi("PUT", duongDan, body);
    }

    public JSONObject patch(String duongDan, JSONObject body) throws ApiException {
        return (JSONObject) goi("PATCH", duongDan, body);
    }

    public JSONObject delete(String duongDan) throws ApiException {
        return (JSONObject) goi("DELETE", duongDan, null);
    }

    /** Mã hoá 1 giá trị để ghép vào query string (?tuKhoa=...). */
    public static String ma(String giaTri) {
        try {
            return URLEncoder.encode(giaTri == null ? "" : giaTri, "UTF-8");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Object goi(String phuongThuc, String duongDan, JSONObject body) throws ApiException {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(Constants.API_URL + duongDan).openConnection();
            c.setConnectTimeout(TIMEOUT_KET_NOI);
            c.setReadTimeout(TIMEOUT_DOC);
            c.setRequestMethod(phuongThuc);
            c.setRequestProperty("Accept", "application/json");
            String token = PhienDangNhap.layToken(context);
            if (token != null) c.setRequestProperty("Authorization", "Bearer " + token);
            if (body != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = c.getOutputStream()) {
                    out.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = c.getResponseCode();
            InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
            String noiDung = in == null ? "" : doc(in).trim();
            Object json = noiDung.startsWith("[") ? new JSONArray(noiDung)
                    : noiDung.isEmpty() ? new JSONObject() : new JSONObject(noiDung);
            if (status >= 400) {
                String loi = json instanceof JSONObject ? ((JSONObject) json).optString("loi", "loi_may_chu") : "loi_may_chu";
                throw new ApiException(status, loi);
            }
            return json;
        } catch (IOException e) {
            throw new ApiException(0, ApiException.MAT_KET_NOI);
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static String doc(InputStream in) throws IOException {
        try (InputStream i = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = i.read(buf)) != -1) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }

    /** Lỗi khi gọi API. status = 0 nghĩa là không kết nối được máy chủ. */
    public static class ApiException extends Exception {
        public static final String MAT_KET_NOI = "mat_ket_noi";

        public final int status;
        public final String loi;

        public ApiException(int status, String loi) {
            super(loi);
            this.status = status;
            this.loi = loi;
        }

        /** Câu thông báo tiếng Việt cho người dùng. */
        public String thongBao() {
            if (status == 0 && MAT_KET_NOI.equals(loi)) return "Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại.";
            if (status == 401) return "Phiên đăng nhập đã hết hạn, hãy đăng nhập lại.";
            if (status == 404) return "Không tìm thấy dữ liệu (có thể đã bị xoá).";
            if (status >= 500) return "Máy chủ đang lỗi, thử lại sau.";
            return "Không thực hiện được (" + loi + ").";
        }
    }
}
