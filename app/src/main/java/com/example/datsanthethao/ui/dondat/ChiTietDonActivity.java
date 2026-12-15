package com.example.datsanthethao.ui.dondat;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;


import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.DonDat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * NGƯỜI 3 – CHI TIẾT ĐƠN ĐẶT + CẬP NHẬT TRẠNG THÁI + HUỶ ĐƠN.
 * Mở từ: Danh sách đơn / Dashboard và sau khi đặt sân thành công (Người 2).
 */
public class ChiTietDonActivity extends BaseActivity {

    private TextView tvMaDon, tvTrangThai, tvMoTaTrangThai, tvTenSan, tvThoiGian, tvKhachHang, tvSdtKhach,
            tvAvatarKhach, tvGhiChu, tvDonGia, tvThoiLuong, tvTongTien, tvNgayTao;
    private ImageView ivTrangThai, ivLoaiSan;
    private View btnXacNhan, btnHoanThanh, btnHuyDon, btnGoiKhach, thanhHanhDong, khungTienTrinh, khungNhanBuoc;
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
        tvMoTaTrangThai = findViewById(R.id.tvMoTaTrangThai);
        tvTenSan = findViewById(R.id.tvTenSan);
        tvThoiGian = findViewById(R.id.tvThoiGian);
        tvKhachHang = findViewById(R.id.tvKhachHang);
        tvSdtKhach = findViewById(R.id.tvSdtKhach);
        tvAvatarKhach = findViewById(R.id.tvAvatarKhach);
        tvGhiChu = findViewById(R.id.tvGhiChu);
        tvDonGia = findViewById(R.id.tvDonGia);
        tvThoiLuong = findViewById(R.id.tvThoiLuong);
        tvTongTien = findViewById(R.id.tvTongTien);
        tvNgayTao = findViewById(R.id.tvNgayTao);
        ivTrangThai = findViewById(R.id.ivTrangThai);
        ivLoaiSan = findViewById(R.id.ivLoaiSan);
        btnXacNhan = findViewById(R.id.btnXacNhan);
        btnHoanThanh = findViewById(R.id.btnHoanThanh);
        btnHuyDon = findViewById(R.id.btnHuyDon);
        btnGoiKhach = findViewById(R.id.btnGoiKhach);
        thanhHanhDong = findViewById(R.id.thanhHanhDong);
        khungTienTrinh = findViewById(R.id.khungTienTrinh);
        khungNhanBuoc = findViewById(R.id.khungNhanBuoc);

        btnXacNhan.setOnClickListener(v -> doiTrangThai(Constants.DON_DA_XAC_NHAN));
        btnHoanThanh.setOnClickListener(v -> xacNhanHoanThanh());
        btnHuyDon.setOnClickListener(v -> huyDon());
        btnGoiKhach.setOnClickListener(v -> goiKhach());

