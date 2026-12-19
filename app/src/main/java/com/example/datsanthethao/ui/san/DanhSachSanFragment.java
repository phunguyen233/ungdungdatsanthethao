package com.example.datsanthethao.ui.san;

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

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DanhMucDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.DanhMucSan;
import com.example.datsanthethao.ui.danhmuc.DanhMucSanActivity;
import com.example.datsanthethao.model.San;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

/**
 * NGƯỜI 1 – TAB SÂN: tìm theo tên/địa chỉ, lọc theo loại sân (chip), bấm 1 sân -> Chi tiết sân.
 */
public class DanhSachSanFragment extends BaseFragment {

    private EditText edtTimKiem;
    private ChipGroup nhomLoaiSan;
    private RecyclerView rvSan;
    private TextView tvDemSan;
    private View khungTrong;
    private SanDAO sanDAO;
    private DanhMucDAO danhMucDAO;
    /** null = tất cả loại */
    private String loaiDangLoc = null;
    /** Đánh số lần tải: gõ tìm kiếm liên tục thì chỉ hiện kết quả của lần gõ cuối. */
    private int lanTai = 0;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout keoLamMoi;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_danh_sach_san, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        sanDAO = new SanDAO(requireContext());
        danhMucDAO = new DanhMucDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        tvDemSan = v.findViewById(R.id.tvDemSan);
        nhomLoaiSan = v.findViewById(R.id.nhomLoaiSan);
        rvSan = v.findViewById(R.id.rvSan);
        khungTrong = v.findViewById(R.id.khungTrong);
        rvSan.setLayoutManager(new LinearLayoutManager(requireContext()));
        keoLamMoi = v.findViewById(R.id.lamMoiSan);
        ganKeoLamMoi(keoLamMoi);

        edtTimKiem = OTimKiem.gan(v.findViewById(R.id.oTimKiem), "Tìm theo tên hoặc địa chỉ sân", this::taiDanhSach);

        // Chip lọc loại sân: "Tất cả" + danh mục sân (vẽ lại mỗi lần tải danh mục)
        veChipLoc(DanhMucSan.daGhiNho());

        v.findViewById(R.id.fabThemSan).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), ThemSuaSanActivity.class)));

        // Cuộn xuống thì thu gọn nút "Thêm sân"
        com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton fab = v.findViewById(R.id.fabThemSan);
        rvSan.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView r, int dx, int dy) {
                if (dy > 6 && fab.isExtended()) fab.shrink();
                else if (dy < -6 && !fab.isExtended()) fab.extend();
            }
        });
    }

    private void veChipLoc(List<DanhMucSan> ds) {
        boolean conLoai = loaiDangLoc == null;
        for (DanhMucSan d : ds) conLoai |= d.getTen().equals(loaiDangLoc);
        if (!conLoai) loaiDangLoc = null; // danh mục đang lọc vừa bị xoá / đổi tên
        nhomLoaiSan.removeAllViews();
        themChip("Tất cả", null, loaiDangLoc == null);
        for (DanhMucSan d : ds) themChip(d.getTen(), d.getTen(), d.getTen().equals(loaiDangLoc));

        Chip quanLy = new Chip(requireContext());
        quanLy.setText("Danh mục");
        quanLy.setChipIconResource(R.drawable.ic_edit);
        quanLy.setChipIconVisible(true);
        quanLy.setCheckable(false);
        quanLy.setOnClickListener(x -> startActivity(new Intent(requireContext(), DanhMucSanActivity.class)));
        nhomLoaiSan.addView(quanLy);
    }

    private void themChip(String chu, String loai, boolean chon) {
        Chip chip = new Chip(requireContext());
        chip.setText(chu);
        chip.setCheckable(true);
        chip.setChecked(chon);
        chip.setOnClickListener(x -> {
            loaiDangLoc = loai;
            taiDanhSach();
        });
        nhomLoaiSan.addView(chip);
    }

    @Override
    protected void lamMoi() {
        // Tải danh mục trước (để tô icon/màu đúng), rồi mới tải danh sách sân
        ChayNen.chay(this, danhMucDAO::layTatCa, ds -> {
            veChipLoc(ds);
            taiDanhSach();
        }, loi -> taiDanhSach());
    }

    private void taiDanhSach() {
        if (rvSan == null) return;
        String tuKhoa = edtTimKiem.getText().toString().trim();
        String loai = loaiDangLoc;
        int lan = ++lanTai;
        if (rvSan.getAdapter() == null) { // lần đầu: hiện khung xương trong lúc chờ máy chủ
            rvSan.setAdapter(KhungXuong.adapter(5));
            khungTrong.setVisibility(View.GONE);
        }
        ChayNen.chay(this, () -> new Object[]{sanDAO.timKiem(tuKhoa, loai), sanDAO.demSoSan()}, kq -> {
            if (lan != lanTai) return; // đã có lần tải mới hơn
            keoLamMoi.setRefreshing(false);
            @SuppressWarnings("unchecked")
            List<San> ds = (List<San>) kq[0];
            hienDanhSach(ds, (int) kq[1], tuKhoa, loai);
        }, loi -> loiTai(keoLamMoi, loi));
    }

    private void hienDanhSach(List<San> ds, int soSan, String tuKhoa, String loaiDangLoc) {
        tvDemSan.setText(soSan + " sân đang quản lý"
                + (tuKhoa.isEmpty() && loaiDangLoc == null ? "" : " · tìm thấy " + ds.size()));

        KhungXuong.ganDuLieu(rvSan, new SanAdapter(requireContext(), ds, san -> {
            Intent i = new Intent(requireContext(), ChiTietSanActivity.class);
            i.putExtra(Constants.EXTRA_SAN_ID, san.getId());
            startActivity(i);
        }));

        boolean coLoc = !tuKhoa.isEmpty() || loaiDangLoc != null;
        OTimKiem.hienTrong(khungTrong, ds.isEmpty(), coLoc ? R.drawable.ic_search : R.drawable.ic_san,
                coLoc ? "Không tìm thấy sân phù hợp" : "Chưa có sân nào",
                coLoc ? "Thử từ khoá khác hoặc chọn loại sân khác" : "Bấm \"Thêm sân\" để tạo sân đầu tiên");
    }
}
