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

    public TaiKhoan khoaTaiKhoan(long id, boolean khoa) throws ApiException {
        try {
            return TaiKhoan.tuJson(api.patch("/qt/tai-khoan/" + id, new JSONObject().put("biKhoa", khoa)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }
}
