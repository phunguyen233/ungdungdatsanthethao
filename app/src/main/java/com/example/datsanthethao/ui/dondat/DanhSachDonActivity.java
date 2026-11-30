package com.example.datsanthethao.ui.dondat;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.DonDat;

import java.util.List;

/**
 * NGƯỜI 3 – DANH SÁCH ĐƠN ĐẶT (tìm kiếm, lọc theo trạng thái / ngày).
 * Bấm 1 đơn -> ChiTietDonActivity (truyền Constants.EXTRA_DON_ID).
 */
public class DanhSachDonActivity extends BaseActivity {

    private EditText edtTimKiem;
    private Spinner spTrangThai;
    private TextView tvLocNgay, tvTrong;
    private RecyclerView rvDonDat;
    private DonDatDAO donDatDAO;

    private String trangThaiLoc = null; // null = tất cả
    private String ngayLoc = null;      // yyyy-MM-dd, null = tất cả

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_danh_sach_don);
        datTieuDe("Đơn đặt sân", true);

        donDatDAO = new DonDatDAO(this);
        edtTimKiem = findViewById(R.id.edtTimKiem);
        spTrangThai = findViewById(R.id.spTrangThai);
        tvLocNgay = findViewById(R.id.tvLocNgay);
        tvTrong = findViewById(R.id.tvTrong);
        rvDonDat = findViewById(R.id.rvDonDat);
        rvDonDat.setLayoutManager(new LinearLayoutManager(this));

        // TODO (Người 3): Spinner trạng thái = "Tất cả" + Constants.TRANG_THAI_DON (hiện bằng tenTrangThaiDon)
        // TODO (Người 3): tvLocNgay bấm -> DatePickerDialog; nhấn giữ -> bỏ lọc ngày
        // TODO (Người 3): edtTimKiem đổi chữ -> taiDanhSach()
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiDanhSach(); // quay lại từ Chi tiết đơn thì trạng thái mới được cập nhật
    }

    private void taiDanhSach() {
        List<DonDat> ds = donDatDAO.timKiem(edtTimKiem.getText().toString(), trangThaiLoc, ngayLoc);

        // TODO (Người 3): tạo DonDatAdapter (layout item_don_dat.xml) gán cho rvDonDat
        //   Màu nhãn trạng thái: chờ = cam, đã xác nhận = xanh dương, hoàn thành = xanh lá, huỷ = đỏ
        //   Bấm 1 dòng:
        //   Intent i = new Intent(this, ChiTietDonActivity.class);
        //   i.putExtra(Constants.EXTRA_DON_ID, don.getId());
        //   startActivity(i);

        tvTrong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
