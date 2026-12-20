package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;
import com.example.datsanthethao.model.CoSo;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Phân hệ KHÁCH HÀNG: tìm sân trên mọi cơ sở đã duyệt, đặt sân, theo dõi đơn của mình.
 * Máy chủ chỉ trả sân của cơ sở đã duyệt + đang mở, và chỉ trả đơn của chính khách. Chỉ gọi trong ChayNen.chay(...).
 */
public class KhachHangDAO {

    private final ApiClient api;

    public KhachHangDAO(Context context) {
        api = new ApiClient(context);
    }

    /** Lọc sân: tham số null / <= 0 = không lọc. */
    public List<San> timSan(String tuKhoa, long danhMucId, long coSoId, long giaTu, long giaDen) throws ApiException {
        return timSan(tuKhoa, danhMucId, coSoId, giaTu, giaDen, null);
    }

    /** viTri = {vĩ độ, kinh độ} của khách (null = không rõ): có thì sân gần nhất lên đầu, kèm khoảng cách. */
    public List<San> timSan(String tuKhoa, long danhMucId, long coSoId, long giaTu, long giaDen, double[] viTri)
            throws ApiException {
        StringBuilder q = new StringBuilder("/kh/san?").append(thamSoViTri(viTri));
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) q.append("tuKhoa=").append(ApiClient.ma(tuKhoa.trim())).append('&');
        if (danhMucId > 0) q.append("danhMucId=").append(danhMucId).append('&');
        if (coSoId > 0) q.append("coSoId=").append(coSoId).append('&');
        if (giaTu > 0) q.append("giaTu=").append(giaTu).append('&');
        if (giaDen > 0) q.append("giaDen=").append(giaDen);
        JSONArray mang = api.getMang(q.toString());
        List<San> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(San.tuJson(mang.optJSONObject(i)));
        return ds;
    }

    /** @return null nếu sân không còn nhận khách. */
    public San laySan(long id) throws ApiException {
        try {
            return San.tuJson(api.get("/kh/san/" + id));
        } catch (ApiException e) {
            if (e.status == 404) return null;
            throw e;
        }
    }

    /** Các khung giờ đã có người giữ trong ngày (chỉ giờ, không có thông tin khách khác). */
    public List<DonDat> layLichDaDat(long sanId, String ngay) throws ApiException {
        return docDon(api.getMang("/kh/san/" + sanId + "/lich?ngay=" + ApiClient.ma(ngay)));
    }

    public List<CoSo> layCoSo() throws ApiException {
        return layCoSo(null);
    }

    /** Cơ sở của mọi chủ sân; có vị trí khách thì gần nhất lên đầu. */
    public List<CoSo> layCoSo(double[] viTri) throws ApiException {
        return CoSoDAO.docMang(api.getMang("/kh/co-so?" + thamSoViTri(viTri)));
    }

    private static String thamSoViTri(double[] viTri) {
        return viTri == null ? "" : "viDo=" + viTri[0] + "&kinhDo=" + viTri[1] + "&";
    }

    /** Khách xin làm chủ sân ngay trong tài khoản này (chờ Super Admin duyệt). Cơ sở đầu tiên có thể bỏ trống. */
    public com.example.datsanthethao.model.TaiKhoan troThanhChuSan(String tenCoSo, String diaChiCoSo) throws ApiException {
        try {
            JSONObject b = new JSONObject();
            if (tenCoSo != null && !tenCoSo.isEmpty()) b.put("tenCoSo", tenCoSo).put("diaChiCoSo", diaChiCoSo);
            return com.example.datsanthethao.model.TaiKhoan.tuJson(api.post("/kh/tro-thanh-chu-san", b));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Gửi yêu cầu đặt sân (đơn "chờ xác nhận"). Chủ sân nhận chuyển khoản: đơn kèm 1 lần thanh toán cọc
     * (hoặc toàn bộ nếu traToanBo) giữ chỗ 15 phút. Lỗi trung_lich / gio_da_qua… ném ApiException.
     */
    public DonDat datSan(long sanId, String ngay, String gioBatDau, String gioKetThuc, String ghiChu, boolean traToanBo)
            throws ApiException {
        try {
            return DonDat.tuJson(api.post("/kh/don", new JSONObject().put("sanId", sanId).put("ngayDat", ngay)
                    .put("gioBatDau", gioBatDau).put("gioKetThuc", gioKetThuc).put("ghiChu", ghiChu == null ? "" : ghiChu)
                    .put("traToanBo", traToanBo)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Tạo lần chuyển khoản: loai = coc | con_lai | toan_bo (ThanhToan.LOAI_*). */
    public DonDat taoThanhToan(long donId, String loai) throws ApiException {
        try {
            return DonDat.tuJson(api.post("/kh/don/" + donId + "/thanh-toan", new JSONObject().put("loai", loai)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public List<DonDat> donCuaToi() throws ApiException {
        return docDon(api.getMang("/kh/don"));
    }

    public DonDat layDon(long id) throws ApiException {
        return DonDat.tuJson(api.get("/kh/don/" + id));
    }

    public DonDat huyDon(long id, String lyDo) throws ApiException {
        try {
            return DonDat.tuJson(api.post("/kh/don/" + id + "/huy", new JSONObject().put("lyDo", lyDo == null ? "" : lyDo)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<DonDat> docDon(JSONArray mang) {
        List<DonDat> ds = new ArrayList<>();
        for (int i = 0; i < mang.length(); i++) ds.add(DonDat.tuJson(mang.optJSONObject(i)));
        return ds;
    }
}
