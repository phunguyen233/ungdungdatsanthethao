package com.example.datsanthethao.ui.dondat;

import android.os.Bundle;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.DonDat;

/**
 * NGƯỜI 3 – CHI TIẾT ĐƠN ĐẶT + CẬP NHẬT TRẠNG THÁI + HUỶ ĐƠN.
 * Mở từ: Danh sách đơn (Người 3) và sau khi đặt sân thành công (Người 2).
 */
public class ChiTietDonActivity extends BaseActivity {

    private TextView tvMaDon, tvTrangThai, tvTenSan, tvThoiGian, tvKhachHang,
            tvGhiChu, tvDonGia, tvTongTien, tvNgayTao;
    private DonDatDAO donDatDAO;
    private long donId;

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

        findViewById(R.id.btnXacNhan).setOnClickListener(v -> doiTrangThai(Constants.DON_DA_XAC_NHAN));
        findViewById(R.id.btnHoanThanh).setOnClickListener(v -> doiTrangThai(Constants.DON_HOAN_THANH));
        findViewById(R.id.btnHuyDon).setOnClickListener(v -> huyDon());

        hienThi();
    }

    private void hienThi() {
        DonDat don = donDatDAO.layTheoId(donId);
        if (don == null) {
            thongBao("Không tìm thấy đơn");
            finish();
            return;
        }
        tvMaDon.setText("Đơn #" + don.getId());
        // TODO (Người 3): hiển thị các trường còn lại (FormatUtils.ngayDbSangVn, tien, thoiLuong,
        //                 Constants.tenTrangThaiDon) và màu nhãn trạng thái
        // TODO (Người 3): ẩn/hiện nút theo DonDatDAO.coTheChuyen(don.getTrangThai(), ...)
    }

    private void doiTrangThai(String trangThaiMoi) {
        // TODO (Người 3): hỏi xác nhận bằng AlertDialog nếu muốn
        if (donDatDAO.capNhatTrangThai(donId, trangThaiMoi)) {
            thongBao("Đã cập nhật: " + Constants.tenTrangThaiDon(trangThaiMoi));
        } else {
            thongBao("Không thể chuyển sang trạng thái này");
        }
        hienThi();
    }

    private void huyDon() {
        // TODO (Người 3): AlertDialog "Bạn chắc chắn muốn huỷ đơn?" rồi mới gọi
        doiTrangThai(Constants.DON_DA_HUY);
    }
}
