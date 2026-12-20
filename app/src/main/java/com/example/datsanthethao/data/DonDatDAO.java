package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.ThongKe;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * NGƯỜI 3 – Đọc, cập nhật trạng thái, huỷ và thống kê đơn đặt (gọi API).
 * DỮ LIỆU RIÊNG: máy chủ chỉ trả đơn của các sân thuộc tài khoản đang đăng nhập.
 * Có gọi mạng => chỉ gọi trong ChayNen.chay(...).
 */
public class DonDatDAO {

    private final ApiClient api;

    public DonDatDAO(Context context) {
        api = new ApiClient(context);
    }

    public List<DonDat> layTatCa() throws ApiException {
        return timKiem(null, null, null);
    }

    /**
     * Lọc đơn. Tham số nào null/rỗng thì bỏ qua.
     * @param tuKhoa    tìm theo tên khách, SĐT hoặc tên sân
     * @param trangThai Constants.DON_*
     * @param ngay      yyyy-MM-dd
     * Sắp xếp: ngày đặt mới nhất trước, cùng ngày thì theo giờ.
     */
    public List<DonDat> timKiem(String tuKhoa, String trangThai, String ngay) throws ApiException {
        StringBuilder q = new StringBuilder("/don?");
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) q.append("tuKhoa=").append(ApiClient.ma(tuKhoa.trim())).append('&');
        if (trangThai != null && !trangThai.isEmpty()) q.append("trangThai=").append(ApiClient.ma(trangThai)).append('&');
        if (ngay != null && !ngay.isEmpty()) q.append("ngay=").append(ApiClient.ma(ngay));
        JSONArray mang = api.getMang(q.toString());
        List<DonDat> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) {
            ds.add(DonDat.tuJson(mang.optJSONObject(i)));
        }
        return ds;
    }

    /** @return null nếu không có đơn này (hoặc không phải đơn của mình). */
    public DonDat layTheoId(long id) throws ApiException {
        try {
            return DonDat.tuJson(api.get("/don/" + id));
        } catch (ApiException e) {
            if (e.status == 404) return null;
            throw e;
        }
    }

    /**
     * Có được chuyển trạng thái từ "cu" sang "moi" không? (máy chủ cũng kiểm tra y hệt)
     * cho_xac_nhan -> da_xac_nhan | da_huy
     * da_xac_nhan  -> hoan_thanh  | da_huy
     * hoan_thanh, da_huy -> không đổi được nữa
     */
    public static boolean coTheChuyen(String cu, String moi) {
        if (Constants.DON_CHO_XAC_NHAN.equals(cu)) {
            return Constants.DON_DA_XAC_NHAN.equals(moi) || Constants.DON_DA_HUY.equals(moi)
                    || Constants.DON_TU_CHOI.equals(moi);
        }
        if (Constants.DON_DA_XAC_NHAN.equals(cu)) {
            return Constants.DON_HOAN_THANH.equals(moi) || Constants.DON_DA_HUY.equals(moi);
        }
        return false;
    }

    /** @return false nếu không tìm thấy đơn hoặc chuyển trạng thái không hợp lệ. */
    public boolean capNhatTrangThai(long donId, String trangThaiMoi) throws ApiException {
        return capNhatTrangThai(donId, trangThaiMoi, null);
    }

    /** Đổi trạng thái kèm lý do (từ chối / huỷ đơn khách đặt qua app). */
    public boolean capNhatTrangThai(long donId, String trangThaiMoi, String lyDo) throws ApiException {
        try {
            JSONObject body = new JSONObject().put("trangThai", trangThaiMoi);
            if (lyDo != null && !lyDo.trim().isEmpty()) body.put("lyDo", lyDo.trim());
            api.patch("/don/" + donId, body);
            return true;
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        } catch (ApiException e) {
            if (e.status == 404 || e.status == 409) return false;
            throw e;
        }
    }

    /** Ghi tổng số tiền đã thu của đơn (0..tổng tiền); có thể kèm đổi trạng thái (null = giữ nguyên). */
    public DonDat ghiThanhToan(long donId, long daThu, String trangThaiMoi) throws ApiException {
        try {
            JSONObject b = new JSONObject().put("daThu", daThu);
            if (trangThaiMoi != null) b.put("trangThai", trangThaiMoi);
            return DonDat.tuJson(api.patch("/don/" + donId, b));
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        }
    }

    /** Các đơn của 1 khách (đúng SĐT). */
    /** Chủ sân xác nhận đã nhận tiền của 1 lần chuyển khoản (khi SePay không tự khớp / chưa dùng SePay). */
    public DonDat xacNhanDaNhan(long donId, long thanhToanId) throws ApiException {
        try {
            return DonDat.tuJson(api.patch("/don/" + donId + "/thanh-toan/" + thanhToanId, new JSONObject().put("daNhan", true)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Đánh dấu đã hoàn tiền cho khách. */
    public DonDat danhDauDaHoan(long donId, boolean daHoan) throws ApiException {
        try {
            return DonDat.tuJson(api.patch("/don/" + donId + "/hoan", new JSONObject().put("daHoan", daHoan)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public List<DonDat> layTheoSdt(String sdt) throws ApiException {
        return docMang(api.getMang("/don?sdt=" + ApiClient.ma(sdt)));
    }

    /** Các buổi của 1 lịch cố định. */
    public List<DonDat> layTheoLichCoDinh(long lichId) throws ApiException {
        return docMang(api.getMang("/don?lichCoDinhId=" + lichId));
    }

    private static List<DonDat> docMang(JSONArray mang) {
        List<DonDat> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(DonDat.tuJson(mang.optJSONObject(i)));
        return ds;
    }

    public boolean huyDon(long donId) throws ApiException {
        return capNhatTrangThai(donId, Constants.DON_DA_HUY);
    }

    // ===================== THỐNG KÊ =====================

    /** Thống kê số đơn theo trạng thái + doanh thu (đơn không huỷ) trong [tuNgay, denNgay]. */
    public ThongKe thongKe(String tuNgay, String denNgay) throws ApiException {
        JSONObject o = layThongKe(tuNgay, denNgay);
        ThongKe tk = new ThongKe();
        tk.tongDon = o.optInt("tongDon");
        tk.soChoXacNhan = o.optInt("soChoXacNhan");
        tk.soDaXacNhan = o.optInt("soDaXacNhan");
        tk.soHoanThanh = o.optInt("soHoanThanh");
        tk.soDaHuy = o.optInt("soDaHuy");
        tk.doanhThu = o.optLong("doanhThu");
        tk.daThu = o.optLong("daThu");
        tk.conPhaiThu = o.optLong("conPhaiThu");
        return tk;
    }

    /** Số đơn + doanh thu từng sân trong [tuNgay, denNgay], sân doanh thu cao nhất lên đầu. */
    public List<ThongKe.TheoSan> thongKeTheoSan(String tuNgay, String denNgay) throws ApiException {
        JSONArray mang = layThongKe(tuNgay, denNgay).optJSONArray("theoSan");
        List<ThongKe.TheoSan> ds = new ArrayList<>();
        for (int i = 0; mang != null && i < mang.length(); i++) {
            JSONObject o = mang.optJSONObject(i);
            ThongKe.TheoSan t = new ThongKe.TheoSan();
            t.sanId = o.optLong("sanId");
            t.tenSan = o.optString("tenSan");
            t.loaiSan = o.optString("loaiSan");
            t.soDon = o.optInt("soDon");
            t.doanhThu = o.optLong("doanhThu");
            ds.add(t);
        }
        return ds;
    }

    /** Số đơn (chưa huỷ) của 1 ngày – dùng cho Trang chủ. */
    public int demDonTrongNgay(String ngay) throws ApiException {
        return api.get("/don/dem?ngay=" + ApiClient.ma(ngay)).optInt("soLuong");
    }

    /** Số đơn đang chờ xác nhận – dùng cho Trang chủ. */
    public int demDonChoXacNhan() throws ApiException {
        return api.get("/don/dem?trangThai=" + Constants.DON_CHO_XAC_NHAN).optInt("soLuong");
    }

    private JSONObject layThongKe(String tuNgay, String denNgay) throws ApiException {
        return api.get("/thong-ke?tuNgay=" + ApiClient.ma(tuNgay) + "&denNgay=" + ApiClient.ma(denNgay));
    }
}
