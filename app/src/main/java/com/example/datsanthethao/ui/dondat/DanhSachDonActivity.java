package com.example.datsanthethao.ui.dondat;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.DonDat;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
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
    private Chip chipTatCa, chipHomNay, chipSapToi;
    private DonDatDAO donDatDAO;

    private String trangThaiLoc = null; // null = tất cả
    private String ngayLoc = null;      // yyyy-MM-dd, null = tất cả
    private boolean chiSapToi = false;  // true = chỉ đơn từ hôm nay trở đi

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
        chipTatCa = findViewById(R.id.chipTatCa);
        chipHomNay = findViewById(R.id.chipHomNay);
        chipSapToi = findViewById(R.id.chipSapToi);
        rvDonDat.setLayoutManager(new LinearLayoutManager(this));

        caiDatSpinnerTrangThai();
        caiDatLocNgay();

        edtTimKiem.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                taiDanhSach();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiDanhSach(); // quay lại từ Chi tiết đơn thì trạng thái mới được cập nhật
    }

    /** Spinner: "Tất cả trạng thái" + 4 trạng thái đơn. */
    private void caiDatSpinnerTrangThai() {
        List<String> tenHienThi = new ArrayList<>();
        tenHienThi.add("Tất cả trạng thái");
        for (String ma : Constants.TRANG_THAI_DON) {
            tenHienThi.add(Constants.tenTrangThaiDon(ma));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, tenHienThi);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTrangThai.setAdapter(adapter);

        spTrangThai.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String moi = position == 0 ? null : Constants.TRANG_THAI_DON[position - 1];
                boolean doi = moi == null ? trangThaiLoc != null : !moi.equals(trangThaiLoc);
                trangThaiLoc = moi;
                if (doi) taiDanhSach();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /** Ô chọn ngày + 3 chip lọc nhanh "Tất cả / Hôm nay / Sắp tới". */
    private void caiDatLocNgay() {
        tvLocNgay.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(this, (picker, nam, thang, ngay) -> {
                ngayLoc = FormatUtils.taoNgayDb(nam, thang, ngay);
                chiSapToi = false;
                capNhatGiaoDienLoc();
                taiDanhSach();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        tvLocNgay.setOnLongClickListener(v -> {
            boLocNgay();
            thongBao("Đã bỏ lọc theo ngày");
            return true;
        });

        chipTatCa.setOnClickListener(v -> boLocNgay());
        chipHomNay.setOnClickListener(v -> {
            ngayLoc = FormatUtils.homNay();
            chiSapToi = false;
            capNhatGiaoDienLoc();
            taiDanhSach();
        });
        chipSapToi.setOnClickListener(v -> {
            ngayLoc = null;
            chiSapToi = true;
            capNhatGiaoDienLoc();
            taiDanhSach();
        });
    }

    private void boLocNgay() {
        ngayLoc = null;
        chiSapToi = false;
        capNhatGiaoDienLoc();
        taiDanhSach();
    }

    /** Đồng bộ chữ trên ô ngày và chip đang chọn với bộ lọc hiện tại. */
    private void capNhatGiaoDienLoc() {
        tvLocNgay.setText(ngayLoc == null ? "" : FormatUtils.ngayDbSangVn(ngayLoc));
        boolean homNay = FormatUtils.homNay().equals(ngayLoc);
        chipTatCa.setChecked(ngayLoc == null && !chiSapToi);
        chipHomNay.setChecked(homNay);
        chipSapToi.setChecked(chiSapToi);
    }

    private void taiDanhSach() {
        List<DonDat> ds = donDatDAO.timKiem(edtTimKiem.getText().toString(), trangThaiLoc, ngayLoc);

        if (chiSapToi) {
            String homNay = FormatUtils.homNay();
            List<DonDat> sapToi = new ArrayList<>();
            for (DonDat d : ds) {
                if (d.getNgayDat().compareTo(homNay) >= 0) sapToi.add(d);
            }
            // đơn sắp tới: gần nhất lên đầu
            Collections.sort(sapToi, (a, b) -> {
                int ss = a.getNgayDat().compareTo(b.getNgayDat());
                return ss != 0 ? ss : a.getGioBatDau().compareTo(b.getGioBatDau());
            });
            ds = sapToi;
        }

        rvDonDat.setAdapter(new DonDatAdapter(this, ds, don -> {
            Intent i = new Intent(this, ChiTietDonActivity.class);
            i.putExtra(Constants.EXTRA_DON_ID, don.getId());
            startActivity(i);
        }));

        tvTrong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
        datTieuDe("Đơn đặt sân (" + ds.size() + ")", true);
    }
}
