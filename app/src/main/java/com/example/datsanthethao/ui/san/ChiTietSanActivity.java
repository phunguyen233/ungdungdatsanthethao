package com.example.datsanthethao.ui.san;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.datsan.DatSanActivity;

/**
 * NGƯỜI 1 – XEM CHI TIẾT SÂN + nút Sửa / Xoá.
 * Nút "Đặt sân này" là điểm TÍCH HỢP sang Phân hệ 2 (đã nối sẵn).
 */
public class ChiTietSanActivity extends BaseActivity {

    private TextView tvTenSan, tvTrangThai, tvLoaiSan, tvGiaThue, tvDiaChi, tvMoTa;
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

        findViewById(R.id.btnSua).setOnClickListener(v -> {
            Intent i = new Intent(this, ThemSuaSanActivity.class);
            i.putExtra(Constants.EXTRA_SAN_ID, sanId);
            startActivity(i);
        });

        findViewById(R.id.btnXoa).setOnClickListener(v -> xoaSan());

        // ===== TÍCH HỢP: sang Phân hệ 2, chọn sẵn sân này =====
        findViewById(R.id.btnDatSanNay).setOnClickListener(v -> {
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
        // TODO (Người 1): hiển thị đầy đủ thông tin sân (FormatUtils.tien, Constants.tenTrangThaiSan)
        tvTenSan.setText(san.getTenSan());
        // TODO (Người 1): ẩn nút "Đặt sân này" nếu sân không ở trạng thái hoạt động
    }

    private void xoaSan() {
        // TODO (Người 1): hiện AlertDialog xác nhận, rồi:
        //   int kq = sanDAO.xoa(sanId);
        //   SanDAO.XOA_HAN -> "Đã xoá sân"
        //   SanDAO.XOA_MEM -> "Sân đã có đơn đặt nên chuyển sang Ngừng hoạt động"
        //   finish();
    }
}
