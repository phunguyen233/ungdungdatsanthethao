package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.LichCoDinh;
import com.example.datsanthethao.model.San;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * NGƯỜI 2 – Tạo / sửa đơn, kiểm tra trùng lịch, lịch cố định hằng tuần, bảng lịch tổng (gọi API).
 * (Đọc/đổi trạng thái/thống kê đơn là việc của Người 3, nằm ở DonDatDAO.)
 * Có gọi mạng => chỉ gọi trong ChayNen.chay(...). Lỗi (trùng lịch, ngoài giờ mở cửa...) ném ApiException
 * kèm câu báo tiếng Việt (ApiException.thongBao()).
 */
public class DatSanDAO {

    private final ApiClient api;

    public DatSanDAO(Context context) {
        api = new ApiClient(context);
    }

    /**
     * Có bị TRÙNG lịch không? Hai khoảng [bd1, kt1) và [bd2, kt2) chồng nhau khi bd1 < kt2 VÀ kt1 > bd2.
     * Đơn đã huỷ không chiếm chỗ. boQuaDonId: khi sửa đơn thì không tính chính nó (0 = không bỏ qua).
     */
    public boolean kiemTraTrungLich(long sanId, String ngay, String gioBatDau, String gioKetThuc, long boQuaDonId)
            throws ApiException {
        return api.get("/don/trung-lich?sanId=" + sanId + "&ngay=" + ApiClient.ma(ngay)
                + "&gioBatDau=" + ApiClient.ma(gioBatDau) + "&gioKetThuc=" + ApiClient.ma(gioKetThuc)
                + "&boQuaDonId=" + boQuaDonId)
                .optBoolean("trung");
    }

    /** Các đơn (chưa huỷ) của 1 sân trong 1 ngày – để hiện "khung giờ đã có người đặt". Có id để bỏ qua đơn đang sửa. */
    public List<DonDat> layLichDaDat(long sanId, String ngay) throws ApiException {
        JSONArray mang = api.getMang("/san/" + sanId + "/lich?ngay=" + ApiClient.ma(ngay));
        List<DonDat> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) {
            JSONObject o = mang.optJSONObject(i);
            DonDat d = new DonDat();
            d.setId(o.optLong("id"));
            d.setGioBatDau(o.optString("gioBatDau"));
            d.setGioKetThuc(o.optString("gioKetThuc"));
            ds.add(d);
        }
        return ds;
    }

    /**
     * Tạo đơn. Chủ sân tự tạo nên mặc định "đã xác nhận"; giuCho = true -> "chờ xác nhận" (giữ chỗ, chưa cọc).
     * @param daThu tiền cọc khách đã đưa (0 nếu chưa)
     * @return đơn vừa tạo (máy chủ tính tổng tiền theo giá sân, có giờ vàng)
     */
    public DonDat taoDon(DonDat don, boolean giuCho, long daThu) throws ApiException {
        try {
            JSONObject b = don.sangJson().put("giuCho", giuCho).put("daThu", daThu);
            return DonDat.tuJson(api.post("/don", b));
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        }
    }

    /** Sửa đơn (đổi sân / ngày / giờ / khách). Máy chủ kiểm tra trùng lịch và tính lại tổng tiền. */
    public DonDat suaDon(long donId, DonDat don) throws ApiException {
        try {
            return DonDat.tuJson(api.put("/don/" + donId, don.sangJson()));
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        }
    }

    // ===================== LỊCH CỐ ĐỊNH HẰNG TUẦN =====================

    /**
     * Lịch cố định: mỗi tuần vào các thứ "thu" (1 = T2 ... 7 = CN) từ don.ngayDat đến denNgay.
     * xemTruoc = true: chỉ tính số buổi / buổi trùng / tổng tiền, chưa lưu.
     * Buổi nào trùng lịch thì bỏ qua (không tạo), các buổi còn lại vẫn tạo.
     */
    public LichCoDinh.KetQua taoLichCoDinh(DonDat don, List<Integer> thu, String denNgay, boolean giuCho,
                                           boolean xemTruoc) throws ApiException {
        try {
            JSONObject b = don.sangJson()
                    .put("tuNgay", don.getNgayDat())
                    .put("denNgay", denNgay)
                    .put("thu", new JSONArray(thu))
                    .put("giuCho", giuCho)
                    .put("xemTruoc", xemTruoc);
            return LichCoDinh.KetQua.tuJson(api.post("/lich-co-dinh", b));
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        }
    }

    /** @return null nếu không có. */
    public LichCoDinh layLichCoDinh(long id) throws ApiException {
        try {
            return LichCoDinh.tuJson(api.get("/lich-co-dinh/" + id));
        } catch (ApiException e) {
            if (e.status == 404) return null;
            throw e;
        }
    }

    /** Dừng lịch cố định: huỷ các buổi từ hôm nay trở đi. @return số buổi đã huỷ */
    public int dungLichCoDinh(long id) throws ApiException {
        return api.delete("/lich-co-dinh/" + id).optInt("soDonHuy");
    }

    // ===================== BẢNG LỊCH TỔNG =====================

    /** Một sân cùng các đơn (chưa huỷ) trong ngày. */
    public static class SanTrongNgay {
        public San san;
        public List<DonDat> don = new ArrayList<>();
    }

    /** Mọi sân (trừ đã ngừng) kèm các đơn trong ngày. */
    public List<SanTrongNgay> layLichTong(String ngay) throws ApiException {
        JSONArray mang = api.getMang("/lich-tong?ngay=" + ApiClient.ma(ngay));
        List<SanTrongNgay> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) {
            JSONObject o = mang.optJSONObject(i);
            SanTrongNgay s = new SanTrongNgay();
            s.san = San.tuJson(o);
            JSONArray dons = o.optJSONArray("don");
            for (int j = 0; dons != null && j < dons.length(); j++) s.don.add(DonDat.tuJson(dons.optJSONObject(j)));
            ds.add(s);
        }
        return ds;
    }
}
