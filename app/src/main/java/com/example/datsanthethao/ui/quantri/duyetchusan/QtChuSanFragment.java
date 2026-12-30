package com.example.datsanthethao.ui.quantri.duyetchusan;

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
import com.example.datsanthethao.ui.quantri.adapter.TheQt;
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

    /** 1 thẻ / chủ sân: ảnh chữ cái, liên hệ, số cơ sở / sân, từng cơ sở và trạng thái, nút duyệt / từ chối. */
    private class Adapter extends RecyclerView.Adapter<TheQt> {
        private final List<TaiKhoan> ds;

        Adapter(List<TaiKhoan> ds) {
            this.ds = ds;
        }

        @NonNull
        @Override
        public TheQt onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return TheQt.tao(p);
        }

        @Override
        public void onBindViewHolder(@NonNull TheQt h, int i) {
            TaiKhoan t = ds.get(i);
            String tt = t.getTrangThaiChu();
            h.datLai();
            h.anhChu(t.getHoTen());
            h.ivKhoa.setVisibility(t.isBiKhoa() ? View.VISIBLE : View.GONE);
            h.tieuDe(t.getHoTen(), t.getSdt() + (t.getEmail() == null ? "" : " · " + t.getEmail()));
            h.trangThai(Constants.tenTrangThaiChu(tt), UiUtils.mauTrangThaiChu(tt));
            List<CoSo> cs = t.getDsCoSo();
            h.chip(R.drawable.ic_san, cs.size() + " cơ sở");
            h.chip(R.drawable.ic_bong, t.getSoSan() + " sân");
            for (CoSo c : cs) {
                boolean khoa = Constants.CO_SO_BI_KHOA.equals(c.getTrangThai());
                h.thongTin(c.getTen(), c.getDiaChi(), khoa ? "Bị khoá" : c.isTamNgung() ? "Tạm ngừng"
                        : c.getSoSan() + " sân", khoa ? R.color.mau_do : c.isTamNgung() ? R.color.cam : R.color.chu_phu, true);
            }
            if (cs.isEmpty()) h.thongTin("Chưa có cơ sở nào", null);
            if (Constants.CHU_TU_CHOI.equals(tt) && t.getLyDoChu() != null) h.lyDo("Lý do từ chối: " + t.getLyDoChu());
            if (t.getNgayTao() != null) h.chan("Đăng ký " + TheQt.thoiGian(t.getNgayTao()).toLowerCase());
            if (!cs.isEmpty()) h.itemView.setOnClickListener(x -> moCoSo(t));
            if (Constants.CHU_CHO_DUYET.equals(tt)) {
                h.nutPhu("Từ chối", R.color.mau_do, () -> HopThoaiLyDo.hoi(requireContext(), "Từ chối " + t.getHoTen(),
                        "Chủ sân sẽ thấy lý do. Khách không thấy sân của chủ sân này.", "Lý do từ chối", "Từ chối", true,
                        lyDo -> xuLy(t, Constants.CHU_TU_CHOI, lyDo)));
                h.nutChinh("Duyệt", R.color.xanh_chinh, () -> xuLy(t, Constants.CHU_DA_DUYET, null));
            } else if (Constants.CHU_TU_CHOI.equals(tt)) {
                h.nutChinh("Duyệt lại", R.color.xanh_chinh, () -> xuLy(t, Constants.CHU_DA_DUYET, null));
            } else if (!cs.isEmpty()) {
                h.nutPhu("Khoá / mở khoá cơ sở", R.color.chu_chinh, () -> moCoSo(t));
            }
        }

        @Override
        public int getItemCount() {
            return ds.size();
        }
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
