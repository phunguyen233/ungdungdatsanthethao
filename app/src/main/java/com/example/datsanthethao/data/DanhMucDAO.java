package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.DanhMucSan;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/** Danh mục sân của tài khoản đang đăng nhập. Chỉ gọi trong ChayNen.chay(...). */
public class DanhMucDAO {

    private final ApiClient api;

    public DanhMucDAO(Context context) {
        api = new ApiClient(context);
    }

    /** Tất cả danh mục (theo thứ tự), kèm số sân; đồng thời ghi nhớ để tô icon/màu. */
    public List<DanhMucSan> layTatCa() throws ApiException {
        JSONArray mang = api.getMang("/danh-muc");
        List<DanhMucSan> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(DanhMucSan.tuJson(mang.optJSONObject(i)));
        DanhMucSan.ghiNho(ds);
        return ds;
    }

    public DanhMucSan them(DanhMucSan d) throws ApiException {
        return DanhMucSan.tuJson(api.post("/danh-muc", json(d)));
    }

    public DanhMucSan sua(DanhMucSan d) throws ApiException {
        return DanhMucSan.tuJson(api.put("/danh-muc/" + d.getId(), json(d)));
    }

    public void xoa(long id) throws ApiException {
        api.delete("/danh-muc/" + id);
    }

    private static org.json.JSONObject json(DanhMucSan d) {
        try {
            return d.sangJson();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }
}
