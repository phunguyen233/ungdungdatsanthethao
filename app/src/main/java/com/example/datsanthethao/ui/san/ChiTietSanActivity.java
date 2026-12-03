package com.example.datsanthethao.ui.san;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.datsan.DatSanActivity;

public class ChiTietSanActivity extends BaseActivity {

    private TextView tvTenSan, tvTrangThai, tvLoaiSan, tvGiaThue, tvDiaChi, tvMoTa;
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
        btnDatSanNay = findViewById(R.id.btnDatSanNay);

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
        San san = sanDAO.layTheoId(sanId);
        if (san == null) {
            finish();
            return;
        }

        tvTenSan.setText(san.getTenSan());
        tvLoaiSan.setText(san.getLoaiSan());
        tvGiaThue.setText(FormatUtils.tien(san.getGiaThue()) + "/giờ");
        tvDiaChi.setText(san.getDiaChi() != null && !san.getDiaChi().isEmpty() ? san.getDiaChi() : "Chưa cập nhật");
        tvMoTa.setText(san.getMoTa() != null && !san.getMoTa().isEmpty() ? san.getMoTa() : "Không có mô tả");

        tvTrangThai.setText(Constants.tenTrangThaiSan(san.getTrangThai()));
        int mauRes = Constants.SAN_HOAT_DONG.equals(san.getTrangThai())
                ? R.color.xanh_chinh
                : R.color.cam;
        tvTrangThai.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, mauRes)));

        // Ẩn nút "Đặt sân này" nếu sân không ở trạng thái hoạt động
        boolean dangHoatDong = Constants.SAN_HOAT_DONG.equals(san.getTrangThai());
        btnDatSanNay.setVisibility(dangHoatDong ? View.VISIBLE : View.GONE);
    }

    private void xoaSan() {
        new AlertDialog.Builder(this)
                .setTitle("Xoá sân")
                .setMessage("Bạn có chắc chắn muốn xoá sân này không?")
                .setPositiveButton("Xoá", (dialog, which) -> {
                    int kq = sanDAO.xoa(sanId);
                    if (kq == SanDAO.XOA_HAN) {
                        thongBao("Đã xoá sân");
                    } else if (kq == SanDAO.XOA_MEM) {
                        thongBao("Sân đã có đơn đặt nên được chuyển sang Ngừng hoạt động");
                    }
                    finish();
                })
                .setNegativeButton("Huỷ", null)
                .show();
    }
}