package com.example.datsanthethao.ui.san;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.San;

/**
 * NGƯỜI 1 – THÊM SÂN MỚI / SỬA THÔNG TIN SÂN (dùng chung 1 màn hình).
 * Có EXTRA_SAN_ID -> chế độ sửa, không có -> chế độ thêm.
 */
public class ThemSuaSanActivity extends BaseActivity {

    private EditText edtTenSan, edtGiaThue, edtDiaChi, edtMoTa;
    private Spinner spLoaiSan, spTrangThai;
    private SanDAO sanDAO;
    private San sanDangSua; // null = thêm mới

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_them_sua_san);

        sanDAO = new SanDAO(this);
        edtTenSan = findViewById(R.id.edtTenSan);
        edtGiaThue = findViewById(R.id.edtGiaThue);
        edtDiaChi = findViewById(R.id.edtDiaChi);
        edtMoTa = findViewById(R.id.edtMoTa);
        spLoaiSan = findViewById(R.id.spLoaiSan);
        spTrangThai = findViewById(R.id.spTrangThai);

        // TODO (Người 1): Spinner loại sân = Constants.LOAI_SAN
        // TODO (Người 1): Spinner trạng thái = Constants.TRANG_THAI_SAN (hiện bằng Constants.tenTrangThaiSan)

        long sanId = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);
        if (sanId != -1) {
            sanDangSua = sanDAO.layTheoId(sanId);
            datTieuDe("Sửa thông tin sân", true);
            // TODO (Người 1): đổ dữ liệu sanDangSua lên các ô
        } else {
            datTieuDe("Thêm sân mới", true);
        }

        findViewById(R.id.btnLuu).setOnClickListener(v -> luuSan());
    }

    private void luuSan() {
        // TODO (Người 1):
        //  1. Kiểm tra: tên không rỗng, giá là số >= 0
        //  2. Tạo/cập nhật đối tượng San từ các ô nhập
        //  3. sanDangSua == null ? sanDAO.them(san) : sanDAO.capNhat(san)
        //  4. thongBao("Đã lưu"); finish();
    }
}
