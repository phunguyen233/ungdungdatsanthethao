package com.example.datsanthethao.ui.trangchu;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.ui.datsan.DatSanActivity;
import com.example.datsanthethao.ui.dondat.DanhSachDonActivity;
import com.example.datsanthethao.ui.dondat.ThongKeActivity;
import com.example.datsanthethao.ui.san.DanhSachSanActivity;

/**
 * NGƯỜI 1 – TRANG CHỦ.
 * Phần điều hướng sang các phân hệ (các nút bên dưới) là điểm TÍCH HỢP – Người 3 đã nối sẵn,
 * Người 1 cứ trang trí giao diện thoải mái nhưng giữ nguyên các id nút.
 */
public class MainActivity extends BaseActivity {

    private TextView tvSoSan, tvDonHomNay, tvDonChoXacNhan;
    private SanDAO sanDAO;
    private DonDatDAO donDatDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        datTieuDe(getString(R.string.app_name), false);

        sanDAO = new SanDAO(this);
        donDatDAO = new DonDatDAO(this);

        tvSoSan = findViewById(R.id.tvSoSan);
        tvDonHomNay = findViewById(R.id.tvDonHomNay);
        tvDonChoXacNhan = findViewById(R.id.tvDonChoXacNhan);

        // ===== TÍCH HỢP: nối sang 3 phân hệ =====
        findViewById(R.id.btnQuanLySan).setOnClickListener(v ->
                startActivity(new Intent(this, DanhSachSanActivity.class)));       // Phân hệ 1
        findViewById(R.id.btnDatSan).setOnClickListener(v ->
                startActivity(new Intent(this, DatSanActivity.class)));            // Phân hệ 2
        findViewById(R.id.btnDonDat).setOnClickListener(v ->
                startActivity(new Intent(this, DanhSachDonActivity.class)));       // Phân hệ 3
        findViewById(R.id.btnThongKe).setOnClickListener(v ->
                startActivity(new Intent(this, ThongKeActivity.class)));           // Phân hệ 3
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Quay lại trang chủ thì số liệu được cập nhật
        tvSoSan.setText(String.valueOf(sanDAO.demSoSan()));
        tvDonHomNay.setText(String.valueOf(donDatDAO.demDonTrongNgay(FormatUtils.homNay())));
        tvDonChoXacNhan.setText(String.valueOf(donDatDAO.demDonChoXacNhan()));
        // TODO (Người 1): thêm nội dung cho trang chủ nếu muốn (sân nổi bật, đơn sắp tới...)
    }
}
