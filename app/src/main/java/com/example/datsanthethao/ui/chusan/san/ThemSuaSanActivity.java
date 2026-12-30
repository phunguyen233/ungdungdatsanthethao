package com.example.datsanthethao.ui.chusan.san;

import android.os.Bundle;
import android.view.View;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DanhMucDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.DanhMucSan;
import com.example.datsanthethao.model.San;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ThemSuaSanActivity extends BaseActivity {

    private TextInputLayout tilTenSan, tilGiaThue, tilDiaChi, tilMoTa, tilGiaGioVang;
    private com.google.android.material.button.MaterialButton btnGioMo, btnGioDong, btnVangTu, btnVangDen;
    private com.google.android.material.materialswitch.MaterialSwitch swGioVang;
    private com.google.android.material.checkbox.MaterialCheckBox cbCuoiTuan;
    private ChipGroup nhomLoaiSan;
    private MaterialButtonToggleGroup nhomTrangThai;
    private SanDAO sanDAO;
    private San sanDangSua; // null = thêm mới
    /** Danh mục sân của tài khoản (tải từ máy chủ) và chip tương ứng. */
    private List<DanhMucSan> danhMuc = new ArrayList<>();
    private final Map<Integer, DanhMucSan> chipDanhMuc = new HashMap<>();
    private final Map<Integer, Long> chipCoSo = new HashMap<>();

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

        // Chip loại sân: lấy từ danh mục sân (hiện tạm danh mục đã nhớ trong lúc tải)
        nhomTrangThai.check(R.id.btnHoatDong);
        danhMuc = new ArrayList<>(DanhMucSan.daGhiNho());
        veChipDanhMuc(0, null);

        View btnLuu = findViewById(R.id.btnLuu);
        btnLuu.setOnClickListener(v -> luuSan());
        long sanId = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);
        datTieuDe(sanId != -1 ? "Sửa thông tin sân" : "Thêm sân mới", true);
        btnLuu.setEnabled(false); // chờ tải xong danh mục (và sân cần sửa)
        DanhMucDAO dmDAO = new DanhMucDAO(this);
        com.example.datsanthethao.data.CoSoDAO coSoDAO = new com.example.datsanthethao.data.CoSoDAO(this);
        ChayNen.chay(this, () -> new Object[]{dmDAO.layTatCa(), sanId != -1 ? sanDAO.layTheoId(sanId) : null,
                coSoDAO.layCuaToi()}, kq -> {
            @SuppressWarnings("unchecked")
            List<DanhMucSan> ds = (List<DanhMucSan>) kq[0];
            danhMuc = ds;
            @SuppressWarnings("unchecked")
            List<com.example.datsanthethao.model.CoSo> dsCoSo = (List<com.example.datsanthethao.model.CoSo>) kq[2];
            veChipCoSo(dsCoSo, kq[1] == null ? 0 : ((San) kq[1]).getCoSoId());
            if (sanId != -1) {
                San san = (San) kq[1];
                if (san == null) {
                    thongBao("Không tìm thấy sân");
                    finish();
                    return;
                }
                sanDangSua = san;
                doDuLieuLenForm(san);
            } else {
                veChipDanhMuc(0, null);
            }
            btnLuu.setEnabled(true);
        }, loi -> {
            thongBao(loi);
            finish();
        });
    }

    /** Chủ sân có nhiều cơ sở: chọn sân thuộc cơ sở nào. 1 cơ sở thì máy chủ tự gán. */
    private void veChipCoSo(List<com.example.datsanthethao.model.CoSo> ds, long chonId) {
        ChipGroup nhom = findViewById(R.id.nhomCoSo);
        nhom.removeAllViews();
        chipCoSo.clear();
        boolean hien = ds.size() > 1;
        nhom.setVisibility(hien ? View.VISIBLE : View.GONE);
        findViewById(R.id.nhanCoSo).setVisibility(hien ? View.VISIBLE : View.GONE);
        if (!hien) return;
        int idChon = View.NO_ID;
        for (com.example.datsanthethao.model.CoSo c : ds) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setText(c.getTen());
            chip.setCheckable(true);
            nhom.addView(chip);
            chipCoSo.put(chip.getId(), c.getId());
            if (idChon == View.NO_ID || c.getId() == chonId) idChon = chip.getId();
        }
        nhom.check(idChon);
    }

    /**
     * Vẽ lại chip danh mục (danh mục chung do quản trị hệ thống quản lý). Chọn chip theo id danh mục (hoặc theo tên nếu id = 0);
     * không khớp thì chọn danh mục đầu tiên.
     */
    private void veChipDanhMuc(long chonId, String chonTen) {
        nhomLoaiSan.removeAllViews();
        chipDanhMuc.clear();
        int idChon = View.NO_ID;
        boolean daKhop = false;
        for (DanhMucSan d : danhMuc) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setText(d.getTen());
            chip.setCheckable(true);
            chip.setChipIconResource(UiUtils.iconTheoBieuTuong(d.getBieuTuong()));
            // Icon màu của danh mục; chip đang chọn (nền xanh) thì icon trắng cho dễ nhìn
            chip.setChipIconTint(new android.content.res.ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{UiUtils.mau(this, R.color.white), UiUtils.mau(this, UiUtils.mauTheoMa(d.getMau()))}));
            chip.setChipIconVisible(true);
            chip.setCheckedIconVisible(false);
            nhomLoaiSan.addView(chip);
            chipDanhMuc.put(chip.getId(), d);
            boolean khop = chonId > 0 ? d.getId() == chonId : d.getTen().equalsIgnoreCase(chonTen == null ? "" : chonTen);
            if (!daKhop && (idChon == View.NO_ID || khop)) idChon = chip.getId(); // mặc định: danh mục đầu
            daKhop |= khop;
        }
        if (idChon != View.NO_ID) nhomLoaiSan.check(idChon);
    }

    private void doDuLieuLenForm(San san) {
        tilTenSan.getEditText().setText(san.getTenSan());
        tilGiaThue.getEditText().setText(String.valueOf(san.getGiaThue()));
        tilDiaChi.getEditText().setText(san.getDiaChi());
        tilMoTa.getEditText().setText(san.getMoTa());

        veChipDanhMuc(san.getDanhMucId(), san.getLoaiSan());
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
            if (gia > Constants.GIA_TOI_DA) {
                KiemTra.baoLoi(tilGiaThue, "Giá thuê tối đa 10.000.000đ/giờ");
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
            if (giaVang < 0 || giaVang > Constants.GIA_TOI_DA) {
                KiemTra.baoLoi(tilGiaGioVang, "Giá giờ vàng từ 0 đến 10.000.000đ/giờ");
                return;
            }
            if (vangDen.compareTo(vangTu) <= 0) {
                thongBaoNhe("Giờ vàng: giờ kết thúc phải sau giờ bắt đầu");
                return;
            }
        }

        DanhMucSan dm = chipDanhMuc.get(nhomLoaiSan.getCheckedChipId());
        if (dm == null) {
            thongBaoNhe("Chọn loại sân");
            return;
        }
        String trangThai = nhomTrangThai.getCheckedButtonId() == R.id.btnBaoTri
                ? Constants.SAN_BAO_TRI : Constants.SAN_HOAT_DONG;

        San san = (sanDangSua == null) ? new San() : sanDangSua;
        san.setTenSan(ten);
        san.setLoaiSan(dm.getTen());
        san.setDanhMucId(dm.getId());
        Long coSoId = chipCoSo.get(((ChipGroup) findViewById(R.id.nhomCoSo)).getCheckedChipId());
        if (coSoId != null) san.setCoSoId(coSoId);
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
