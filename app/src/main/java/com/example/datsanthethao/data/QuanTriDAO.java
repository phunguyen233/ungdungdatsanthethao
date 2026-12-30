package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.CoSo;
import com.example.datsanthethao.model.TaiKhoan;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Phân hệ SUPER ADMIN: số liệu toàn hệ thống, duyệt chủ sân, khoá cơ sở, khoá tài khoản. Chỉ gọi trong ChayNen.chay(...). */
public class QuanTriDAO {

    private final ApiClient api;

    public QuanTriDAO(Context context) {
        api = new ApiClient(context);
    }

    /** soKhach, soChuSan, soBiKhoa, soCoSo, soChoDuyet, soDaDuyet, soSan, soDon, soDonQuaApp, doanhThu */
    public JSONObject tongQuan() throws ApiException {
        return api.get("/qt/tong-quan");
    }

    /** Chủ sân kèm các cơ sở. trangThai (Constants.CHU_*) null = tất cả; chờ duyệt lên đầu. */
    public List<TaiKhoan> dsChuSan(String trangThai, String tuKhoa) throws ApiException {
        StringBuilder q = new StringBuilder("/qt/chu-san?");
        if (trangThai != null) q.append("trangThai=").append(trangThai).append('&');
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) q.append("tuKhoa=").append(ApiClient.ma(tuKhoa.trim()));
        JSONArray mang = api.getMang(q.toString());
        List<TaiKhoan> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(TaiKhoan.tuJson(mang.optJSONObject(i)));
        return ds;
    }

    /** Duyệt (da_duyet) / từ chối (tu_choi, cần lý do) tài khoản chủ sân. */
    public void xuLyChuSan(long id, String trangThai, String lyDo) throws ApiException {
        try {
            api.patch("/qt/chu-san/" + id, new JSONObject().put("trangThai", trangThai).put("lyDo", lyDo == null ? "" : lyDo));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** trangThai null = tất cả. */
    public List<CoSo> dsCoSo(String trangThai, String tuKhoa) throws ApiException {
        StringBuilder q = new StringBuilder("/qt/co-so?");
        if (trangThai != null) q.append("trangThai=").append(trangThai).append('&');
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) q.append("tuKhoa=").append(ApiClient.ma(tuKhoa.trim()));
        return CoSoDAO.docMang(api.getMang(q.toString()));
    }

    /** Khoá cơ sở: bi_khoa (cần lý do); mở khoá: da_duyet. */
    public void xuLyCoSo(long id, String trangThai, String lyDo) throws ApiException {
        try {
            api.patch("/qt/co-so/" + id, new JSONObject().put("trangThai", trangThai).put("lyDo", lyDo == null ? "" : lyDo));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public List<TaiKhoan> dsTaiKhoan(String vaiTro, String tuKhoa) throws ApiException {
        StringBuilder q = new StringBuilder("/qt/tai-khoan?");
        if (vaiTro != null) q.append("vaiTro=").append(vaiTro).append('&');
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) q.append("tuKhoa=").append(ApiClient.ma(tuKhoa.trim()));
        JSONArray mang = api.getMang(q.toString());
        List<TaiKhoan> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(TaiKhoan.tuJson(mang.optJSONObject(i)));
        return ds;
    }

    // ===== Tài chính (nền tảng thu hộ) =====

    /** soRutCho, tienRutCho, soCanHoan, soDoiSoat, daKhaiTaiKhoan, coKhoaSepay */
    public JSONObject demTaiChinh() throws ApiException {
        return api.get("/qt/tai-chinh/dem");
    }

    public List<ViDAO.YeuCauRut> dsRut(boolean daXuLy) throws ApiException {
        JSONArray mang = api.getMang("/qt/rut-tien" + (daXuLy ? "?trangThai=da_xu_ly" : ""));
        List<ViDAO.YeuCauRut> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(ViDAO.YeuCauRut.tuJson(mang.optJSONObject(i)));
        return ds;
    }

    /** Đã chuyển khoản xong (maGiaoDich) hoặc từ chối (lyDo). */
    public void xuLyRut(long id, boolean daChuyen, String maGiaoDichHoacLyDo) throws ApiException {
        try {
            JSONObject b = new JSONObject().put("hanhDong", daChuyen ? "hoan_thanh" : "tu_choi");
            b.put(daChuyen ? "maGiaoDich" : "lyDo", maGiaoDichHoacLyDo);
            api.patch("/qt/rut-tien/" + id, b);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Đơn cần hoàn cho khách (daHoan = false) / đã hoàn. Mỗi phần tử: donId, tenKhach, sdtKhach, soTienHoan, ... */
    public List<JSONObject> dsHoan(boolean daHoan) throws ApiException {
        return docMang(api.getMang("/qt/hoan-tien?daHoan=" + daHoan));
    }

    public void xacNhanHoan(long donId, long soTien, String maGiaoDich) throws ApiException {
        try {
            api.patch("/qt/hoan-tien/" + donId, new JSONObject().put("maGiaoDich", maGiaoDich).put("soTien", soTien));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Giao dịch SePay chưa khớp (daXuLy = false) / đã xử lý. Mỗi phần tử: sepayId, soTien, noiDung, ketQua, ... */
    public List<JSONObject> dsDoiSoat(boolean daXuLy) throws ApiException {
        return docMang(api.getMang("/qt/doi-soat?daXuLy=" + daXuLy));
    }

    /** maThanhToan (BSP…) = ghi tiền vào lần thanh toán đó; null = chỉ đánh dấu đã xử lý kèm ghi chú. */
    public void xuLyDoiSoat(long sepayId, String maThanhToan, String ghiChu) throws ApiException {
        try {
            JSONObject b = new JSONObject();
            if (maThanhToan != null) b.put("maThanhToan", maThanhToan);
            if (ghiChu != null) b.put("ghiChu", ghiChu);
            api.patch("/qt/doi-soat/" + sepayId, b);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<JSONObject> docMang(JSONArray mang) {
        List<JSONObject> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(mang.optJSONObject(i));
        return ds;
    }

    public TaiKhoan khoaTaiKhoan(long id, boolean khoa) throws ApiException {
        try {
            return TaiKhoan.tuJson(api.patch("/qt/tai-khoan/" + id, new JSONObject().put("biKhoa", khoa)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }
}
