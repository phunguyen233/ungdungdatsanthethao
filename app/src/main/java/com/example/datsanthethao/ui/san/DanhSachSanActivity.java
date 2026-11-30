package com.example.datsanthethao.ui.san;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.San;

import java.util.List;

/**
 * NGƯỜI 1 – DANH SÁCH SÂN THỂ THAO.
 * Bấm 1 sân -> ChiTietSanActivity (truyền Constants.EXTRA_SAN_ID).
 * Bấm nút + -> ThemSuaSanActivity (không truyền id = thêm mới).
 */
public class DanhSachSanActivity extends BaseActivity {

    private EditText edtTimKiem;
    private Spinner spLoaiSan;
    private RecyclerView rvSan;
    private TextView tvTrong;
    private SanDAO sanDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_danh_sach_san);
        datTieuDe("Quản lý sân", true);

        sanDAO = new SanDAO(this);
        edtTimKiem = findViewById(R.id.edtTimKiem);
        spLoaiSan = findViewById(R.id.spLoaiSan);
        rvSan = findViewById(R.id.rvSan);
        tvTrong = findViewById(R.id.tvTrong);
        rvSan.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.fabThemSan).setOnClickListener(v ->
                startActivity(new Intent(this, ThemSuaSanActivity.class)));

        // TODO (Người 1): Spinner loại sân = "Tất cả" + Constants.LOAI_SAN
        // TODO (Người 1): edtTimKiem / spLoaiSan thay đổi -> gọi taiDanhSach()
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiDanhSach(); // tải lại sau khi thêm / sửa / xoá
    }

    private void taiDanhSach() {
        String tuKhoa = edtTimKiem.getText().toString();
        String loai = null; // TODO (Người 1): lấy từ spLoaiSan (null nếu chọn "Tất cả")
        List<San> ds = sanDAO.timKiem(tuKhoa, loai);

        // TODO (Người 1): tạo SanAdapter (dùng layout item_san.xml) và gán cho rvSan
        //   Khi bấm 1 dòng:
        //   Intent i = new Intent(this, ChiTietSanActivity.class);
        //   i.putExtra(Constants.EXTRA_SAN_ID, san.getId());
        //   startActivity(i);

        tvTrong.setVisibility(ds.isEmpty() ? TextView.VISIBLE : TextView.GONE);
    }
}