        hienThi();
    }

    private void hienThi() {
        ChayNen.chay(this, () -> donDatDAO.layTheoId(donId), d -> {
            if (d == null) {
                thongBao("Không tìm thấy đơn");
                finish();
                return;
            }
            don = d;
            veDon();
        });
    }

    private void veDon() {
        String tt = don.getTrangThai();
        tvMaDon.setText("Đơn #" + don.getId());
        DonDatAdapter.ganNhanTrangThai(tvTrangThai, tt);
        UiUtils.toIcon(ivTrangThai, UiUtils.mauTrangThaiDon(tt));
        ivTrangThai.setImageResource(iconTrangThai(tt));
        tvMoTaTrangThai.setText(moTaTrangThai(tt));
        veTienTrinh(tt);

        tvTenSan.setText(don.getTenSan() + " · " + don.getLoaiSan());
        ivLoaiSan.setImageResource(UiUtils.iconLoaiSan(don.getLoaiSan()));
        UiUtils.toIcon(ivLoaiSan, UiUtils.mauLoaiSan(don.getLoaiSan()));
        tvThoiGian.setText(DonDatAdapter.nhanNgay(don.getNgayDat())
                + "\n" + don.getGioBatDau() + " – " + don.getGioKetThuc());

        tvAvatarKhach.setText(UiUtils.chuCaiDau(don.getTenKhach()));
        tvKhachHang.setText(don.getTenKhach());
        tvSdtKhach.setText(don.getSdtKhach());

        String ghiChu = don.getGhiChu();
        tvGhiChu.setText(ghiChu == null || ghiChu.trim().isEmpty() ? "Không có ghi chú" : ghiChu.trim());

        tvDonGia.setText(FormatUtils.tien(don.getDonGia()) + "/giờ");
        tvThoiLuong.setText(FormatUtils.thoiLuong(don.getSoPhut()));
        tvTongTien.setText(FormatUtils.tien(don.getTongTien()));
        tvNgayTao.setText("Tạo lúc " + dinhDangThoiDiem(don.getNgayTao()));

        // Chỉ hiện nút khi được phép chuyển sang trạng thái đó
        boolean xacNhan = DonDatDAO.coTheChuyen(tt, Constants.DON_DA_XAC_NHAN);
        boolean hoanThanh = DonDatDAO.coTheChuyen(tt, Constants.DON_HOAN_THANH);
        boolean huy = DonDatDAO.coTheChuyen(tt, Constants.DON_DA_HUY);
        btnXacNhan.setVisibility(xacNhan ? View.VISIBLE : View.GONE);
        btnHoanThanh.setVisibility(hoanThanh ? View.VISIBLE : View.GONE);
        btnHuyDon.setVisibility(huy ? View.VISIBLE : View.GONE);
        thanhHanhDong.setVisibility(xacNhan || hoanThanh || huy ? View.VISIBLE : View.GONE);
    }

    /** Tô 3 chấm + 2 vạch theo bước hiện tại. Đơn đã huỷ thì ẩn tiến trình. */
    private void veTienTrinh(String tt) {
        boolean daHuy = Constants.DON_DA_HUY.equals(tt);
        khungTienTrinh.setVisibility(daHuy ? View.GONE : View.VISIBLE);
        khungNhanBuoc.setVisibility(daHuy ? View.GONE : View.VISIBLE);
        if (daHuy) return;

        int buoc = Constants.DON_HOAN_THANH.equals(tt) ? 3 : Constants.DON_DA_XAC_NHAN.equals(tt) ? 2 : 1;
        int[] cham = {R.id.buoc1, R.id.buoc2, R.id.buoc3};
        int[] vach = {R.id.vach1, R.id.vach2};
        int xanh = UiUtils.mau(this, R.color.xanh_chinh);
        int xam = UiUtils.mau(this, R.color.vien);
        for (int i = 0; i < cham.length; i++) {
            ImageView iv = findViewById(cham[i]);
            boolean xong = i < buoc;
            iv.setBackgroundTintList(ColorStateList.valueOf(xong ? xanh : xam));
            iv.setImageTintList(ColorStateList.valueOf(xong ? 0xFFFFFFFF : xam));
        }
        for (int i = 0; i < vach.length; i++) {
            findViewById(vach[i]).setBackgroundTintList(ColorStateList.valueOf(i + 1 < buoc ? xanh : xam));
        }
    }

    private static int iconTrangThai(String tt) {
        if (Constants.DON_CHO_XAC_NHAN.equals(tt)) return R.drawable.ic_hourglass;
        if (Constants.DON_DA_XAC_NHAN.equals(tt)) return R.drawable.ic_check_circle;
        if (Constants.DON_DA_HUY.equals(tt)) return R.drawable.ic_cancel;
        return R.drawable.ic_check_circle;
    }

    private static String moTaTrangThai(String tt) {
        if (Constants.DON_CHO_XAC_NHAN.equals(tt)) return "Gọi lại cho khách để xác nhận lịch đặt";
        if (Constants.DON_DA_XAC_NHAN.equals(tt)) return "Đã chốt lịch – chờ khách đến sân";
        if (Constants.DON_DA_HUY.equals(tt)) return "Đơn đã huỷ, khung giờ đã được mở lại";
        return "Khách đã sử dụng sân xong";
    }

    /** "2026-12-05 14:30:00" -> "14:30 – 05/12/2026" */
    private static String dinhDangThoiDiem(String thoiDiem) {
        if (thoiDiem == null || thoiDiem.length() < 16) return thoiDiem == null ? "" : thoiDiem;
        return thoiDiem.substring(11, 16) + " – " + FormatUtils.ngayDbSangVn(thoiDiem.substring(0, 10));
    }

    private void doiTrangThai(String trangThaiMoi) {
        thanhHanhDong.setEnabled(false);
        ChayNen.chay(this, () -> donDatDAO.capNhatTrangThai(donId, trangThaiMoi), ok -> {
            thanhHanhDong.setEnabled(true);
            if (ok) {
                thongBaoNhe("Đã cập nhật: " + Constants.tenTrangThaiDon(trangThaiMoi));
            } else {
                thongBaoNhe("Không thể chuyển sang trạng thái này");
            }
            hienThi();
        });
    }

    private void xacNhanHoanThanh() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Hoàn thành đơn")
                .setMessage("Đánh dấu đơn #" + donId + " đã hoàn thành? Sau đó không thể đổi trạng thái nữa.")
                .setPositiveButton("Hoàn thành", (d, w) -> doiTrangThai(Constants.DON_HOAN_THANH))
                .setNegativeButton("Không", null)
                .show();
    }

    private void huyDon() {
        new MaterialAlertDialogBuilder(this)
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
