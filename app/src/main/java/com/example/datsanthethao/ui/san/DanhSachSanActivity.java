package com.example.datsanthethao.ui.san;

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
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.San;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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

        // Spinner loại sân: "Tất cả" + Constants.LOAI_SAN
        List<String> dsLoai = new ArrayList<>();
        dsLoai.add("Tất cả");
        dsLoai.addAll(Arrays.asList(Constants.LOAI_SAN));
        ArrayAdapter<String> adapterLoai = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, dsLoai);
        adapterLoai.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLoaiSan.setAdapter(adapterLoai);

        spLoaiSan.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                taiDanhSach();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        edtTimKiem.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                taiDanhSach();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiDanhSach();
    }

    private void taiDanhSach() {
        String tuKhoa = edtTimKiem.getText().toString().trim();
        int viTri = spLoaiSan.getSelectedItemPosition();
        String loai = (viTri <= 0) ? null : Constants.LOAI_SAN[viTri - 1];

        List<San> ds = sanDAO.timKiem(tuKhoa, loai);
        datTieuDe("Quản lý sân (" + ds.size() + ")", true);

        SanAdapter adapter = new SanAdapter(this, ds, san -> {
            Intent i = new Intent(this, ChiTietSanActivity.class);
            i.putExtra(Constants.EXTRA_SAN_ID, san.getId());
            startActivity(i);
        });
        rvSan.setAdapter(adapter);

        tvTrong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
    }
}