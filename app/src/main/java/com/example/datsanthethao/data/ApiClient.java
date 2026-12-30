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

        /** Câu báo cho các mã lỗi máy chủ trả về. */
        private static final java.util.Map<String, String> THONG_BAO = new java.util.HashMap<>();
        static {
            THONG_BAO.put("trung_lich", "Khung giờ này vừa có người đặt, vui lòng chọn giờ khác.");
            THONG_BAO.put("ngoai_gio_mo_cua", "Khung giờ nằm ngoài giờ mở cửa của sân.");
            THONG_BAO.put("tien_thu_qua_lon", "Số tiền đã thu không được lớn hơn tổng tiền.");
            THONG_BAO.put("tien_thu_khong_hop_le", "Số tiền đã thu không hợp lệ (0 đến tổng tiền).");
            THONG_BAO.put("khong_the_sua", "Đơn đã hoàn thành hoặc đã huỷ, không sửa được nữa.");
            THONG_BAO.put("khong_the_chuyen", "Không thể chuyển sang trạng thái này.");
            THONG_BAO.put("ma_sai_hoac_het_han", "Mã xác nhận sai hoặc đã hết hạn. Hãy xin mã mới.");
            THONG_BAO.put("chua_cau_hinh_email", "Máy chủ chưa bật gửi email, tạm thời chưa đặt lại mật khẩu được.");
            THONG_BAO.put("gui_email_that_bai", "Gửi email thất bại, thử lại sau ít phút.");
            THONG_BAO.put("sdt_khong_hop_le", "SĐT gồm 10 chữ số, bắt đầu bằng 0.");
            THONG_BAO.put("email_khong_hop_le", "Email không hợp lệ.");
            THONG_BAO.put("thoi_luong_qua_ngan", "Thời lượng đặt tối thiểu là 60 phút.");
            THONG_BAO.put("thap_hon_tien_qua_app", "Không ghi thấp hơn số tiền khách đã chuyển qua app. Tiền đó do Admin hoàn.");
            THONG_BAO.put("so_tien_hoan_da_doi", "Số tiền cần hoàn của đơn này vừa thay đổi. Tải lại danh sách rồi kiểm tra trước khi xác nhận.");
            THONG_BAO.put("du_lieu_khong_hop_le", "Thông tin gửi lên không hợp lệ. Kiểm tra lại rồi thử lại.");
            THONG_BAO.put("lich_qua_dai", "Lịch cố định dài tối đa 1 năm.");
            THONG_BAO.put("mat_khau_qua_ngan", "Mật khẩu tối thiểu 6 ký tự.");
            THONG_BAO.put("trung_danh_muc", "Đã có danh mục tên này.");
            THONG_BAO.put("khong_co_quyen", "Tài khoản của bạn không có quyền làm việc này.");
            THONG_BAO.put("tai_khoan_bi_khoa", "Tài khoản đã bị khoá. Liên hệ quản trị Booking Sport để được hỗ trợ.");
            THONG_BAO.put("thieu_thong_tin_co_so", "Nhập tên và địa chỉ cơ sở.");
            THONG_BAO.put("co_so_khong_hop_le", "Cơ sở không hợp lệ, hãy chọn lại.");
            THONG_BAO.put("chua_co_co_so", "Bạn chưa có cơ sở nào. Hãy tạo cơ sở trước khi thêm sân.");
            THONG_BAO.put("chu_san_chua_nhan_chuyen_khoan", "Hệ thống chưa nhận chuyển khoản. Bạn thanh toán tại sân nhé.");
            THONG_BAO.put("so_tien_rut_khong_hop_le", "Số tiền rút tối thiểu 10.000đ.");
            THONG_BAO.put("chua_khai_tai_khoan_rut", "Hãy khai tài khoản ngân hàng nhận tiền trước khi rút.");
            THONG_BAO.put("dang_co_yeu_cau_rut", "Bạn đang có 1 yêu cầu rút chờ Admin xử lý. Đợi xong hoặc huỷ yêu cầu đó trước.");
            THONG_BAO.put("vuot_so_du_kha_dung", "Số tiền vượt quá số dư khả dụng.");
            THONG_BAO.put("khong_the_huy_yeu_cau", "Yêu cầu này đã được Admin xử lý, không huỷ được nữa.");
            THONG_BAO.put("yeu_cau_da_xu_ly", "Yêu cầu này đã được xử lý.");
            THONG_BAO.put("thieu_ma_giao_dich", "Hãy nhập mã giao dịch ngân hàng.");
            THONG_BAO.put("thieu_ly_do", "Hãy nhập lý do.");
            THONG_BAO.put("khong_co_tien_hoan", "Đơn này không còn tiền cần hoàn.");
            THONG_BAO.put("giao_dich_da_xu_ly", "Giao dịch này đã được xử lý.");
            THONG_BAO.put("khong_tim_thay_ma_thanh_toan", "Không có mã thanh toán này. Kiểm tra lại mã BSP….");
            THONG_BAO.put("da_qua_gio_choi_co_tien", "Đơn đã qua giờ chơi và tiền khách chuyển đã vào ví, không huỷ hay dời lịch được nữa.");
            THONG_BAO.put("khong_the_thanh_toan", "Đơn này không còn thanh toán được.");
            THONG_BAO.put("da_thanh_toan_du", "Đơn đã được thanh toán đủ.");
            THONG_BAO.put("khong_can_coc", "Đơn này không cần đặt cọc nữa.");
            THONG_BAO.put("da_nhan_roi", "Khoản này đã được ghi nhận rồi.");
            THONG_BAO.put("khong_co_tien_hoan", "Đơn này không có tiền cần hoàn."); 
            THONG_BAO.put("san_khong_nhan_dat", "Sân này hiện không nhận đặt.");
            THONG_BAO.put("gio_da_qua", "Khung giờ này đã qua, hãy chọn giờ khác.");
            THONG_BAO.put("khong_the_huy", "Đơn này không huỷ được nữa.");
            THONG_BAO.put("qua_han_huy", "Đã tới giờ chơi, không huỷ được. Hãy liên hệ chủ sân.");
            THONG_BAO.put("can_ly_do", "Hãy nhập lý do.");
            THONG_BAO.put("khong_the_khoa", "Không khoá được tài khoản này.");
            THONG_BAO.put("danh_muc_dang_dung", "Danh mục đang có sân. Hãy chuyển các sân sang danh mục khác trước khi xoá.");
            THONG_BAO.put("danh_muc_khong_hop_le", "Danh mục không còn tồn tại, hãy chọn lại.");
        }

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
            String rieng = THONG_BAO.get(loi);
            if (rieng != null) return rieng;
            if (status >= 500) return "Máy chủ đang lỗi, thử lại sau.";
            return "Không thực hiện được (" + loi + ").";
        }
    }
}
