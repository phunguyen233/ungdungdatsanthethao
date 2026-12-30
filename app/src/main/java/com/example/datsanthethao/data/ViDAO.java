package com.example.datsanthethao.data;

import android.content.Context;

import com.example.datsanthethao.data.ApiClient.ApiException;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Ví cá nhân của chủ sân và khách hàng. Tiền thật nằm ở tài khoản Booking Sport; ví chỉ ghi số tiền được nhận.
 * Khách: tiền hoàn khi huỷ đơn vào ví ngay. Chủ sân:
 * Tiền 1 đơn "chờ tới giờ chơi" cho tới khi qua giờ chơi thì về ví (khả dụng để rút). Chỉ gọi trong ChayNen.chay(...).
 */
public class ViDAO {

    /** 1 yêu cầu rút tiền (chủ sân / khách xem, Super Admin xử lý). */
    public static class YeuCauRut {
        public static final String CHO = "cho_xu_ly", HOAN_THANH = "hoan_thanh", TU_CHOI = "tu_choi", DA_HUY = "da_huy";
        public long id, soTien;
        public String ma, nganHang, soTaiKhoan, chuTaiKhoan, trangThai, maGiaoDich, lyDo, taoLuc, xuLyLuc,
                tenChuSan, sdtChuSan, vaiTro;

        /** Người rút là khách hàng (không phải chủ sân). */
        public boolean cuaKhach() {
            return com.example.datsanthethao.common.Constants.VAI_TRO_KHACH.equals(vaiTro);
        }

        public boolean dangCho() {
            return CHO.equals(trangThai);
        }

        public String tenTrangThai() {
            if (CHO.equals(trangThai)) return "Đang chờ Admin chuyển khoản";
            if (HOAN_THANH.equals(trangThai)) return "Đã chuyển khoản";
            if (TU_CHOI.equals(trangThai)) return "Bị từ chối";
            return "Đã huỷ";
        }

        public static YeuCauRut tuJson(JSONObject o) {
            YeuCauRut r = new YeuCauRut();
            r.id = o.optLong("id");
            r.ma = o.optString("ma");
            r.soTien = o.optLong("soTien");
            r.nganHang = chuoi(o, "nganHang");
            r.soTaiKhoan = chuoi(o, "soTaiKhoan");
            r.chuTaiKhoan = chuoi(o, "chuTaiKhoan");
            r.trangThai = chuoi(o, "trangThai");
            r.maGiaoDich = chuoi(o, "maGiaoDich");
            r.lyDo = chuoi(o, "lyDo");
            r.taoLuc = chuoi(o, "taoLuc");
            r.xuLyLuc = chuoi(o, "xuLyLuc");
            r.tenChuSan = chuoi(o, "tenChuSan");
            r.sdtChuSan = chuoi(o, "sdtChuSan");
            r.vaiTro = chuoi(o, "vaiTro");
            return r;
        }
    }

    /** 1 đơn làm thay đổi ví. Chủ sân: soTien còn lại cho mình, hoanKhach đã trả lại khách. Khách: soTien được hoàn. */
    public static class TienVao {
        public long donId, soTien, hoanKhach;
        public String tenSan, tenKhach, tenCoSo, ngayDat, gioBatDau, gioKetThuc;
        public boolean daVeVi;

        static List<TienVao> docMang(JSONArray mang) {
            List<TienVao> ds = new ArrayList<>();
            for (int i = 0; mang != null && i < mang.length(); i++) {
                JSONObject x = mang.optJSONObject(i);
                TienVao t = new TienVao();
                t.donId = x.optLong("donId");
                t.soTien = x.optLong("soTien");
                t.hoanKhach = x.optLong("hoanKhach");
                t.tenSan = chuoi(x, "tenSan");
                t.tenKhach = chuoi(x, "tenKhach");
                t.tenCoSo = chuoi(x, "tenCoSo");
                t.ngayDat = chuoi(x, "ngayDat");
                t.gioBatDau = chuoi(x, "gioBatDau");
                t.gioKetThuc = chuoi(x, "gioKetThuc");
                t.daVeVi = x.optBoolean("daVeVi");
                ds.add(t);
            }
            return ds;
        }
    }

    public static class Vi {
        public long khaDung, choGioChoi, dangChoRut, daRut, daVeVi, tienHoan, rutToiThieu;
        public String nganHang, soTaiKhoan, chuTaiKhoan;
        public final List<TienVao> tienVao = new ArrayList<>(), tienHoanVao = new ArrayList<>();
        public final List<YeuCauRut> rutTien = new ArrayList<>();

        public boolean daKhaiTaiKhoan() {
            return nganHang != null && soTaiKhoan != null;
        }

        public YeuCauRut yeuCauDangCho() {
            for (YeuCauRut r : rutTien) if (r.dangCho()) return r;
            return null;
        }

        static Vi tuJson(JSONObject o) {
            Vi v = new Vi();
            v.khaDung = o.optLong("khaDung");
            v.choGioChoi = o.optLong("choGioChoi");
            v.dangChoRut = o.optLong("dangChoRut");
            v.daRut = o.optLong("daRut");
            v.daVeVi = o.optLong("daVeVi");
            v.tienHoan = o.optLong("tienHoan");
            v.rutToiThieu = o.optLong("rutToiThieu", 10000);
            v.nganHang = chuoi(o, "nganHang");
            v.soTaiKhoan = chuoi(o, "soTaiKhoan");
            v.chuTaiKhoan = chuoi(o, "chuTaiKhoan");
            v.tienVao.addAll(TienVao.docMang(o.optJSONArray("tienVao")));
            v.tienHoanVao.addAll(TienVao.docMang(o.optJSONArray("tienHoanVao")));
            JSONArray rut = o.optJSONArray("rutTien");
            for (int i = 0; rut != null && i < rut.length(); i++) v.rutTien.add(YeuCauRut.tuJson(rut.optJSONObject(i)));
            return v;
        }
    }

    static String chuoi(JSONObject o, String k) {
        return o.isNull(k) ? null : o.optString(k, null);
    }

    private final ApiClient api;

    public ViDAO(Context context) {
        api = new ApiClient(context);
    }

    public Vi lay() throws ApiException {
        return Vi.tuJson(api.get("/vi"));
    }

    /** Yêu cầu rút soTien về tài khoản đã khai; tiền bị giữ tới khi Admin xử lý. */
    public Vi rut(long soTien) throws ApiException {
        try {
            return Vi.tuJson(api.post("/vi/rut", new JSONObject().put("soTien", soTien)));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Huỷ yêu cầu rút khi Admin chưa xử lý. */
    public Vi huyRut(long id) throws ApiException {
        return Vi.tuJson(api.post("/vi/rut/" + id + "/huy", new JSONObject()));
    }
}
