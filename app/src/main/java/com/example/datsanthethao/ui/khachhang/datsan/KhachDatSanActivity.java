package com.example.datsanthethao.ui.khachhang.datsan;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.ChonKhungGio;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.KhachHangDAO;
import com.example.datsanthethao.model.San;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;


/**
 * Khách hàng xem sân và tự đặt: chọn ngày → chọn thời lượng + giờ bắt đầu còn trống → gửi yêu cầu.
 * Đơn tạo ra ở trạng thái "chờ xác nhận"; máy chủ kiểm tra lại trùng lịch, giờ mở cửa, giờ đã qua.
 */
public class KhachDatSanActivity extends BaseActivity {

    private KhachHangDAO dao;
    private San san;
    private String ngayDaChon = FormatUtils.homNay();
    private LinearLayout dsNgay;
    private ChonKhungGio chonGio;
    private TextView tvNgay, tvThoiLuong, tvTongTien;
    private TextInputLayout tilGhiChu;
    private MaterialButton btnDatSan;

    private int lanTaiLich;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kh_dat_san);
        datTieuDe("Đặt sân", true);
        dao = new KhachHangDAO(this);
        dsNgay = findViewById(R.id.dsNgay);
        chonGio = findViewById(R.id.chonGio);
        chonGio.datKhiDoi(this::veTongTien);
        tvNgay = findViewById(R.id.tvNgay);
        tvThoiLuong = findViewById(R.id.tvThoiLuong);
        tvTongTien = findViewById(R.id.tvTongTien);
        tilGhiChu = findViewById(R.id.tilGhiChu);
        btnDatSan = findViewById(R.id.btnDatSan);
        btnDatSan.setEnabled(false);
        btnDatSan.setOnClickListener(v -> hoiXacNhan());

        long sanId = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);
        ChayNen.chay(this, () -> dao.laySan(sanId), s -> {
            if (s == null) {
                thongBao("Sân này hiện không nhận đặt");
                finish();
                return;
            }
            san = s;
            veThongTinSan();
            veDanhSachNgay();
            taiLich();
        }, loi -> {
            thongBao(loi);
            finish();
        });
    }

    // ===================== Thông tin sân =====================

    private void veThongTinSan() {
        int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(san.getLoaiSan()));
        ImageView iv = findViewById(R.id.ivLoaiSan);
        iv.setImageResource(UiUtils.iconLoaiSan(san.getLoaiSan()));
        iv.setImageTintList(ColorStateList.valueOf(mau));
        iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        ((TextView) findViewById(R.id.tvTenSan)).setText(san.getTenSan());
        ((TextView) findViewById(R.id.tvLoaiSan)).setText(san.getLoaiSan());
        ((TextView) findViewById(R.id.tvGia)).setText(FormatUtils.tien(san.getGiaThue()) + "/giờ");
        dong(R.id.dongCoSo, R.drawable.ic_san, "Cơ sở", san.getTenCoSo());
        String dc = co(san.getDiaChi()) ? san.getDiaChi() : san.getDiaChiCoSo();
        dong(R.id.dongDiaChi, R.drawable.ic_location, "Địa chỉ", dc);
        dong(R.id.dongLienHe, R.drawable.ic_phone, "Liên hệ", san.getSdtCoSo());
        dong(R.id.dongGioMo, R.drawable.ic_clock, "Giờ mở cửa", san.getGioMoCua() + " – " + san.getGioDongCua()
                + (san.coGioVang() ? "\nGiờ vàng " + san.moTaGioVang() : ""));
        dong(R.id.dongMoTa, R.drawable.ic_notes, "Giới thiệu", san.getMoTa());
    }

    private void dong(int id, int icon, String nhan, String giaTri) {
        View d = findViewById(id);
        if (!co(giaTri)) {
            d.setVisibility(View.GONE);
            return;
        }
        ((ImageView) d.findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) d.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) d.findViewById(R.id.tvGiaTri)).setText(giaTri);
    }

    private static boolean co(String s) {
        return s != null && !s.trim().isEmpty();
    }

    // ===================== 1. Chọn ngày =====================

    private void veDanhSachNgay() {
        DatSanKhach.veDaiNgay(this, dsNgay, ngayDaChon, this::doiNgay);
        tvNgay.setText(DatSanKhach.nhanNgay(ngayDaChon));
    }

    private void doiNgay(String ngay) {
        ngayDaChon = ngay;
        veDanhSachNgay();
        taiLich();
    }

    // ===================== 2. Chọn khung giờ =====================

    private void taiLich() {
        int lan = ++lanTaiLich;
        chonGio.dangTai(san, ngayDaChon);
        String ngay = ngayDaChon;
        ChayNen.chay(this, () -> dao.layLichDaDat(san.getId(), ngay), lich -> {
            if (lan == lanTaiLich) chonGio.datLich(lich, 0);
        }, loi -> {
            if (lan == lanTaiLich) chonGio.loiTai(this::taiLich);
            thongBao(loi);
        });
    }

    private void veTongTien() {
        String bd = chonGio.gioBatDau(), kt = chonGio.gioKetThuc();
        btnDatSan.setEnabled(bd != null);
        if (bd == null) {
            tvThoiLuong.setText(FormatUtils.tien(san.getGiaThue()) + "/giờ");
            tvTongTien.setText("0 đ");
            return;
        }
        tvThoiLuong.setText("Tổng " + FormatUtils.thoiLuong(FormatUtils.soPhut(bd, kt)));
        tvTongTien.setText(FormatUtils.tien(san.tinhTien(ngayDaChon, bd, kt)));
    }

    // ===================== 3. Xác nhận + gửi =====================

    private void hoiXacNhan() {
        if (chonGio.gioBatDau() == null) return;
        DatSanKhach.hoiXacNhan(this, san, ngayDaChon, chonGio.gioBatDau(), chonGio.gioKetThuc(), KiemTra.chu(tilGhiChu), () -> {
            chonGio.boChon(); // lịch có thể vừa thay đổi: tải lại
            taiLich();
        });
    }
}
