package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.San;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * NGƯỜI 1 – Sân thể thao (gọi API, dữ liệu ở CSDL online).
 * DỮ LIỆU RIÊNG: máy chủ chỉ trả sân của tài khoản đang đăng nhập (nhận ra nhờ token).
 * Có gọi mạng => chỉ gọi trong ChayNen.chay(...), không gọi trực tiếp trên luồng giao diện.
 */
public class SanDAO {

    public static final int XOA_THAT_BAI = 0;
    /** Sân chưa có đơn nào -> xoá hẳn. */
    public static final int XOA_HAN = 1;
    /** Sân đã có đơn -> không xoá được (sẽ làm hỏng đơn cũ), chuyển sang "ngừng hoạt động". */
    public static final int XOA_MEM = 2;

    private final ApiClient api;

    public SanDAO(Context context) {
        api = new ApiClient(context);
    }

    /** Tất cả sân còn quản lý (bỏ sân đã ngừng hoạt động). */
    public List<San> layTatCa() throws ApiException {
        return timKiem(null, null);
    }

    /** Sân đang hoạt động – Người 2 dùng cho Spinner chọn sân. */
    public List<San> layDangHoatDong() throws ApiException {
        return docDanhSach(api.getMang("/san?trangThai=" + Constants.SAN_HOAT_DONG));
    }

    /**
     * Tìm sân theo tên/địa chỉ và loại sân.
     * @param tuKhoa  null hoặc "" = không lọc
     * @param loaiSan null = tất cả loại
     */
    public List<San> timKiem(String tuKhoa, String loaiSan) throws ApiException {
        StringBuilder q = new StringBuilder("/san?");
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) q.append("tuKhoa=").append(ApiClient.ma(tuKhoa.trim())).append('&');
        if (loaiSan != null) q.append("loaiSan=").append(ApiClient.ma(loaiSan));
        return docDanhSach(api.getMang(q.toString()));
    }

    /** @return null nếu không có sân này (hoặc không phải sân của mình). */
    public San layTheoId(long id) throws ApiException {
        try {
            return San.tuJson(api.get("/san/" + id));
        } catch (ApiException e) {
            if (e.status == 404) return null;
            throw e;
        }
    }

    /** @return id sân mới. */
    public long them(San san) throws ApiException {
        try {
            San moi = San.tuJson(api.post("/san", san.sangJson()));
            san.setId(moi.getId());
            san.setNgayTao(moi.getNgayTao());
            return moi.getId();
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        }
    }

    /** @return false nếu không tìm thấy sân. */
    public boolean capNhat(San san) throws ApiException {
        try {
            api.put("/san/" + san.getId(), san.sangJson());
            return true;
        } catch (JSONException e) {
            throw new ApiException(0, "du_lieu_khong_hop_le");
        } catch (ApiException e) {
            if (e.status == 404) return false;
            throw e;
        }
    }

    /** @return XOA_HAN, XOA_MEM hoặc XOA_THAT_BAI */
    public int xoa(long id) throws ApiException {
        try {
            String kq = api.delete("/san/" + id).optString("ketQua");
            if ("xoa_han".equals(kq)) return XOA_HAN;
            if ("xoa_mem".equals(kq)) return XOA_MEM;
            return XOA_THAT_BAI;
        } catch (ApiException e) {
            if (e.status == 404) return XOA_THAT_BAI;
            throw e;
        }
    }

    /** Số sân còn quản lý – dùng cho Trang chủ. */
    public int demSoSan() throws ApiException {
        return api.get("/san/dem").optInt("soLuong");
    }

    private static List<San> docDanhSach(JSONArray mang) {
        List<San> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) {
            ds.add(San.tuJson(mang.optJSONObject(i)));
        }
        return ds;
    }
}
