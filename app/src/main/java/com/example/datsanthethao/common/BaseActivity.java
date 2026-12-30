package com.example.datsanthethao.common;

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
import com.google.android.material.snackbar.Snackbar;

/**
 * FILE CHUNG – mọi Activity trong app kế thừa lớp này.
 *  - Tự gắn thanh tiêu đề (Toolbar) nền sáng lên đầu màn hình,
 *    nên layout của từng người KHÔNG cần tự thêm Toolbar.
 *    Màn nào không cần Toolbar (Đăng nhập, Trang chủ…) thì override coThanhTieuDe() trả về false.
 *  - Tự chừa chỗ cho thanh trạng thái / thanh điều hướng / bàn phím (Android 15+ vẽ tràn màn hình).
 *  - Có sẵn nút ← quay lại (datTieuDe) và hàm thongBao().
 */
public abstract class BaseActivity extends AppCompatActivity {

    /** Dài hơn mức này thì Toast (tối đa 2 dòng) không hiện hết câu. */
    private static final int DAI_TOI_DA_TOAST = 70;

    /** false = màn hình tự vẽ phần đầu (không có Toolbar). */
    protected boolean coThanhTieuDe() {
        return true;
    }

    /**
     * Chỉ gọi khi coThanhTieuDe() = false: chừa chỗ cho thanh hệ thống + bàn phím.
     * Mặc định đệm cả 4 phía của view gốc; override để tự xử lý (vd cho nền tràn dưới thanh trạng thái).
     */
    protected void apDungInset(View goc, Insets he) {
        goc.setPadding(he.left, he.top, he.right, he.bottom);
    }

    @Override
    public void setContentView(int layoutResID) {
        if (!coThanhTieuDe()) {
            View noiDung = getLayoutInflater().inflate(layoutResID, null, false);
            super.setContentView(noiDung);
            ViewCompat.setOnApplyWindowInsetsListener(noiDung, (v, insets) -> {
                apDungInset(v, insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime()));
                return insets;
            });
            return;
        }

        LinearLayout goc = new LinearLayout(this);
        goc.setOrientation(LinearLayout.VERTICAL);
        goc.setBackgroundColor(ContextCompat.getColor(this, R.color.nen));

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.nen));
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.chu_chinh));
        toolbar.setTitleTextAppearance(this, R.style.TextAppearance_DatSan_TitleLarge);
        goc.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View noiDung = getLayoutInflater().inflate(layoutResID, goc, false);
        goc.addView(noiDung, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        super.setContentView(goc);
        setSupportActionBar(toolbar);
        toolbar.setNavigationIconTint(ContextCompat.getColor(this, R.color.chu_chinh));
        WindowCompat.getInsetsController(getWindow(), goc).setAppearanceLightStatusBars(!UiUtils.laCheDoToi(this));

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

    /** Đổi màu icon thanh trạng thái: true = icon tối (nền sáng), false = icon trắng (nền xanh). */
    protected void iconThanhTrangThaiToi(boolean toi) {
        // Giao diện tối: nền tối nên icon luôn sáng
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(toi && !UiUtils.laCheDoToi(this));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    public void thongBao(String noiDung) {
        if (noiDung != null && noiDung.length() > DAI_TOI_DA_TOAST && !isFinishing()) {
            thongBaoNhe(noiDung); // Android chỉ cho Toast 2 dòng, câu dài sẽ bị cắt
            return;
        }
        Toast.makeText(this, noiDung, Toast.LENGTH_SHORT).show();
    }

    /** Thông báo dạng Snackbar ở đáy màn hình (đẹp hơn Toast, dùng khi màn hình vẫn còn mở). */
    public void thongBaoNhe(String noiDung) {
        View goc = findViewById(android.R.id.content);
        if (goc == null) {
            Toast.makeText(this, noiDung, Toast.LENGTH_LONG).show();
            return;
        }
        boolean dai = noiDung != null && noiDung.length() > DAI_TOI_DA_TOAST;
        Snackbar.make(goc, noiDung, dai ? Snackbar.LENGTH_LONG : Snackbar.LENGTH_SHORT).setTextMaxLines(5).show();
    }
}
