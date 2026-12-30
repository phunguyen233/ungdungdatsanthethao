package com.example.datsanthethao.ui.chusan.trangchu;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.core.graphics.Insets;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.ui.chung.taikhoan.DangNhapActivity;
import com.example.datsanthethao.ui.chung.taikhoan.TaiKhoanFragment;
import com.example.datsanthethao.ui.chusan.dondat.DanhSachDonFragment;
import com.example.datsanthethao.ui.chusan.san.DanhSachSanFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * KHUNG CHÍNH sau khi đăng nhập – 4 tab ở thanh điều hướng dưới:
 *  Tổng quan (Dashboard) · Sân · Đơn đặt · Tài khoản.
 * Mỗi tab là 1 Fragment; chuyển tab bằng show/hide nên giữ nguyên vị trí cuộn, ô tìm kiếm…
 */
public class MainActivity extends BaseActivity {

    private static final String KEY_TAB = "tab_dang_chon";

    private BottomNavigationView bottomNav;
    private int tabDangChon = R.id.nav_tong_quan;

    @Override
    protected boolean coThanhTieuDe() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Chưa đăng nhập (hoặc tài khoản đã bị xoá) -> quay về màn Đăng nhập
        if (!PhienDangNhap.daDangNhap(this)) {
            startActivity(new Intent(this, DangNhapActivity.class));
            finish();
            return;
        }
        // Khách hàng / Super Admin không vào khu chủ sân (máy chủ cũng chặn: 403)
        if (PhienDangNhap.manChinh(this) != MainActivity.class) {
            startActivity(new Intent(this, PhienDangNhap.manChinh(this)));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            hienTab(item.getItemId());
            return true;
        });
        bottomNav.setOnItemReselectedListener(item -> { /* bấm lại tab đang mở: không làm gì */ });

        if (savedInstanceState != null) {
            tabDangChon = savedInstanceState.getInt(KEY_TAB, R.id.nav_tong_quan);
        } else {
            tabDangChon = getIntent().getIntExtra(Constants.EXTRA_TAB, R.id.nav_tong_quan);
        }
        bottomNav.setSelectedItemId(tabDangChon);
        hienTab(tabDangChon);
    }

    @Override
    protected void apDungInset(View goc, Insets he) {
        // Thanh trạng thái: từng tab tự chừa (UiUtils.chenInsetTren). Thanh dưới: BottomNavigationView tự chừa.
        goc.setPadding(he.left, 0, he.right, 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, tabDangChon);
    }

    /** Chuyển sang tab khác (gọi từ các Fragment, vd Dashboard bấm "Xem tất cả"). */
    public void chonTab(@IdRes int tab) {
        bottomNav.setSelectedItemId(tab);
    }

    /** Mở tab Đơn đặt với bộ lọc có sẵn (trangThai: Constants.DON_*, null = tất cả). */
    public void moDonDat(String trangThai, boolean chiHomNay) {
        DanhSachDonFragment f = (DanhSachDonFragment) layHoacTaoFragment(R.id.nav_don_dat);
        f.datBoLoc(trangThai, chiHomNay);
        chonTab(R.id.nav_don_dat);
    }

    private void hienTab(@IdRes int tab) {
        tabDangChon = tab;
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction ft = fm.beginTransaction().setReorderingAllowed(true);
        for (int id : new int[]{R.id.nav_tong_quan, R.id.nav_san, R.id.nav_don_dat, R.id.nav_tai_khoan}) {
            Fragment f = fm.findFragmentByTag(tag(id));
            if (id == tab) {
                if (f == null) {
                    ft.add(R.id.khungNoiDung, layHoacTaoFragment(id), tag(id));
                } else {
                    ft.show(f);
                }
            } else if (f != null) {
                ft.hide(f);
            }
        }
        ft.commitNow();
        // Tab Sân / Đơn đặt nền sáng -> icon tối. Tab có header xanh tự đổi theo vị trí cuộn (BaseFragment.lamMoi)
        if (tab == R.id.nav_san || tab == R.id.nav_don_dat) iconThanhTrangThaiToi(true);
    }

    private final java.util.Map<Integer, Fragment> fragmentChuaThem = new java.util.HashMap<>();

    private Fragment layHoacTaoFragment(@IdRes int id) {
        Fragment f = getSupportFragmentManager().findFragmentByTag(tag(id));
        if (f != null) return f;
        f = fragmentChuaThem.get(id);
        if (f != null) return f;
        if (id == R.id.nav_san) f = new DanhSachSanFragment();
        else if (id == R.id.nav_don_dat) f = new DanhSachDonFragment();
        else if (id == R.id.nav_tai_khoan) f = new TaiKhoanFragment();
        else f = new TongQuanFragment();
        fragmentChuaThem.put(id, f);
        return f;
    }

    private static String tag(int id) {
        return "tab_" + id;
    }
}
