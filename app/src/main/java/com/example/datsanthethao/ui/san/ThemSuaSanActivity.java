package com.example.datsanthethao.ui.san;

import android.os.Bundle;
import android.view.View;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.San;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

public class ThemSuaSanActivity extends BaseActivity {

    private TextInputLayout tilTenSan, tilGiaThue, tilDiaChi, tilMoTa, tilGiaGioVang;
    private com.google.android.material.button.MaterialButton btnGioMo, btnGioDong, btnVangTu, btnVangDen;
    private com.google.android.material.materialswitch.MaterialSwitch swGioVang;
    private com.google.android.material.checkbox.MaterialCheckBox cbCuoiTuan;
    private ChipGroup nhomLoaiSan;
    private MaterialButtonToggleGroup nhomTrangThai;
    private SanDAO sanDAO;
    private San sanDangSua; // null = thêm mới
    /** id của chip loại sân thứ i (theo Constants.LOAI_SAN). */
    private final int[] idChipLoai = new int[Constants.LOAI_SAN.length];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_them_sua_san);

        sanDAO = new SanDAO(this);
        tilTenSan = findViewById(R.id.tilTenSan);
        tilGiaThue = findViewById(R.id.tilGiaThue);
        tilDiaChi = findViewById(R.id.tilDiaChi);
        tilMoTa = findViewById(R.id.tilMoTa);
        nhomLoaiSan = findViewById(R.id.nhomLoaiSan);
        nhomTrangThai = findViewById(R.id.nhomTrangThai);
        tilGiaGioVang = findViewById(R.id.tilGiaGioVang);
        btnGioMo = findViewById(R.id.btnGioMo);
        btnGioDong = findViewById(R.id.btnGioDong);
        btnVangTu = findViewById(R.id.btnVangTu);
        btnVangDen = findViewById(R.id.btnVangDen);
        swGioVang = findViewById(R.id.swGioVang);
        cbCuoiTuan = findViewById(R.id.cbCuoiTuan);
        KiemTra.xoaLoiKhiGo(tilTenSan, tilGiaThue, tilGiaGioVang);
        btnGioMo.setText(Constants.GIO_MO_CUA);
        btnGioDong.setText(Constants.GIO_DONG_CUA);
        for (com.google.android.material.button.MaterialButton b : new com.google.android.material.button.MaterialButton[]{
                btnGioMo, btnGioDong, btnVangTu, btnVangDen}) {
            b.setOnClickListener(v -> chonGio(b));
        }
        swGioVang.setOnCheckedChangeListener((b, co) ->
                findViewById(R.id.khungGioVang).setVisibility(co ? View.VISIBLE : View.GONE));

        // Chip chọn loại sân (Constants.LOAI_SAN)
        for (int i = 0; i < Constants.LOAI_SAN.length; i++) {
            Chip chip = new Chip(this);
            idChipLoai[i] = View.generateViewId();
            chip.setId(idChipLoai[i]);
            chip.setText(Constants.LOAI_SAN[i]);
            chip.setCheckable(true);
            nhomLoaiSan.addView(chip);
        }
        nhomLoaiSan.check(idChipLoai[0]);
        nhomTrangThai.check(R.id.btnHoatDong);

        View btnLuu = findViewById(R.id.btnLuu);
        btnLuu.setOnClickListener(v -> luuSan());
        long sanId = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);
        if (sanId != -1) {
            datTieuDe("Sửa thông tin sân", true);
            btnLuu.setEnabled(false); // chờ tải xong sân cần sửa
            ChayNen.chay(this, () -> sanDAO.layTheoId(sanId), san -> {
                if (san == null) {
                    thongBao("Không tìm thấy sân");
                    finish();
                    return;
                }
                sanDangSua = san;
                doDuLieuLenForm(san);
                btnLuu.setEnabled(true);
            });
        } else {
            datTieuDe("Thêm sân mới", true);
        }
    }

    private void doDuLieuLenForm(San san) {
        tilTenSan.getEditText().setText(san.getTenSan());
        tilGiaThue.getEditText().setText(String.valueOf(san.getGiaThue()));
        tilDiaChi.getEditText().setText(san.getDiaChi());
        tilMoTa.getEditText().setText(san.getMoTa());

        for (int i = 0; i < Constants.LOAI_SAN.length; i++) {
            if (Constants.LOAI_SAN[i].equals(san.getLoaiSan())) {
                nhomLoaiSan.check(idChipLoai[i]);
                break;
            }
        }
        nhomTrangThai.check(Constants.SAN_BAO_TRI.equals(san.getTrangThai()) ? R.id.btnBaoTri : R.id.btnHoatDong);
        btnGioMo.setText(san.getGioMoCua());
        btnGioDong.setText(san.getGioDongCua());
        swGioVang.setChecked(san.coGioVang());
        if (san.coGioVang()) tilGiaGioVang.getEditText().setText(String.valueOf(san.getGiaGioVang()));
        btnVangTu.setText(san.getGioVangTu());
        btnVangDen.setText(san.getGioVangDen());
        cbCuoiTuan.setChecked(san.isVangCuoiTuan());
    }

    /** Chọn giờ theo bước 30 phút (00:00 – 24:00). */
    private void chonGio(com.google.android.material.button.MaterialButton nut) {
        String[] gio = new String[49];
        int dangChon = 0;
        for (int i = 0; i < gio.length; i++) {
            gio[i] = com.example.datsanthethao.common.FormatUtils.phutSangGio(i * 30);
            if (gio[i].equals(nut.getText().toString())) dangChon = i;
        }
        androidx.appcompat.app.AlertDialog d = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Chọn giờ")
                .setSingleChoiceItems(gio, dangChon, (dialog, i) -> {
                    nut.setText(gio[i]);
                    dialog.dismiss();
                })
                .setNegativeButton("Huỷ", null)
                .create();
        d.show();
        int viTri = dangChon;
        d.getListView().post(() -> d.getListView().setSelection(Math.max(0, viTri - 3)));
    }

    private void luuSan() {
        String ten = KiemTra.chu(tilTenSan);
        String giaStr = KiemTra.chu(tilGiaThue);
        String diaChi = KiemTra.chu(tilDiaChi);
        String moTa = KiemTra.chu(tilMoTa);

        if (ten.isEmpty()) {
            KiemTra.baoLoi(tilTenSan, "Vui lòng nhập tên sân");
            return;
        }

        int gia;
        try {
            gia = Integer.parseInt(giaStr);
            if (gia < 0) {
                KiemTra.baoLoi(tilGiaThue, "Giá thuê phải >= 0");
                return;
            }
        } catch (NumberFormatException e) {
            KiemTra.baoLoi(tilGiaThue, "Giá thuê phải là số nguyên");
            return;
        }

        String gioMo = btnGioMo.getText().toString(), gioDong = btnGioDong.getText().toString();
        if (gioDong.compareTo(gioMo) <= 0) {
            thongBaoNhe("Giờ đóng cửa phải sau giờ mở cửa");
            return;
        }
        Long giaVang = null;
        String vangTu = btnVangTu.getText().toString(), vangDen = btnVangDen.getText().toString();
        if (swGioVang.isChecked()) {
            try {
                giaVang = Long.parseLong(KiemTra.chu(tilGiaGioVang));
            } catch (NumberFormatException e) {
                KiemTra.baoLoi(tilGiaGioVang, "Nhập giá giờ vàng");
                return;
            }
            if (vangDen.compareTo(vangTu) <= 0) {
                thongBaoNhe("Giờ vàng: giờ kết thúc phải sau giờ bắt đầu");
                return;
            }
        }

        String loaiSan = Constants.LOAI_SAN[0];
        for (int i = 0; i < idChipLoai.length; i++) {
            if (idChipLoai[i] == nhomLoaiSan.getCheckedChipId()) loaiSan = Constants.LOAI_SAN[i];
        }
        String trangThai = nhomTrangThai.getCheckedButtonId() == R.id.btnBaoTri
                ? Constants.SAN_BAO_TRI : Constants.SAN_HOAT_DONG;

        San san = (sanDangSua == null) ? new San() : sanDangSua;
        san.setTenSan(ten);
        san.setLoaiSan(loaiSan);
        san.setGiaThue(gia);
        san.setDiaChi(diaChi);
        san.setMoTa(moTa);
        san.setTrangThai(trangThai);
        san.setGioMoCua(gioMo);
        san.setGioDongCua(gioDong);
        san.setGiaGioVang(giaVang);
        san.setGioVangTu(vangTu);
        san.setGioVangDen(vangDen);
        san.setVangCuoiTuan(cbCuoiTuan.isChecked());

        boolean themMoi = sanDangSua == null;
        View btnLuu = findViewById(R.id.btnLuu);
        btnLuu.setEnabled(false);
        ChayNen.chay(this, () -> {
            // Kiểm tra trùng tên sân
            for (San s : sanDAO.timKiem(ten, null)) {
                boolean trungTen = s.getTenSan().equalsIgnoreCase(ten);
                boolean khacSanDangSua = themMoi || s.getId() != san.getId();
                if (trungTen && khacSanDangSua) return false;
            }
            if (themMoi) {
                sanDAO.them(san);
            } else {
                sanDAO.capNhat(san);
            }
            return true;
        }, daLuu -> {
            btnLuu.setEnabled(true);
            if (!daLuu) {
                KiemTra.baoLoi(tilTenSan, "Tên sân đã tồn tại");
                return;
            }
            thongBao(themMoi ? "Đã thêm sân mới" : "Đã lưu thay đổi");
            finish();
        }, loi -> {
            btnLuu.setEnabled(true);
            thongBao(loi);
        });
    }
}
