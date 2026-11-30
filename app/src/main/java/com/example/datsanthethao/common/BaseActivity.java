package com.example.datsanthethao.common;

import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.datsanthethao.R;
import com.google.android.material.appbar.MaterialToolbar;

/**
 * FILE CHUNG – mọi Activity trong app kế thừa lớp này.
 *  - Tự gắn thanh tiêu đề (Toolbar) màu xanh lên đầu mọi màn hình,
 *    nên layout của từng người KHÔNG cần tự thêm Toolbar.
 *  - Tự chừa chỗ cho thanh trạng thái / thanh điều hướng / bàn phím (Android 15+ vẽ tràn màn hình).
 *  - Có sẵn nút ← quay lại (datTieuDe) và hàm thongBao().
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    public void setContentView(int layoutResID) {
        LinearLayout goc = new LinearLayout(this);
        goc.setOrientation(LinearLayout.VERTICAL);
        goc.setBackgroundColor(ContextCompat.getColor(this, R.color.nen));

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.xanh_chinh));
        toolbar.setTitleTextColor(Color.WHITE);
        goc.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View noiDung = getLayoutInflater().inflate(layoutResID, goc, false);
        goc.addView(noiDung, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        super.setContentView(goc);
        setSupportActionBar(toolbar);
        toolbar.setNavigationIconTint(Color.WHITE);
        WindowCompat.getInsetsController(getWindow(), goc).setAppearanceLightStatusBars(false);

        ViewCompat.setOnApplyWindowInsetsListener(goc, (v, insets) -> {
            Insets he = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            toolbar.setPadding(0, he.top, 0, 0);
            v.setPadding(he.left, 0, he.right, he.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Đặt tiêu đề và hiện / ẩn nút ← quay lại. */
    protected void datTieuDe(String tieuDe, boolean coNutQuayLai) {
        setTitle(tieuDe);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(coNutQuayLai);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    protected void thongBao(String noiDung) {
        Toast.makeText(this, noiDung, Toast.LENGTH_SHORT).show();
    }
}
