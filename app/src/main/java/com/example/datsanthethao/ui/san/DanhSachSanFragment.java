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
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.SanDAO;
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
    /** null = tất cả loại */
    private String loaiDangLoc = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_danh_sach_san, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        sanDAO = new SanDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        tvDemSan = v.findViewById(R.id.tvDemSan);
        nhomLoaiSan = v.findViewById(R.id.nhomLoaiSan);
        rvSan = v.findViewById(R.id.rvSan);
        khungTrong = v.findViewById(R.id.khungTrong);
        rvSan.setLayoutManager(new LinearLayoutManager(requireContext()));

        edtTimKiem = OTimKiem.gan(v.findViewById(R.id.oTimKiem), "Tìm theo tên hoặc địa chỉ sân", this::taiDanhSach);

        // Chip lọc loại sân: "Tất cả" + Constants.LOAI_SAN
        themChip("Tất cả", null, true);
        for (String loai : Constants.LOAI_SAN) themChip(loai, loai, false);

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
        taiDanhSach();
    }

    private void taiDanhSach() {
        if (rvSan == null) return;
        String tuKhoa = edtTimKiem.getText().toString().trim();
        List<San> ds = sanDAO.timKiem(tuKhoa, loaiDangLoc);

        tvDemSan.setText(sanDAO.demSoSan() + " sân đang quản lý"
                + (tuKhoa.isEmpty() && loaiDangLoc == null ? "" : " · tìm thấy " + ds.size()));

        rvSan.setAdapter(new SanAdapter(requireContext(), ds, san -> {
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
