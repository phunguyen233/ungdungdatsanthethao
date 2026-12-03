package com.example.datsanthethao.ui.san;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.San;

import java.util.List;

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

        // Spinner loại sân
        ArrayAdapter<String> adapterLoai = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, Constants.LOAI_SAN);
        adapterLoai.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLoaiSan.setAdapter(adapterLoai);

        // Spinner trạng thái (hiển thị tên tiếng Việt)
        String[] tenTrangThai = new String[Constants.TRANG_THAI_SAN.length];
        for (int i = 0; i < Constants.TRANG_THAI_SAN.length; i++) {
            tenTrangThai[i] = Constants.tenTrangThaiSan(Constants.TRANG_THAI_SAN[i]);
        }
        ArrayAdapter<String> adapterTrangThai = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, tenTrangThai);
        adapterTrangThai.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTrangThai.setAdapter(adapterTrangThai);

        long sanId = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);
        if (sanId != -1) {
            sanDangSua = sanDAO.layTheoId(sanId);
            datTieuDe("Sửa thông tin sân", true);
            if (sanDangSua != null) {
                doDuLieuLenForm(sanDangSua);
            }
        } else {
            datTieuDe("Thêm sân mới", true);
        }

        findViewById(R.id.btnLuu).setOnClickListener(v -> luuSan());
    }

    private void doDuLieuLenForm(San san) {
        edtTenSan.setText(san.getTenSan());
        edtGiaThue.setText(String.valueOf(san.getGiaThue()));
        edtDiaChi.setText(san.getDiaChi());
        edtMoTa.setText(san.getMoTa());

        for (int i = 0; i < Constants.LOAI_SAN.length; i++) {
            if (Constants.LOAI_SAN[i].equals(san.getLoaiSan())) {
                spLoaiSan.setSelection(i);
                break;
            }
        }
        for (int i = 0; i < Constants.TRANG_THAI_SAN.length; i++) {
            if (Constants.TRANG_THAI_SAN[i].equals(san.getTrangThai())) {
                spTrangThai.setSelection(i);
                break;
            }
        }
    }

    private void luuSan() {
        String ten = edtTenSan.getText().toString().trim();
        String giaStr = edtGiaThue.getText().toString().trim();
        String diaChi = edtDiaChi.getText().toString().trim();
        String moTa = edtMoTa.getText().toString().trim();

        if (ten.isEmpty()) {
            edtTenSan.setError("Vui lòng nhập tên sân");
            edtTenSan.requestFocus();
            return;
        }

        int gia;
        try {
            gia = Integer.parseInt(giaStr);
            if (gia < 0) {
                edtGiaThue.setError("Giá thuê phải >= 0");
                edtGiaThue.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            edtGiaThue.setError("Giá thuê phải là số nguyên");
            edtGiaThue.requestFocus();
            return;
        }

        // Kiểm tra trùng tên sân
        List<San> dsTrung = sanDAO.timKiem(ten, null);
        for (San s : dsTrung) {
            boolean trungTen = s.getTenSan().equalsIgnoreCase(ten);
            boolean khacSanDangSua = (sanDangSua == null || s.getId() != sanDangSua.getId());
            if (trungTen && khacSanDangSua) {
                edtTenSan.setError("Tên sân đã tồn tại");
                edtTenSan.requestFocus();
                return;
            }
        }

        String loaiSan = Constants.LOAI_SAN[spLoaiSan.getSelectedItemPosition()];
        String trangThai = Constants.TRANG_THAI_SAN[spTrangThai.getSelectedItemPosition()];

        San san = (sanDangSua == null) ? new San() : sanDangSua;
        san.setTenSan(ten);
        san.setLoaiSan(loaiSan);
        san.setGiaThue(gia);
        san.setDiaChi(diaChi);
        san.setMoTa(moTa);
        san.setTrangThai(trangThai);

        if (sanDangSua == null) {
            sanDAO.them(san);
        } else {
            sanDAO.capNhat(san);
        }

        thongBao("Đã lưu");
        finish();
    }
}