package com.example.datsanthethao.common;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.MenuRes;
import androidx.core.graphics.Insets;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.datsanthethao.R;
import com.example.datsanthethao.ui.chung.taikhoan.DangNhapActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.HashMap;
import java.util.Map;

/**
 * Khung màn chính có thanh tab dưới, dùng chung cho app Khách hàng và app Super Admin.
 * Lớp con chỉ khai báo menu tab, tab mở đầu và Fragment của từng tab. Fragment được giữ lại khi đổi tab.
 */
public abstract class TabActivity extends BaseActivity {

    private static final String KEY_TAB = "tab_dang_chon";
    private BottomNavigationView bottomNav;
    private int tabDangChon;
    private final Map<Integer, Fragment> fragmentChuaThem = new HashMap<>();

    @MenuRes
    protected abstract int menuTab();

    @IdRes
    protected abstract int tabDau();

    protected abstract Fragment taoFragment(@IdRes int tab);

    /** Vai trò được vào màn này (sai vai trò thì chuyển về màn chính của vai trò đó). */
    protected abstract Class<?> lopManChinh();

    @Override
    protected boolean coThanhTieuDe() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!PhienDangNhap.daDangNhap(this)) {
            startActivity(new Intent(this, DangNhapActivity.class));
            finish();
            return;
        }
        if (PhienDangNhap.manChinh(this) != lopManChinh()) {
            startActivity(new Intent(this, PhienDangNhap.manChinh(this)));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.getMenu().clear();
        bottomNav.inflateMenu(menuTab());
        bottomNav.setOnItemSelectedListener(item -> {
            hienTab(item.getItemId());
            return true;
        });
        bottomNav.setOnItemReselectedListener(item -> { });
        tabDangChon = savedInstanceState != null ? savedInstanceState.getInt(KEY_TAB, tabDau())
                : getIntent().getIntExtra(Constants.EXTRA_TAB, tabDau());
        bottomNav.setSelectedItemId(tabDangChon);
        hienTab(tabDangChon);
    }

    @Override
    protected void apDungInset(View goc, Insets he) {
        goc.setPadding(he.left, 0, he.right, 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, tabDangChon);
    }

    /** Mở lại màn (vd vừa đặt sân xong) kèm EXTRA_TAB: chuyển sang tab đó. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        int tab = intent.getIntExtra(Constants.EXTRA_TAB, 0);
        if (tab != 0 && bottomNav != null) chonTab(tab);
    }

    public void chonTab(@IdRes int tab) {
        bottomNav.setSelectedItemId(tab);
    }

    @SuppressWarnings("unchecked")
    public <T extends Fragment> T layFragment(@IdRes int tab) {
        Fragment f = getSupportFragmentManager().findFragmentByTag(tag(tab));
        if (f == null) f = fragmentChuaThem.get(tab);
        if (f == null) {
            f = taoFragment(tab);
            fragmentChuaThem.put(tab, f);
        }
        return (T) f;
    }

    private void hienTab(@IdRes int tab) {
        tabDangChon = tab;
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction ft = fm.beginTransaction().setReorderingAllowed(true);
        for (int i = 0; i < bottomNav.getMenu().size(); i++) {
            int id = bottomNav.getMenu().getItem(i).getItemId();
            Fragment f = fm.findFragmentByTag(tag(id));
            if (id == tab) {
                if (f == null) ft.add(R.id.khungNoiDung, layFragment(id), tag(id));
                else ft.show(f);
            } else if (f != null) {
                ft.hide(f);
            }
        }
        ft.commitNow();
        iconThanhTrangThaiToi(nenSang(tab));
    }

    /** Tab có nền sáng (icon thanh trạng thái tối). Tab có header xanh tự đổi theo vị trí cuộn. */
    protected boolean nenSang(@IdRes int tab) {
        return true;
    }

    private static String tag(int id) {
        return "tab_" + id;
    }
}
