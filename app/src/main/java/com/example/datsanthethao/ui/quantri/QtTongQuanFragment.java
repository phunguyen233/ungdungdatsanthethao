package com.example.datsanthethao.ui.quantri;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.QuanTriDAO;
import com.example.datsanthethao.model.TaiKhoan;
import com.example.datsanthethao.ui.taikhoan.NhanTienActivity;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

/**
 * Super Admin – Tổng quan theo kiểu bảng điều khiển của các sàn (marketplace): đầu trang là doanh thu tháng + biểu đồ
 * 14 ngày; ngay dưới là "Cần xử lý" (việc chờ Admin, bấm để đi tới đúng danh sách); sau đó là tiền thu hộ, cơ cấu đơn
 * tháng này, số liệu nền tảng và top cơ sở.
 */
public class QtTongQuanFragment extends BaseFragment {

    /** Chữ trên nền trắng của header (giữ cố định cả khi giao diện tối để đủ tương phản). */
    private static final int XANH_TREN_TRANG = 0xFF0E7A3A, DO_TREN_TRANG = 0xFFD92D20;

    private QuanTriDAO dao;
    private SwipeRefreshLayout keo;
    private TextView tvNgay, tvLoiChao, tvNhanDoanhThu, tvDoanhThu, tvTangGiam, tvSoDonThang, tabDoanhThu, tabSoDon;
    private TextView tvTongViec, tvDangGiu, tvTongDonThang, tvTiLeThanhCong;
    private BieuDoCot bieuDo;
    private ThanhPhan thanhTien, thanhDon;
    private LinearLayout khungViec, chuThichTien, khungTien, khungTop;
    private GridLayout chuThichDon, luoi;
    private JSONArray chuoiNgay = new JSONArray();
    private boolean xemDoanhThu = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_qt_tong_quan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        dao = new QuanTriDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        keo = v.findViewById(R.id.lamMoi);
        ganKeoLamMoi(keo);
        tvNgay = v.findViewById(R.id.tvNgay);
        tvLoiChao = v.findViewById(R.id.tvLoiChao);
        tvNhanDoanhThu = v.findViewById(R.id.tvNhanDoanhThu);
        tvDoanhThu = v.findViewById(R.id.tvDoanhThu);
        tvTangGiam = v.findViewById(R.id.tvTangGiam);
        tvSoDonThang = v.findViewById(R.id.tvSoDonThang);
        tabDoanhThu = v.findViewById(R.id.tabDoanhThu);
        tabSoDon = v.findViewById(R.id.tabSoDon);
        bieuDo = v.findViewById(R.id.bieuDo);
        tvTongViec = v.findViewById(R.id.tvTongViec);
        khungViec = v.findViewById(R.id.khungViec);
        tvDangGiu = v.findViewById(R.id.tvDangGiu);
        thanhTien = v.findViewById(R.id.thanhTien);
        chuThichTien = v.findViewById(R.id.chuThichTien);
        khungTien = v.findViewById(R.id.khungTien);
        tvTongDonThang = v.findViewById(R.id.tvTongDonThang);
        tvTiLeThanhCong = v.findViewById(R.id.tvTiLeThanhCong);
        thanhDon = v.findViewById(R.id.thanhDon);
        chuThichDon = v.findViewById(R.id.chuThichDon);
        luoi = v.findViewById(R.id.luoiSoLieu);
        khungTop = v.findViewById(R.id.khungTop);
        tabDoanhThu.setOnClickListener(x -> chonChiSo(true));
        tabSoDon.setOnClickListener(x -> chonChiSo(false));
        veTab();
    }

    @Override
    protected void lamMoi() {
        TaiKhoan tk = PhienDangNhap.layTaiKhoan(requireContext());
        tvNgay.setText(UiUtils.homNayDayDu());
        tvLoiChao.setText(UiUtils.loiChao() + (tk == null ? "" : ", " + tenGoi(tk.getHoTen())));
        ChayNen.chay(this, dao::tongQuan, this::hien, loi -> loiTai(keo, loi));
    }

    private void hien(JSONObject o) {
        keo.setRefreshing(false);
        hienDoanhThu(o);
        hienViec(o);
        hienTien(o.optJSONObject("tien"));
        hienDon(o.optJSONArray("trangThaiThang"));
        hienNenTang(o);
        hienTop(o.optJSONArray("topCoSo"));
    }

    // ===== Header: doanh thu tháng + biểu đồ =====

    private void hienDoanhThu(JSONObject o) {
        int thang = Calendar.getInstance().get(Calendar.MONTH) + 1;
        long dt = o.optLong("doanhThuThang"), dtTruoc = o.optLong("doanhThuThangTruoc");
        int don = o.optInt("donThang"), donTruoc = o.optInt("donThangTruoc");
        tvNhanDoanhThu.setText("Giá trị đặt sân tháng " + thang);
        tvDoanhThu.setText(FormatUtils.tien(dt));
        Integer pt = phanTram(dt, dtTruoc);
        tvTangGiam.setVisibility(pt == null ? View.GONE : View.VISIBLE);
        if (pt != null) {
            tvTangGiam.setText((pt >= 0 ? "▲ " : "▼ ") + Math.abs(pt) + "%");
            tvTangGiam.setTextColor(pt >= 0 ? XANH_TREN_TRANG : DO_TREN_TRANG);
            tvTangGiam.setContentDescription((pt >= 0 ? "Tăng " : "Giảm ") + Math.abs(pt) + "% so với tháng trước");
        }
        tvSoDonThang.setText(don + " đơn · tháng trước " + FormatUtils.tien(dtTruoc) + " / " + donTruoc + " đơn");
        chuoiNgay = o.optJSONArray("chuoiNgay") == null ? new JSONArray() : o.optJSONArray("chuoiNgay");
        veBieuDo();
    }

    private void chonChiSo(boolean doanhThu) {
        xemDoanhThu = doanhThu;
        veTab();
        veBieuDo();
    }

    private void veTab() {
        TextView chon = xemDoanhThu ? tabDoanhThu : tabSoDon, bo = xemDoanhThu ? tabSoDon : tabDoanhThu;
        chon.setBackgroundTintList(ColorStateList.valueOf(0xFFFFFFFF));
        chon.setTextColor(XANH_TREN_TRANG);
        bo.setBackgroundTintList(ColorStateList.valueOf(0x00FFFFFF));
        bo.setTextColor(0xFFFFFFFF);
    }

    private void veBieuDo() {
        int n = chuoiNgay.length();
        long[] gt = new long[n];
        String[] nhan = new String[n];
        for (int i = 0; i < n; i++) {
            JSONObject d = chuoiNgay.optJSONObject(i);
            gt[i] = xemDoanhThu ? d.optLong("doanhThu") : d.optLong("soDon");
            String ngay = d.optString("ngay");
            nhan[i] = i == n - 1 ? "Nay" : ngay.substring(8) + "/" + ngay.substring(5, 7);
        }
        bieuDo.datDuLieu(gt, nhan, xemDoanhThu ? QtTongQuanFragment::tienGon : v -> v + " đơn");
    }

    // ===== Cần xử lý =====

    private void hienViec(JSONObject o) {
        khungViec.removeAllViews();
        int choDuyet = o.optInt("soChoDuyet"), rut = o.optInt("soRutCho"), hoan = o.optInt("soCanHoan"),
                doiSoat = o.optInt("soDoiSoat");
        QuanTriActivity a = (QuanTriActivity) requireActivity();
        if (!o.optBoolean("daCauHinhThanhToan", true)) {
            View h = hang(khungViec, R.drawable.ic_info, R.color.mau_do, "Chưa cài tài khoản nhận tiền",
                    "Khách chưa thanh toán online được. Bấm để khai tài khoản & khoá SePay");
            muiTen(h, () -> startActivity(new Intent(requireContext(), NhanTienActivity.class)
                    .putExtra(NhanTienActivity.EXTRA_HE_THONG, true)));
        }
        viec(choDuyet, R.drawable.ic_shield, R.color.cam, "Chủ sân chờ duyệt",
                "Duyệt để cơ sở của họ hiện với khách", a::moChuSanChoDuyet);
        viec(rut, R.drawable.ic_money, R.color.xanh_duong, "Yêu cầu rút tiền",
                "Chuyển khoản cho chủ sân rồi xác nhận", () -> a.moTaiChinh(QtTaiChinhFragment.RUT_CHO));
        viec(hoan, R.drawable.ic_repeat, R.color.tim, "Hoàn tiền cho khách",
                "Đơn đã huỷ có tiền khách chuyển qua app", () -> a.moTaiChinh(QtTaiChinhFragment.CAN_HOAN));
        viec(doiSoat, R.drawable.ic_receipt, R.color.mau_do, "Giao dịch cần đối soát",
                "Tiền vào SePay không khớp mã đơn", () -> a.moTaiChinh(QtTaiChinhFragment.DOI_SOAT));
        int tong = choDuyet + rut + hoan + doiSoat;
        tvTongViec.setVisibility(tong > 0 ? View.VISIBLE : View.GONE);
        if (tong > 0) UiUtils.toNhan(tvTongViec, tong + " việc", R.color.cam);
        if (khungViec.getChildCount() == 0) {
            hang(khungViec, R.drawable.ic_check_circle, R.color.xanh_chinh, "Mọi việc đã xong",
                    "Không có chủ sân, rút tiền, hoàn tiền hay giao dịch nào đang chờ");
        }
    }

    private void viec(int so, @DrawableRes int icon, @ColorRes int mau, String tieuDe, String moTa, Runnable khiBam) {
        if (so <= 0) return;
        View h = hang(khungViec, icon, mau, tieuDe, moTa);
        TextView hh = h.findViewById(R.id.tvHuyHieu);
        hh.setVisibility(View.VISIBLE);
        hh.setText(String.valueOf(so));
        hh.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mau(requireContext(), mau)));
        muiTen(h, khiBam);
    }

    // ===== Tiền thu hộ =====

    private void hienTien(@Nullable JSONObject t) {
        if (t == null) return;
        long cho = t.optLong("choGioChoi"), vi = Math.max(t.optLong("soDuChuSan"), 0), choChi = t.optLong("choChiTra");
        long trongVi = Math.max(vi - choChi, 0);
        tvDangGiu.setText(FormatUtils.tien(cho + vi));
        int[] mau = {mau(R.color.cam), mau(R.color.xanh_chinh), mau(R.color.xanh_duong)};
        thanhTien.datDuLieu(new long[]{cho, trongVi, choChi}, mau, mau(R.color.xam_nhat));
        chuThichTien.removeAllViews();
        chuThich(chuThichTien, mau[0], "Chờ tới giờ chơi", FormatUtils.tien(cho));
        chuThich(chuThichTien, mau[1], "Trong ví chủ sân", FormatUtils.tien(trongVi));
        chuThich(chuThichTien, mau[2], "Chủ sân đang yêu cầu rút", FormatUtils.tien(choChi));
        khungTien.removeAllViews();
        giaTri(hang(khungTien, R.drawable.ic_trending_up, R.color.xanh_chinh, "Khách chuyển qua app",
                "Tháng này, đã về tài khoản Booking Sport"), FormatUtils.tien(t.optLong("daThuThang")), R.color.xanh_chinh);
        giaTri(hang(khungTien, R.drawable.ic_check_circle, R.color.xanh_duong, "Đã chi trả chủ sân",
                "Tổng các lần rút đã chuyển khoản"), FormatUtils.tien(t.optLong("daChiTra")), R.color.chu_chinh);
        long hoan = t.optLong("canHoanKhach");
        View h = hang(khungTien, R.drawable.ic_repeat, R.color.tim, "Phải hoàn cho khách",
                hoan > 0 ? "Bấm để xem các đơn cần hoàn" : "Không có khoản nào");
        giaTri(h, FormatUtils.tien(hoan), hoan > 0 ? R.color.tim : R.color.chu_phu);
        if (hoan > 0) {
            h.setBackgroundResource(nenBam());
            h.setOnClickListener(x -> ((QuanTriActivity) requireActivity()).moTaiChinh(QtTaiChinhFragment.CAN_HOAN));
        }
    }

    // ===== Đơn tháng này =====

    private static final String[] THU_TU_DON = {Constants.DON_HOAN_THANH, Constants.DON_DA_XAC_NHAN,
            Constants.DON_CHO_XAC_NHAN, Constants.DON_DA_HUY, Constants.DON_TU_CHOI};

    private void hienDon(@Nullable JSONArray ds) {
        long[] so = new long[THU_TU_DON.length];
        int[] mau = new int[THU_TU_DON.length];
        long tong = 0;
        for (int i = 0; i < THU_TU_DON.length; i++) {
            mau[i] = mau(THU_TU_DON[i].equals(Constants.DON_TU_CHOI) ? R.color.chu_mo
                    : UiUtils.mauTrangThaiDon(THU_TU_DON[i]));
            for (int k = 0; ds != null && k < ds.length(); k++) {
                JSONObject x = ds.optJSONObject(k);
                if (THU_TU_DON[i].equals(x.optString("trangThai"))) so[i] = x.optLong("so");
            }
            tong += so[i];
        }
        tvTongDonThang.setText(tong + " đơn");
        long thanhCong = so[0] + so[1];
        tvTiLeThanhCong.setText(tong == 0 ? "Chưa có đơn nào trong tháng"
                : Math.round(thanhCong * 100.0 / tong) + "% đơn được xác nhận hoặc đã chơi xong");
        thanhDon.datDuLieu(so, mau, mau(R.color.xam_nhat));
        chuThichDon.removeAllViews();
        for (int i = 0; i < THU_TU_DON.length; i++) {
            LinearLayout o = chuThich(null, mau[i], Constants.tenTrangThaiDon(THU_TU_DON[i]),
                    so[i] + (tong > 0 ? " · " + Math.round(so[i] * 100.0 / tong) + "%" : ""));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            chuThichDon.addView(o, lp);
        }
    }

    // ===== Nền tảng =====

    private void hienNenTang(JSONObject o) {
        luoi.removeAllViews();
        int khachMoi = o.optInt("khachMoi7Ngay");
        kpi(R.drawable.ic_person, R.color.xanh_duong, "Khách hàng", String.valueOf(o.optInt("soKhach")),
                khachMoi > 0 ? "+" + khachMoi + " trong 7 ngày" : "Chưa có khách mới tuần này", khachMoi > 0);
        kpi(R.drawable.ic_shield, R.color.tim, "Chủ sân", String.valueOf(o.optInt("soChuSan")),
                o.optInt("soChuSanDaDuyet") + " đã duyệt · " + o.optInt("soChoDuyet") + " chờ", false);
        int biKhoa = o.optInt("soCoSoBiKhoa");
        kpi(R.drawable.ic_san, R.color.xanh_chinh, "Cơ sở", String.valueOf(o.optInt("soCoSo")),
                biKhoa > 0 ? biKhoa + " cơ sở đang bị khoá" : "Không cơ sở nào bị khoá", false);
        kpi(R.drawable.ic_bong, R.color.xanh_ngoc, "Sân hoạt động", String.valueOf(o.optInt("soSan")),
                o.optInt("soDon") + " đơn từ trước tới nay", false);
        kpi(R.drawable.ic_money, R.color.cam, "Tổng giá trị", tienGon(o.optLong("doanhThu")),
                "Từ trước tới nay", false);
        int tkKhoa = o.optInt("soBiKhoa");
        kpi(R.drawable.ic_lock, R.color.mau_do, "Tài khoản bị khoá", String.valueOf(tkKhoa),
                tkKhoa > 0 ? "Xem ở tab Người dùng" : "Không có", false);
    }

    private void kpi(@DrawableRes int icon, @ColorRes int mau, String nhan, String so, String phu, boolean tot) {
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.item_qt_kpi, luoi, false);
        ImageView iv = v.findViewById(R.id.ivIcon);
        iv.setImageResource(icon);
        UiUtils.toIcon(iv, mau);
        ((TextView) v.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) v.findViewById(R.id.tvSo)).setText(so);
        TextView tvPhu = v.findViewById(R.id.tvPhu);
        tvPhu.setText(phu);
        if (tot) tvPhu.setTextColor(mau(R.color.xanh_chinh));
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED),
                GridLayout.spec(GridLayout.UNDEFINED, 1f));
        lp.width = 0;
        int m = UiUtils.dp(requireContext(), 5);
        lp.setMargins(m, m, m, m);
        luoi.addView(v, lp);
    }

    // ===== Top cơ sở =====

    private void hienTop(@Nullable JSONArray ds) {
        khungTop.removeAllViews();
        if (ds == null || ds.length() == 0) {
            hang(khungTop, R.drawable.ic_chart, R.color.chu_phu, "Chưa có số liệu",
                    "Cơ sở có đơn xác nhận trong tháng sẽ hiện ở đây");
            return;
        }
        long max = Math.max(ds.optJSONObject(0).optLong("doanhThu"), 1);
        int[] mauHang = {R.color.cam, R.color.chu_phu, R.color.hong, R.color.xanh_duong, R.color.xanh_duong};
        for (int i = 0; i < ds.length(); i++) {
            JSONObject c = ds.optJSONObject(i);
            View h = hang(khungTop, 0, mauHang[i], c.optString("ten"), c.optString("tenChu") + " · " + c.optInt("soDon") + " đơn");
            TextView stt = h.findViewById(R.id.tvSoThuTu);
            h.findViewById(R.id.ivIcon).setVisibility(View.GONE);
            stt.setVisibility(View.VISIBLE);
            stt.setText(String.valueOf(i + 1));
            stt.setTextColor(mau(mauHang[i]));
            stt.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau(mauHang[i]))));
            giaTri(h, tienGon(c.optLong("doanhThu")), R.color.chu_chinh);
            LinearProgressIndicator p = h.findViewById(R.id.thanhTiLe);
            p.setVisibility(View.VISIBLE);
            p.setMax(1000);
            p.setProgress((int) (c.optLong("doanhThu") * 1000 / max));
        }
    }

    // ===== Dựng giao diện =====

    /** Thêm 1 hàng (icon, tiêu đề, mô tả) vào khung; có vạch ngăn với hàng trước. */
    private View hang(LinearLayout khung, @DrawableRes int icon, @ColorRes int mau, String tieuDe, String moTa) {
        if (khung.getChildCount() > 0) {
            View vach = new View(requireContext());
            vach.setBackgroundColor(mau(R.color.vien));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
            lp.setMarginStart(UiUtils.dp(requireContext(), 54));
            khung.addView(vach, lp);
        }
        View h = LayoutInflater.from(requireContext()).inflate(R.layout.item_qt_hang, khung, false);
        ImageView iv = h.findViewById(R.id.ivIcon);
        if (icon != 0) {
            iv.setImageResource(icon);
            UiUtils.toIcon(iv, mau);
        }
        ((TextView) h.findViewById(R.id.tvTieuDe)).setText(tieuDe);
        ((TextView) h.findViewById(R.id.tvMoTa)).setText(moTa);
        khung.addView(h);
        return h;
    }

    private void muiTen(View h, Runnable khiBam) {
        h.findViewById(R.id.ivMuiTen).setVisibility(View.VISIBLE);
        h.setBackgroundResource(nenBam());
        h.setOnClickListener(x -> khiBam.run());
    }

    private void giaTri(View h, String chu, @ColorRes int mau) {
        TextView tv = h.findViewById(R.id.tvGiaTri);
        tv.setVisibility(View.VISIBLE);
        tv.setText(chu);
        tv.setTextColor(mau(mau));
    }

    /** Chấm màu + nhãn + giá trị (chú thích của thanh tỉ lệ). khung = null: chỉ tạo, không thêm. */
    private LinearLayout chuThich(@Nullable LinearLayout khung, int mau, String nhan, String giaTri) {
        LinearLayout h = new LinearLayout(requireContext());
        h.setGravity(android.view.Gravity.CENTER_VERTICAL);
        int p = UiUtils.dp(requireContext(), 4);
        h.setPadding(0, p, p * 2, p);
        View cham = new View(requireContext());
        cham.setBackgroundResource(R.drawable.bg_tron);
        cham.setBackgroundTintList(ColorStateList.valueOf(mau));
        int c = UiUtils.dp(requireContext(), 10);
        h.addView(cham, new LinearLayout.LayoutParams(c, c));
        TextView tvNhan = new TextView(requireContext());
        tvNhan.setText(nhan);
        tvNhan.setTextSize(13);
        tvNhan.setTextColor(mau(R.color.chu_phu));
        tvNhan.setMaxLines(1);
        tvNhan.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lpNhan = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT,
                khung == null ? 0 : 1);
        if (khung == null) lpNhan.width = ViewGroup.LayoutParams.WRAP_CONTENT;
        lpNhan.setMarginStart(UiUtils.dp(requireContext(), 8));
        h.addView(tvNhan, lpNhan);
        TextView tvGt = new TextView(requireContext());
        tvGt.setText(khung == null ? "  " + giaTri : giaTri);
        tvGt.setTextSize(13);
        tvGt.setTextColor(mau(R.color.chu_chinh));
        tvGt.setTypeface(tvGt.getTypeface(), android.graphics.Typeface.BOLD);
        h.addView(tvGt);
        if (khung != null) khung.addView(h);
        return h;
    }

    private int nenBam() {
        android.util.TypedValue tv = new android.util.TypedValue();
        requireContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        return tv.resourceId;
    }

    private int mau(@ColorRes int m) {
        return UiUtils.mau(requireContext(), m);
    }

    // ===== Chữ =====

    /** % thay đổi so với kỳ trước; null khi kỳ trước = 0. */
    @Nullable
    static Integer phanTram(long nay, long truoc) {
        if (truoc <= 0) return null;
        return (int) Math.round((nay - truoc) * 100.0 / truoc);
    }

    /** 1.550.000 -> "1,55 tr"; 950.000 -> "950k"; 2.300.000.000 -> "2,3 tỷ". */
    static String tienGon(long v) {
        if (v >= 1_000_000_000L) return so(v / 1e9) + " tỷ";
        if (v >= 1_000_000L) return so(v / 1e6) + " tr";
        if (v >= 1_000L) return Math.round(v / 1e3) + "k";
        return v + "đ";
    }

    private static String so(double x) {
        String s = String.format(Locale.US, "%.2f", x).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.replace('.', ',');
    }

    /** "Quản trị viên" -> giữ nguyên; "Nguyễn Hoàng Phú" -> "Phú". */
    private static String tenGoi(String hoTen) {
        if (hoTen == null) return "";
        String[] tu = hoTen.trim().split("\\s+");
        return tu.length >= 3 && Character.isUpperCase(tu[1].charAt(0)) ? tu[tu.length - 1] : hoTen.trim();
    }
}
