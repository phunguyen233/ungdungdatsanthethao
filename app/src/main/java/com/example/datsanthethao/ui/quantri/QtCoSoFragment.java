package com.example.datsanthethao.ui.quantri;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.HopThoaiLyDo;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.QuanTriDAO;
import com.example.datsanthethao.model.CoSo;
import com.example.datsanthethao.ui.coso.CoSoAdapter;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Super Admin – duyệt / từ chối / khoá / mở khoá cơ sở. Mặc định xem cơ sở chờ duyệt. */
public class QtCoSoFragment extends BaseFragment {

    private static final String[] LOC = {Constants.CO_SO_CHO_DUYET, Constants.CO_SO_DA_DUYET,
            Constants.CO_SO_TU_CHOI, Constants.CO_SO_BI_KHOA, null};

    private QuanTriDAO dao;
    private SwipeRefreshLayout keo;
    private RecyclerView rv;
    private View khungTrong;
    private TextView tvDem;
    private ChipGroup nhomLoc;
    private EditText edtTim;
    private String loc = Constants.CO_SO_CHO_DUYET;
    private int lanTai;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_qt_danh_sach, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        dao = new QuanTriDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        ((TextView) v.findViewById(R.id.tvTieuDe)).setText("Cơ sở kinh doanh");
        tvDem = v.findViewById(R.id.tvDem);
        keo = v.findViewById(R.id.lamMoi);
        ganKeoLamMoi(keo);
        rv = v.findViewById(R.id.rvDanhSach);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        khungTrong = v.findViewById(R.id.khungTrong);
        nhomLoc = v.findViewById(R.id.nhomLoc);
        edtTim = OTimKiem.gan(v.findViewById(R.id.oTimKiem), "Tên, địa chỉ cơ sở hoặc chủ sân", this::lamMoi);
        veChip();
    }

    /** Gọi trước khi mở tab (vd từ Tổng quan). */
    public void datLoc(String trangThai) {
        loc = trangThai;
        if (nhomLoc != null) veChip();
    }

    private void veChip() {
        nhomLoc.removeAllViews();
        for (String ma : LOC) {
            Chip c = new Chip(requireContext());
            c.setText(ma == null ? "Tất cả" : Constants.tenTrangThaiCoSo(ma));
            c.setCheckable(true);
            c.setCheckedIconVisible(false);
            c.setChecked(ma == null ? loc == null : ma.equals(loc));
            c.setOnClickListener(x -> {
                loc = ma;
                lamMoi();
            });
            nhomLoc.addView(c);
        }
    }

    @Override
    protected void lamMoi() {
        if (rv == null) return;
        String tt = loc, tu = edtTim.getText().toString();
        int lan = ++lanTai;
        if (rv.getAdapter() == null) rv.setAdapter(KhungXuong.adapter(4));
        ChayNen.chay(this, () -> dao.dsCoSo(tt, tu), ds -> {
            if (lan != lanTai) return;
            keo.setRefreshing(false);
            tvDem.setText(ds.size() + " cơ sở" + (tt == null ? "" : " · " + Constants.tenTrangThaiCoSo(tt).toLowerCase()));
            KhungXuong.ganDuLieu(rv, new CoSoAdapter(ds, this::ganNut));
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_san,
                    Constants.CO_SO_CHO_DUYET.equals(tt) ? "Không có cơ sở nào chờ duyệt" : "Không có cơ sở phù hợp",
                    "Kéo xuống để tải lại");
        }, loi -> loiTai(keo, loi));
    }

    private void ganNut(CoSoAdapter.VH h, CoSo c) {
        h.tvPhu.setText("Chủ sân: " + c.getTenChu() + " · " + c.getSdtChu()
                + (c.getEmailChu() == null ? "" : "\n" + c.getEmailChu())
                + "\n" + c.getSoSan() + " sân" + (c.isTamNgung() ? " · đang tạm ngừng" : "")
                + (c.getSdt().isEmpty() ? "" : " · ĐT cơ sở " + c.getSdt()));
        String tt = c.getTrangThai();
        if (Constants.CO_SO_CHO_DUYET.equals(tt) || Constants.CO_SO_TU_CHOI.equals(tt)) {
            nut(h.btnChinh, "Duyệt", R.color.xanh_chinh, () -> xuLy(c, Constants.CO_SO_DA_DUYET, null));
        }
        if (Constants.CO_SO_CHO_DUYET.equals(tt)) {
            nut(h.btnPhu, "Từ chối", R.color.mau_do, () -> HopThoaiLyDo.hoi(requireContext(), "Từ chối " + c.getTen(),
                    "Chủ sân sẽ thấy lý do và có thể sửa rồi gửi duyệt lại.", "Lý do từ chối", "Từ chối", true,
                    lyDo -> xuLy(c, Constants.CO_SO_TU_CHOI, lyDo)));
        } else if (Constants.CO_SO_DA_DUYET.equals(tt)) {
            nut(h.btnPhu, "Khoá cơ sở", R.color.mau_do, () -> HopThoaiLyDo.hoi(requireContext(), "Khoá " + c.getTen(),
                    "Sân của cơ sở sẽ ẩn với khách, khách không đặt mới được.", "Lý do khoá", "Khoá", true,
                    lyDo -> xuLy(c, Constants.CO_SO_BI_KHOA, lyDo)));
        } else if (Constants.CO_SO_BI_KHOA.equals(tt)) {
            nut(h.btnChinh, "Mở khoá", R.color.xanh_chinh, () -> new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Mở khoá " + c.getTen() + "?")
                    .setMessage("Cơ sở sẽ được duyệt lại và hiện với khách.")
                    .setPositiveButton("Mở khoá", (d, w) -> xuLy(c, Constants.CO_SO_DA_DUYET, null))
                    .setNegativeButton("Huỷ", null)
                    .show());
        }
    }

    private void nut(com.google.android.material.button.MaterialButton b, String chu, int mau, Runnable khiBam) {
        b.setVisibility(View.VISIBLE);
        b.setText(chu);
        b.setTextColor(UiUtils.mau(requireContext(), mau));
        b.setOnClickListener(x -> khiBam.run());
    }

    private void xuLy(CoSo c, String trangThai, String lyDo) {
        ChayNen.chay(this, () -> {
            dao.xuLyCoSo(c.getId(), trangThai, lyDo);
            return true;
        }, ok -> {
            thongBao(c.getTen() + ": " + Constants.tenTrangThaiCoSo(trangThai).toLowerCase());
            lamMoi();
        }, this::thongBao);
    }
}
