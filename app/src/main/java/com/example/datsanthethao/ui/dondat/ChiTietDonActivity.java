package com.example.datsanthethao.ui.dondat;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.DonDat;

/**
 * NGƯỜI 3 – CHI TIẾT ĐƠN ĐẶT + CẬP NHẬT TRẠNG THÁI + HUỶ ĐƠN.
 * Mở từ: Danh sách đơn (Người 3) và sau khi đặt sân thành công (Người 2).
 */
public class ChiTietDonActivity extends BaseActivity {

    private TextView tvMaDon, tvTrangThai, tvTenSan, tvThoiGian, tvKhachHang,
            tvGhiChu, tvDonGia, tvTongTien, tvNgayTao;
    private View btnXacNhan, btnHoanThanh, btnHuyDon, btnGoiKhach;
    private DonDatDAO donDatDAO;
    private long donId;
    private DonDat don;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_don);
        datTieuDe("Chi tiết đơn đặt", true);

        donDatDAO = new DonDatDAO(this);
        donId = getIntent().getLongExtra(Constants.EXTRA_DON_ID, -1);

        tvMaDon = findViewById(R.id.tvMaDon);
        tvTrangThai = findViewById(R.id.tvTrangThai);
        tvTenSan = findViewById(R.id.tvTenSan);
        tvThoiGian = findViewById(R.id.tvThoiGian);
        tvKhachHang = findViewById(R.id.tvKhachHang);
        tvGhiChu = findViewById(R.id.tvGhiChu);
        tvDonGia = findViewById(R.id.tvDonGia);
        tvTongTien = findViewById(R.id.tvTongTien);
        tvNgayTao = findViewById(R.id.tvNgayTao);
        btnXacNhan = findViewById(R.id.btnXacNhan);
        btnHoanThanh = findViewById(R.id.btnHoanThanh);
        btnHuyDon = findViewById(R.id.btnHuyDon);
        btnGoiKhach = findViewById(R.id.btnGoiKhach);

        btnXacNhan.setOnClickListener(v -> doiTrangThai(Constants.DON_DA_XAC_NHAN));
        btnHoanThanh.setOnClickListener(v -> xacNhanHoanThanh());
        btnHuyDon.setOnClickListener(v -> huyDon());
        btnGoiKhach.setOnClickListener(v -> goiKhach());

        hienThi();
    }

    private void hienThi() {
        don = donDatDAO.layTheoId(donId);
        if (don == null) {
            thongBao("Không tìm thấy đơn");
            finish();
            return;
        }
        tvMaDon.setText("Đơn #" + don.getId());
        DonDatAdapter.ganNhanTrangThai(tvTrangThai, don.getTrangThai());

        tvTenSan.setText(don.getTenSan() + " (" + don.getLoaiSan() + ")");
        tvThoiGian.setText(FormatUtils.ngayDbSangVn(don.getNgayDat())
                + " · " + don.getGioBatDau() + "–" + don.getGioKetThuc());
        tvKhachHang.setText(don.getTenKhach() + " · " + don.getSdtKhach());

        String ghiChu = don.getGhiChu();
        tvGhiChu.setText(ghiChu == null || ghiChu.trim().isEmpty() ? "Không có" : ghiChu.trim());

        tvDonGia.setText(FormatUtils.tien(don.getDonGia()) + "/giờ × "
                + FormatUtils.thoiLuong(don.getSoPhut()));
        tvTongTien.setText(FormatUtils.tien(don.getTongTien()));
        tvNgayTao.setText(dinhDangThoiDiem(don.getNgayTao()));

        // Chỉ hiện nút khi được phép chuyển sang trạng thái đó
        String tt = don.getTrangThai();
        btnXacNhan.setVisibility(DonDatDAO.coTheChuyen(tt, Constants.DON_DA_XAC_NHAN) ? View.VISIBLE : View.GONE);
        btnHoanThanh.setVisibility(DonDatDAO.coTheChuyen(tt, Constants.DON_HOAN_THANH) ? View.VISIBLE : View.GONE);
        btnHuyDon.setVisibility(DonDatDAO.coTheChuyen(tt, Constants.DON_DA_HUY) ? View.VISIBLE : View.GONE);
    }

    /** "2026-12-05 14:30:00" -> "14:30 – 05/12/2026" */
    private static String dinhDangThoiDiem(String thoiDiem) {
        if (thoiDiem == null || thoiDiem.length() < 16) return thoiDiem == null ? "" : thoiDiem;
        return thoiDiem.substring(11, 16) + " – " + FormatUtils.ngayDbSangVn(thoiDiem.substring(0, 10));
    }

    private void doiTrangThai(String trangThaiMoi) {
        if (donDatDAO.capNhatTrangThai(donId, trangThaiMoi)) {
            thongBao("Đã cập nhật: " + Constants.tenTrangThaiDon(trangThaiMoi));
        } else {
            thongBao("Không thể chuyển sang trạng thái này");
        }
        hienThi();
    }

    private void xacNhanHoanThanh() {
        new AlertDialog.Builder(this)
                .setTitle("Hoàn thành đơn")
                .setMessage("Đánh dấu đơn #" + donId + " đã hoàn thành? Sau đó không thể đổi trạng thái nữa.")
                .setPositiveButton("Hoàn thành", (d, w) -> doiTrangThai(Constants.DON_HOAN_THANH))
                .setNegativeButton("Không", null)
                .show();
    }

    private void huyDon() {
        new AlertDialog.Builder(this)
                .setTitle("Huỷ đơn")
                .setMessage("Bạn chắc chắn muốn huỷ đơn #" + donId + "?\n"
                        + "Sau khi huỷ, khung giờ này sẽ được mở lại cho khách khác đặt.")
                .setPositiveButton("Huỷ đơn", (d, w) -> doiTrangThai(Constants.DON_DA_HUY))
                .setNegativeButton("Không", null)
                .show();
    }

    private void goiKhach() {
        if (don == null) return;
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + don.getSdtKhach())));
        } catch (ActivityNotFoundException e) {
            thongBao("Máy không hỗ trợ gọi điện");
        }
    }
}
