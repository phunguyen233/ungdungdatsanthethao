package com.example.datsanthethao.ui.quantri;

import androidx.fragment.app.Fragment;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.TabActivity;
import com.example.datsanthethao.ui.taikhoan.TaiKhoanFragment;

/** App SUPER ADMIN: Tổng quan · Cơ sở (duyệt / khoá) · Người dùng (khoá tài khoản) · Cá nhân (+ danh mục sân chung). */
public class QuanTriActivity extends TabActivity {

    @Override
    protected int menuTab() {
        return R.menu.menu_tab_quan_tri;
    }

    @Override
    protected int tabDau() {
        return R.id.nav_qt_tong_quan;
    }

    @Override
    protected Fragment taoFragment(int tab) {
        if (tab == R.id.nav_qt_co_so) return new QtCoSoFragment();
        if (tab == R.id.nav_qt_tai_khoan_ds) return new QtTaiKhoanFragment();
        if (tab == R.id.nav_qt_ca_nhan) return new TaiKhoanFragment();
        return new QtTongQuanFragment();
    }

    @Override
    protected Class<?> lopManChinh() {
        return QuanTriActivity.class;
    }

    @Override
    protected boolean nenSang(int tab) {
        return tab != R.id.nav_qt_ca_nhan;
    }

    /** Từ Tổng quan bấm "xem cơ sở chờ duyệt". */
    public void moCoSoChoDuyet() {
        QtCoSoFragment f = layFragment(R.id.nav_qt_co_so);
        f.datLoc(com.example.datsanthethao.common.Constants.CO_SO_CHO_DUYET);
        chonTab(R.id.nav_qt_co_so);
    }
}
