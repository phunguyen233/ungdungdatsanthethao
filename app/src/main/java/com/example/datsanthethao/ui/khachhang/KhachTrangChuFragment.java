package com.example.datsanthethao.ui.khachhang;

import android.content.Intent;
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
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DanhMucDAO;
import com.example.datsanthethao.data.KhachHangDAO;
import com.example.datsanthethao.model.CoSo;
import com.example.datsanthethao.model.DanhMucSan;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.model.TaiKhoan;
import com.example.datsanthethao.ui.san.SanAdapter;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

/** Khách hàng – Trang chủ: tìm sân trên mọi cơ sở đã duyệt; lọc theo từ khoá, danh mục, cơ sở. */
public class KhachTrangChuFragment extends BaseFragment {

    private KhachHangDAO dao;
    private DanhMucDAO danhMucDAO;
    private TextView tvLoiChao, tvDemSan;
    private EditText edtTimKiem;
    private ChipGroup nhomDanhMuc, nhomCoSo;
    private RecyclerView rvSan;
    private View khungTrong;
    private SwipeRefreshLayout keoLamMoi;
    private long danhMucLoc, coSoLoc;
    private int lanTai;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_kh_trang_chu, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        dao = new KhachHangDAO(requireContext());
        danhMucDAO = new DanhMucDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        tvLoiChao = v.findViewById(R.id.tvLoiChao);
        tvDemSan = v.findViewById(R.id.tvDemSan);
        nhomDanhMuc = v.findViewById(R.id.nhomDanhMuc);
        nhomCoSo = v.findViewById(R.id.nhomCoSo);
        rvSan = v.findViewById(R.id.rvSan);
        khungTrong = v.findViewById(R.id.khungTrong);
        rvSan.setLayoutManager(new LinearLayoutManager(requireContext()));
        keoLamMoi = v.findViewById(R.id.lamMoiSan);
        ganKeoLamMoi(keoLamMoi);
        edtTimKiem = OTimKiem.gan(v.findViewById(R.id.oTimKiem), "Tên sân, cơ sở hoặc khu vực", this::taiSan);
    }

    @Override
    protected void lamMoi() {
        TaiKhoan tk = PhienDangNhap.layTaiKhoan(requireContext());
        tvLoiChao.setText(UiUtils.loiChao() + (tk == null ? "" : ", " + tk.getHoTen()) + " 👋");
        // Danh mục + cơ sở cho bộ lọc, rồi danh sách sân
        ChayNen.chay(this, () -> new Object[]{danhMucDAO.layTatCa(), dao.layCoSo()}, kq -> {
            @SuppressWarnings("unchecked")
            List<DanhMucSan> dm = (List<DanhMucSan>) kq[0];
            @SuppressWarnings("unchecked")
            List<CoSo> cs = (List<CoSo>) kq[1];
            veChipDanhMuc(dm);
            veChipCoSo(cs);
            taiSan();
        }, loi -> loiTai(keoLamMoi, loi));
    }

    private void veChipDanhMuc(List<DanhMucSan> ds) {
        boolean con = danhMucLoc == 0;
        for (DanhMucSan d : ds) con |= d.getId() == danhMucLoc;
        if (!con) danhMucLoc = 0;
        nhomDanhMuc.removeAllViews();
        themChip(nhomDanhMuc, "Tất cả môn", 0, 0, danhMucLoc == 0, true);
        for (DanhMucSan d : ds) {
            Chip c = themChip(nhomDanhMuc, d.getTen(), d.getId(), 0, d.getId() == danhMucLoc, true);
            c.setChipIconResource(UiUtils.iconTheoBieuTuong(d.getBieuTuong()));
            c.setChipIconTint(new android.content.res.ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{UiUtils.mau(requireContext(), R.color.white),
                            UiUtils.mau(requireContext(), UiUtils.mauTheoMa(d.getMau()))}));
            c.setChipIconVisible(true);
        }
    }

    private void veChipCoSo(List<CoSo> ds) {
        boolean con = coSoLoc == 0;
        for (CoSo c : ds) con |= c.getId() == coSoLoc;
        if (!con) coSoLoc = 0;
        nhomCoSo.removeAllViews();
        themChip(nhomCoSo, "Mọi cơ sở (" + ds.size() + ")", 0, 0, coSoLoc == 0, false);
        for (CoSo c : ds) themChip(nhomCoSo, c.getTen(), 0, c.getId(), c.getId() == coSoLoc, false);
    }

    private Chip themChip(ChipGroup nhom, String chu, long dmId, long csId, boolean chon, boolean laDanhMuc) {
        Chip chip = new Chip(requireContext());
        chip.setText(chu);
        chip.setCheckable(true);
        chip.setChecked(chon);
        chip.setCheckedIconVisible(false);
        chip.setOnClickListener(x -> {
            if (laDanhMuc) danhMucLoc = dmId;
            else coSoLoc = csId;
            taiSan();
        });
        nhom.addView(chip);
        return chip;
    }

    private void taiSan() {
        if (rvSan == null) return;
        String tuKhoa = edtTimKiem.getText().toString().trim();
        long dm = danhMucLoc, cs = coSoLoc;
        int lan = ++lanTai;
        if (rvSan.getAdapter() == null) {
            rvSan.setAdapter(KhungXuong.adapter(5));
            khungTrong.setVisibility(View.GONE);
        }
        ChayNen.chay(this, () -> dao.timSan(tuKhoa, dm, cs, 0, 0), ds -> {
            if (lan != lanTai) return;
            keoLamMoi.setRefreshing(false);
            boolean coLoc = !tuKhoa.isEmpty() || dm > 0 || cs > 0;
            tvDemSan.setText(coLoc ? "Tìm thấy " + ds.size() + " sân" : ds.size() + " sân đang nhận đặt");
            KhungXuong.ganDuLieu(rvSan, new SanAdapter(requireContext(), ds, this::moSan).cheDoKhach());
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), coLoc ? R.drawable.ic_search : R.drawable.ic_san,
                    coLoc ? "Không có sân phù hợp" : "Chưa có sân nào nhận đặt",
                    coLoc ? "Thử từ khoá khác hoặc bỏ bớt bộ lọc" : "Các cơ sở sẽ sớm cập nhật sân, quay lại sau nhé");
        }, loi -> loiTai(keoLamMoi, loi));
    }

    private void moSan(San s) {
        Intent i = new Intent(requireContext(), KhachDatSanActivity.class);
        i.putExtra(Constants.EXTRA_SAN_ID, s.getId());
        startActivity(i);
    }
}
