package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.DonDat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * NGƯỜI 2 – Tạo đơn đặt sân và kiểm tra trùng lịch (gọi API).
 * (Đọc/sửa/thống kê đơn là việc của Người 3, nằm ở DonDatDAO.)
 * Có gọi mạng => chỉ gọi trong ChayNen.chay(...).
 */
public class DatSanDAO {

    private final ApiClient api;

    public DatSanDAO(Context context) {
        api = new ApiClient(context);
    }

    /**
     * Có bị TRÙNG lịch không? Hai khoảng [bd1, kt1) và [bd2, kt2) chồng nhau khi bd1 < kt2 VÀ kt1 > bd2.
     * Đơn đã huỷ không chiếm chỗ.
     * @return true nếu đã có đơn khác chiếm (một phần) khung giờ này.
     */
    public boolean kiemTraTrungLich(long sanId, String ngay, String gioBatDau, String gioKetThuc) throws ApiException {
        return api.get("/don/trung-lich?sanId=" + sanId + "&ngay=" + ApiClient.ma(ngay)
                + "&gioBatDau=" + ApiClient.ma(gioBatDau) + "&gioKetThuc=" + ApiClient.ma(gioKetThuc))
                .optBoolean("trung");
    }

    /** Các đơn (chưa huỷ) của 1 sân trong 1 ngày – để hiện "khung giờ đã có người đặt". */
    public List<DonDat> layLichDaDat(long sanId, String ngay) throws ApiException {
        JSONArray mang = api.getMang("/san/" + sanId + "/lich?ngay=" + ApiClient.ma(ngay));
        List<DonDat> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) {
            JSONObject o = mang.optJSONObject(i);
            DonDat d = new DonDat();
            d.setGioBatDau(o.optString("gioBatDau"));
            d.setGioKetThuc(o.optString("gioKetThuc"));
            ds.add(d);
        }
        return ds;
    }

    /**
     * Lưu đơn mới. Máy chủ kiểm tra trùng lịch lần nữa (có khoá, 2 người đặt cùng lúc không chen được),
     * tự tính tong_tien và đặt trạng thái "chờ xác nhận".
     *
     * @return id đơn mới; -1 nếu trùng lịch hoặc sân không thuộc tài khoản đang đăng nhập.
     */
    public long taoDon(DonDat don) throws ApiException {
        try {
            DonDat moi = DonDat.tuJson(api.post("/don", don.sangJson()));
            don.setId(moi.getId());
            don.setTongTien(moi.getTongTien());
            don.setTrangThai(moi.getTrangThai());
            don.setNgayTao(moi.getNgayTao());
            return moi.getId();
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        } catch (ApiException e) {
            if (e.status == 409 || e.status == 404) return -1;
            throw e;
        }
    }
}
