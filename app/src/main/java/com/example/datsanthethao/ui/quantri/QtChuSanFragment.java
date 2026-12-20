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
import com.example.datsanthethao.model.TaiKhoan;
import com.example.datsanthethao.ui.coso.CoSoAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/**
 * Super Admin – Chủ sân: duyệt / từ chối TÀI KHOẢN chủ sân (1 lần). Chủ sân đã duyệt tự thêm bao nhiêu cơ sở cũng được;
 * Super Admin xem các cơ sở của từng chủ và khoá / mở khoá từng cơ sở khi cần. Mặc định xem chủ sân chờ duyệt.
 */
public class QtChuSanFragment extends BaseFragment {

    private static final String[] LOC = {Constants.CHU_CHO_DUYET, Constants.CHU_DA_DUYET, Constants.CHU_TU_CHOI, null};

    private QuanTriDAO dao;
    private SwipeRefreshLayout keo;
    private RecyclerView rv;
    private View khungTrong;
    private TextView tvDem;
    private ChipGroup nhomLoc;
    private EditText edtTim;
    private String loc = Constants.CHU_CHO_DUYET;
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
        ((TextView) v.findViewById(R.id.tvTieuDe)).setText("Chủ sân");
        tvDem = v.findViewById(R.id.tvDem);
        keo = v.findViewById(R.id.lamMoi);
        ganKeoLamMoi(keo);
        rv = v.findViewById(R.id.rvDanhSach);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        khungTrong = v.findViewById(R.id.khungTrong);
        nhomLoc = v.findViewById(R.id.nhomLoc);
        edtTim = OTimKiem.gan(v.findViewById(R.id.oTimKiem), "Tên, SĐT chủ sân hoặc tên / địa chỉ cơ sở", this::lamMoi);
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
            c.setText(ma == null ? "Tất cả" : Constants.tenTrangThaiChu(ma));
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
        ChayNen.chay(this, () -> dao.dsChuSan(tt, tu), ds -> {
            if (lan != lanTai) return;
            keo.setRefreshing(false);
            tvDem.setText(ds.size() + " chủ sân" + (tt == null ? "" : " · " + Constants.tenTrangThaiChu(tt).toLowerCase()));
            KhungXuong.ganDuLieu(rv, new Adapter(ds));
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_shield,
                    Constants.CHU_CHO_DUYET.equals(tt) ? "Không có chủ sân nào chờ duyệt" : "Không có chủ sân phù hợp",
                    "Kéo xuống để tải lại");
        }, loi -> loiTai(keo, loi));
    }

    /** 1 thẻ / chủ sân (dùng lại giao diện thẻ cơ sở): tên, liên hệ, các cơ sở, nút duyệt / từ chối. */
    private class Adapter extends RecyclerView.Adapter<CoSoAdapter.VH> {
        private final List<TaiKhoan> ds;

        Adapter(List<TaiKhoan> ds) {
            this.ds = ds;
        }

        @NonNull
        @Override
        public CoSoAdapter.VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new CoSoAdapter.VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_co_so, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull CoSoAdapter.VH h, int i) {
            TaiKhoan t = ds.get(i);
            String tt = t.getTrangThaiChu();
            h.tvTen.setText(t.getHoTen());
            h.tvDiaChi.setText(t.getSdt() + (t.getEmail() == null ? "" : " · " + t.getEmail()));
            UiUtils.toNhan(h.tvTrangThai, Constants.tenTrangThaiChu(tt), UiUtils.mauTrangThaiChu(tt));
            h.ivIcon.setImageResource(R.drawable.ic_shield);
            UiUtils.toIcon(h.ivIcon, UiUtils.mauTrangThaiChu(tt));
            h.tvPhu.setText(moTaCoSo(t));
            boolean coLyDo = Constants.CHU_TU_CHOI.equals(tt) && t.getLyDoChu() != null;
            h.tvLyDo.setVisibility(coLyDo ? View.VISIBLE : View.GONE);
            if (coLyDo) h.tvLyDo.setText("Lý do từ chối: " + t.getLyDoChu());
            h.swTamNgung.setVisibility(View.GONE);
            h.btnChinh.setVisibility(View.GONE);
            h.btnPhu.setVisibility(View.GONE);
            h.itemView.setOnClickListener(x -> moCoSo(t));
            if (!Constants.CHU_DA_DUYET.equals(tt)) {
                nut(h.btnChinh, "Duyệt", R.color.xanh_chinh, () -> xuLy(t, Constants.CHU_DA_DUYET, null));
            }
            if (Constants.CHU_CHO_DUYET.equals(tt)) {
                nut(h.btnPhu, "Từ chối", R.color.mau_do, () -> HopThoaiLyDo.hoi(requireContext(), "Từ chối " + t.getHoTen(),
                        "Chủ sân sẽ thấy lý do. Khách không thấy sân của chủ sân này.", "Lý do từ chối", "Từ chối", true,
                        lyDo -> xuLy(t, Constants.CHU_TU_CHOI, lyDo)));
            } else if (!t.getDsCoSo().isEmpty()) {
                nut(h.btnPhu, "Cơ sở (" + t.getDsCoSo().size() + ")", R.color.xanh_duong, () -> moCoSo(t));
            }
        }

        @Override
        public int getItemCount() {
            return ds.size();
        }
    }

    private static String moTaCoSo(TaiKhoan t) {
        List<CoSo> cs = t.getDsCoSo();
        if (cs.isEmpty()) return "Chưa có cơ sở nào";
        StringBuilder sb = new StringBuilder(cs.size() + " cơ sở · " + t.getSoSan() + " sân");
        for (CoSo c : cs) {
            sb.append("\n• ").append(c.getTen()).append(" – ").append(c.getDiaChi())
                    .append(" (").append(c.getSoSan()).append(" sân)");
            if (Constants.CO_SO_BI_KHOA.equals(c.getTrangThai())) sb.append(" · BỊ KHOÁ");
            else if (c.isTamNgung()) sb.append(" · tạm ngừng");
        }
        return sb.toString();
    }

    /** Danh sách cơ sở của 1 chủ sân: bấm 1 cơ sở để khoá / mở khoá. */
    private void moCoSo(TaiKhoan t) {
        List<CoSo> cs = t.getDsCoSo();
        if (cs.isEmpty()) {
            thongBao(t.getHoTen() + " chưa có cơ sở nào");
            return;
        }
        String[] ten = new String[cs.size()];
        for (int i = 0; i < cs.size(); i++) {
            CoSo c = cs.get(i);
            ten[i] = c.getTen() + " · " + c.getSoSan() + " sân"
                    + (Constants.CO_SO_BI_KHOA.equals(c.getTrangThai()) ? " · BỊ KHOÁ (bấm để mở khoá)" : " · bấm để khoá");
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cơ sở của " + t.getHoTen())
                .setItems(ten, (d, i) -> khoaHayMo(cs.get(i)))
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void khoaHayMo(CoSo c) {
        if (Constants.CO_SO_BI_KHOA.equals(c.getTrangThai())) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Mở khoá " + c.getTen() + "?")
                    .setMessage("Sân của cơ sở sẽ hiện lại với khách.")
                    .setPositiveButton("Mở khoá", (d, w) -> xuLyCoSo(c, Constants.CO_SO_HOAT_DONG, null))
                    .setNegativeButton("Huỷ", null)
                    .show();
        } else {
            HopThoaiLyDo.hoi(requireContext(), "Khoá " + c.getTen(),
                    "Sân của cơ sở sẽ ẩn với khách, khách không đặt mới được. Các cơ sở khác của chủ sân vẫn hoạt động.",
                    "Lý do khoá", "Khoá", true, lyDo -> xuLyCoSo(c, Constants.CO_SO_BI_KHOA, lyDo));
        }
    }

    private void nut(MaterialButton b, String chu, int mau, Runnable khiBam) {
        b.setVisibility(View.VISIBLE);
        b.setText(chu);
        b.setTextColor(UiUtils.mau(requireContext(), mau));
        b.setOnClickListener(x -> khiBam.run());
    }

    private void xuLy(TaiKhoan t, String trangThai, String lyDo) {
        ChayNen.chay(this, () -> {
            dao.xuLyChuSan(t.getId(), trangThai, lyDo);
            return true;
        }, ok -> {
            thongBao(t.getHoTen() + ": " + Constants.tenTrangThaiChu(trangThai).toLowerCase());
            lamMoi();
        }, this::thongBao);
    }

    private void xuLyCoSo(CoSo c, String trangThai, String lyDo) {
        ChayNen.chay(this, () -> {
            dao.xuLyCoSo(c.getId(), trangThai, lyDo);
            return true;
        }, ok -> {
            thongBao(c.getTen() + (Constants.CO_SO_BI_KHOA.equals(trangThai) ? ": đã khoá" : ": đã mở khoá"));
            lamMoi();
        }, this::thongBao);
    }
}
