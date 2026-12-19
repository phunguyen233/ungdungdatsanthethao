package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.CoSo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Cơ sở kinh doanh của chủ sân đang đăng nhập. Chỉ gọi trong ChayNen.chay(...). */
public class CoSoDAO {

    private final ApiClient api;

    public CoSoDAO(Context context) {
        api = new ApiClient(context);
    }

    public List<CoSo> layCuaToi() throws ApiException {
        return docMang(api.getMang("/co-so"));
    }

    /** Cơ sở mới hoạt động ngay (khách thấy khi tài khoản chủ sân đã được duyệt). */
    public CoSo them(CoSo c) throws ApiException {
        return CoSo.tuJson(api.post("/co-so", json(c)));
    }

    public CoSo sua(CoSo c) throws ApiException {
        return CoSo.tuJson(api.put("/co-so/" + c.getId(), json(c)));
    }

    public CoSo tamNgung(long id, boolean tamNgung) throws ApiException {
        try {
            return CoSo.tuJson(api.patch("/co-so/" + id, new JSONObject().put("tamNgung", tamNgung)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    static List<CoSo> docMang(JSONArray mang) {
        List<CoSo> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(CoSo.tuJson(mang.optJSONObject(i)));
        return ds;
    }

    private static JSONObject json(CoSo c) {
        try {
            return c.sangJson();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }
}
