package com.example.datsanthethao.ui.chusan.san;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DatSanDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.chusan.dondat.DatSanActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class ChiTietSanActivity extends BaseActivity {

    private TextView tvTenSan, tvTrangThai, tvLoaiSan, tvGiaThue, tvDiaChi, tvMoTa, tvGioMoCua, tvLichTrong;
    private ImageView ivLoai, ivLoaiNen;
    private View khungHero;
    private ChipGroup nhomLichHomNay;
    private Button btnDatSanNay;
    private SanDAO sanDAO;
    private long sanId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_san);
        datTieuDe("Chi tiết sân", true);

        sanDAO = new SanDAO(this);
        sanId = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);

        tvTenSan = findViewById(R.id.tvTenSan);
        tvTrangThai = findViewById(R.id.tvTrangThai);
        tvLoaiSan = findViewById(R.id.tvLoaiSan);
        tvGiaThue = findViewById(R.id.tvGiaThue);
        tvDiaChi = findViewById(R.id.tvDiaChi);
        tvMoTa = findViewById(R.id.tvMoTa);
        tvGioMoCua = findViewById(R.id.tvGioMoCua);
        tvLichTrong = findViewById(R.id.tvLichTrong);
        ivLoai = findViewById(R.id.ivLoai);
        ivLoaiNen = findViewById(R.id.ivLoaiNen);
        khungHero = findViewById(R.id.khungHero);
        nhomLichHomNay = findViewById(R.id.nhomLichHomNay);
        btnDatSanNay = findViewById(R.id.btnDatSanNay);

        tvLichTrong.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_check_circle_nho, 0, 0, 0);

        findViewById(R.id.btnSua).setOnClickListener(v -> {
            Intent i = new Intent(this, ThemSuaSanActivity.class);
            i.putExtra(Constants.EXTRA_SAN_ID, sanId);
            startActivity(i);
        });

        findViewById(R.id.btnXoa).setOnClickListener(v -> xoaSan());

        // ===== TÍCH HỢP: sang Phân hệ 2, chọn sẵn sân này =====
        btnDatSanNay.setOnClickListener(v -> {
            Intent i = new Intent(this, DatSanActivity.class);
            i.putExtra(Constants.EXTRA_SAN_ID, sanId);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        String homNay = FormatUtils.homNay();
        ChayNen.chay(this, () -> new Object[]{sanDAO.layTheoId(sanId), new DatSanDAO(this).layLichDaDat(sanId, homNay)},
                kq -> {
                    if (kq[0] == null) {
                        finish();
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<DonDat> lich = (List<DonDat>) kq[1];
                    hienSan((San) kq[0], lich);
                });
    }

    private void hienSan(San san, List<DonDat> lichHomNay) {

        tvTenSan.setText(san.getTenSan());
        tvLoaiSan.setText(san.getLoaiSan());
        tvGiaThue.setText(FormatUtils.tien(san.getGiaThue()) + "/giờ");
        tvGioMoCua.setText(san.getGioMoCua() + " – " + san.getGioDongCua());
        if (san.coGioVang()) {
            String chinh = FormatUtils.tien(san.getGiaThue()) + "/giờ";
            android.text.SpannableString sp = new android.text.SpannableString(chinh + "\nGiờ vàng "
                    + FormatUtils.tien(san.getGiaGioVang()) + " · " + san.moTaGioVang());
            sp.setSpan(new android.text.style.RelativeSizeSpan(0.6f), chinh.length(), sp.length(), 0);
            sp.setSpan(new android.text.style.ForegroundColorSpan(UiUtils.mau(this, R.color.cam)), chinh.length(), sp.length(), 0);
            tvGiaThue.setText(sp);
        }
        tvDiaChi.setText(san.getDiaChi() != null && !san.getDiaChi().isEmpty() ? san.getDiaChi() : "Chưa cập nhật");
        tvMoTa.setText(san.getMoTa() != null && !san.getMoTa().isEmpty() ? san.getMoTa() : "Không có mô tả");

        // Ảnh đại diện: gradient theo màu loại sân + icon môn thể thao
        int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(san.getLoaiSan()));
        GradientDrawable nen = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{ColorUtils.blendARGB(mau, 0xFFFFFFFF, 0.15f), ColorUtils.blendARGB(mau, 0xFF000000, 0.25f)});
        nen.setCornerRadius(UiUtils.dp(this, 20));
        khungHero.setBackground(nen);
        ivLoai.setImageResource(UiUtils.iconLoaiSan(san.getLoaiSan()));
        ivLoaiNen.setImageResource(UiUtils.hinhSan(san.getLoaiSan()));

        // Nhãn trạng thái nền trắng trên ảnh
        tvTrangThai.setText(Constants.tenTrangThaiSan(san.getTrangThai()));
        tvTrangThai.setTextColor(UiUtils.mau(this, UiUtils.mauTrangThaiSan(san.getTrangThai())));
        tvTrangThai.setBackgroundTintList(ColorStateList.valueOf(0xFFFFFFFF));

        // Ẩn nút "Đặt sân này" nếu sân không ở trạng thái hoạt động
        boolean dangHoatDong = Constants.SAN_HOAT_DONG.equals(san.getTrangThai());
        btnDatSanNay.setVisibility(dangHoatDong ? View.VISIBLE : View.GONE);

        hienLichHomNay(lichHomNay);
    }

    /** Các khung giờ đã có người đặt hôm nay (đơn chưa huỷ). */
    private void hienLichHomNay(List<DonDat> lich) {
        nhomLichHomNay.removeAllViews();
        for (DonDat d : lich) {
            Chip chip = new Chip(this);
            chip.setText(d.getGioBatDau() + " – " + d.getGioKetThuc());
            chip.setCheckable(false);
            chip.setClickable(false);
            chip.setChipIconResource(R.drawable.ic_clock);
            chip.setChipIconVisible(true);
            chip.setChipIconTint(ColorStateList.valueOf(UiUtils.mau(this, R.color.mau_do)));
            chip.setTextColor(UiUtils.mau(this, R.color.mau_do));
            chip.setChipBackgroundColor(ColorStateList.valueOf(UiUtils.mauNhat(UiUtils.mau(this, R.color.mau_do))));
            chip.setChipStrokeWidth(0);
            nhomLichHomNay.addView(chip);
        }
        nhomLichHomNay.setVisibility(lich.isEmpty() ? View.GONE : View.VISIBLE);
        tvLichTrong.setVisibility(lich.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void xoaSan() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xoá sân")
                .setMessage("Bạn có chắc chắn muốn xoá sân này không?\n\n"
                        + "Nếu sân đã có đơn đặt, sân sẽ được chuyển sang \"Ngừng hoạt động\" để giữ lịch sử đơn.")
                .setPositiveButton("Xoá", (dialog, which) -> {
                    ChayNen.chay(this, () -> sanDAO.xoa(sanId), kq -> {
                        if (kq == SanDAO.XOA_HAN) {
                            thongBao("Đã xoá sân");
                        } else if (kq == SanDAO.XOA_MEM) {
                            thongBao("Sân đã có đơn đặt nên được chuyển sang Ngừng hoạt động");
                        }
                        finish();
                    });
                })
                .setNegativeButton("Huỷ", null)
                .show();
    }
}
