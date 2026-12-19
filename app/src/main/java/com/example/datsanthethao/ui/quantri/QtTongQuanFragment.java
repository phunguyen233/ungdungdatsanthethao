package com.example.datsanthethao.ui.quantri;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.QuanTriDAO;
import com.example.datsanthethao.model.TaiKhoan;

import org.json.JSONObject;

/** Super Admin – số liệu toàn nền tảng: người dùng, chủ sân, cơ sở, sân, đơn, doanh thu (đơn hợp lệ). */
public class QtTongQuanFragment extends BaseFragment {

    private QuanTriDAO dao;
    private SwipeRefreshLayout keo;
    private GridLayout luoi;
    private TextView tvChoDuyet, tvLoiChao;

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
        luoi = v.findViewById(R.id.luoiSoLieu);
        tvChoDuyet = v.findViewById(R.id.tvChoDuyet);
        tvLoiChao = v.findViewById(R.id.tvLoiChao);
        tvChoDuyet.setOnClickListener(x -> ((QuanTriActivity) requireActivity()).moChuSanChoDuyet());
    }

    @Override
    protected void lamMoi() {
        TaiKhoan tk = PhienDangNhap.layTaiKhoan(requireContext());
        tvLoiChao.setText(UiUtils.loiChao() + (tk == null ? "" : ", " + tk.getHoTen()));
        ChayNen.chay(this, dao::tongQuan, this::hien, loi -> loiTai(keo, loi));
    }

    private void hien(JSONObject o) {
        keo.setRefreshing(false);
        int choDuyet = o.optInt("soChoDuyet");
        tvChoDuyet.setVisibility(choDuyet > 0 ? View.VISIBLE : View.GONE);
        tvChoDuyet.setText("⏳ " + choDuyet + " chủ sân đang chờ duyệt · bấm để xem");
        luoi.removeAllViews();
        o_(R.drawable.ic_person, R.color.xanh_duong, String.valueOf(o.optInt("soKhach")), "Khách hàng");
        o_(R.drawable.ic_shield, R.color.tim, o.optInt("soChuSanDaDuyet") + "/" + o.optInt("soChuSan"), "Chủ sân đã duyệt");
        o_(R.drawable.ic_hourglass, R.color.cam, String.valueOf(choDuyet), "Chủ sân chờ duyệt");
        o_(R.drawable.ic_san, R.color.xanh_chinh, String.valueOf(o.optInt("soCoSo")), "Cơ sở");
        o_(R.drawable.ic_lock, R.color.mau_do, String.valueOf(o.optInt("soCoSoBiKhoa")), "Cơ sở bị khoá");
        o_(R.drawable.ic_bong, R.color.xanh_ngoc, String.valueOf(o.optInt("soSan")), "Sân");
        o_(R.drawable.ic_lock, R.color.mau_do, String.valueOf(o.optInt("soBiKhoa")), "Tài khoản bị khoá");
        o_(R.drawable.ic_receipt, R.color.xanh_duong, String.valueOf(o.optInt("soDon")), "Đơn đặt");
        o_(R.drawable.ic_calendar, R.color.hong, String.valueOf(o.optInt("soDonQuaApp")), "Đơn khách đặt qua app");
        o_(R.drawable.ic_money, R.color.xanh_chinh, FormatUtils.tien(o.optLong("doanhThu")), "Doanh thu đơn hợp lệ");
    }

    /** 1 ô số liệu (2 cột). */
    private void o_(int icon, int mau, String so, String nhan) {
        LinearLayout o = new LinearLayout(requireContext());
        o.setOrientation(LinearLayout.VERTICAL);
        o.setBackgroundResource(R.drawable.bg_the);
        int p = UiUtils.dp(requireContext(), 14);
        o.setPadding(p, p, p, p);
        ImageView iv = new ImageView(requireContext());
        iv.setImageResource(icon);
        iv.setBackgroundResource(R.drawable.bg_bo_goc_12);
        int pi = UiUtils.dp(requireContext(), 8);
        iv.setPadding(pi, pi, pi, pi);
        UiUtils.toIcon(iv, mau);
        o.addView(iv, new LinearLayout.LayoutParams(UiUtils.dp(requireContext(), 38), UiUtils.dp(requireContext(), 38)));
        TextView tvSo = new TextView(requireContext());
        tvSo.setText(so);
        tvSo.setTextSize(20);
        tvSo.setTypeface(tvSo.getTypeface(), android.graphics.Typeface.BOLD);
        tvSo.setTextColor(UiUtils.mau(requireContext(), R.color.chu_chinh));
        tvSo.setPadding(0, UiUtils.dp(requireContext(), 8), 0, 0);
        o.addView(tvSo);
        TextView tvNhan = new TextView(requireContext());
        tvNhan.setText(nhan);
        tvNhan.setTextSize(12);
        tvNhan.setTextColor(UiUtils.mau(requireContext(), R.color.chu_phu));
        o.addView(tvNhan);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED),
                GridLayout.spec(GridLayout.UNDEFINED, 1f));
        lp.width = 0;
        int m = UiUtils.dp(requireContext(), 5);
        lp.setMargins(m, m, m, m);
        luoi.addView(o, lp);
    }
}
