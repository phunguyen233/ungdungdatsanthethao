package com.example.datsanthethao.common;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import com.example.datsanthethao.R;

/** Gắn hành vi cho khối view_tim_kiem.xml: gõ chữ -> gọi lại, hiện nút X để xoá nhanh. */
public final class OTimKiem {

    private OTimKiem() {
    }

    public static EditText gan(View oTimKiem, String goiY, Runnable khiDoi) {
        EditText edt = oTimKiem.findViewById(R.id.edtTimKiem);
        View btnXoa = oTimKiem.findViewById(R.id.btnXoaTimKiem);
        edt.setHint(goiY);
        btnXoa.setOnClickListener(v -> edt.setText(""));
        edt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                btnXoa.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                khiDoi.run();
            }
        });
        return edt;
    }

    /** Hiện / ẩn khối view_trong.xml với icon + nội dung. */
    public static void hienTrong(View khungTrong, boolean hien, int icon, String tieuDe, String moTa) {
        khungTrong.setVisibility(hien ? View.VISIBLE : View.GONE);
        if (!hien) return;
        ((android.widget.ImageView) khungTrong.findViewById(R.id.ivTrong)).setImageResource(icon);
        ((android.widget.TextView) khungTrong.findViewById(R.id.tvTrongTieuDe)).setText(tieuDe);
        ((android.widget.TextView) khungTrong.findViewById(R.id.tvTrongMoTa)).setText(moTa);
    }
}
