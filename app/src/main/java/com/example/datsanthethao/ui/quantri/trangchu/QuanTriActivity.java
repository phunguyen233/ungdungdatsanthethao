package com.example.datsanthethao.ui.quantri.trangchu;

import androidx.fragment.app.Fragment;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.TabActivity;
import com.example.datsanthethao.ui.chung.taikhoan.TaiKhoanFragment;
import com.example.datsanthethao.ui.quantri.duyetchusan.QtChuSanFragment;
import com.example.datsanthethao.ui.quantri.nguoidung.QtTaiKhoanFragment;
import com.example.datsanthethao.ui.quantri.taichinh.QtTaiChinhFragment;

/** App SUPER ADMIN: Tổng quan · Chủ sân (duyệt tài khoản, khoá cơ sở) · Tài chính (rút tiền, hoàn tiền, đối soát) · Người dùng (khoá tài khoản) · Cá nhân (+ danh mục sân chung). */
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
        if (tab == R.id.nav_qt_chu_san) return new QtChuSanFragment();
        if (tab == R.id.nav_qt_tai_chinh) return new QtTaiChinhFragment();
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
        // Tổng quan có header gradient xanh (chữ thanh trạng thái trắng); Cá nhân cũng vậy
        return tab != R.id.nav_qt_ca_nhan && tab != R.id.nav_qt_tong_quan;
    }

    /** Từ Tổng quan bấm "xem chủ sân chờ duyệt". */
    public void moChuSanChoDuyet() {
        QtChuSanFragment f = layFragment(R.id.nav_qt_chu_san);
        f.datLoc(com.example.datsanthethao.common.Constants.CHU_CHO_DUYET);
        chonTab(R.id.nav_qt_chu_san);
    }

    /** Từ Tổng quan bấm 1 việc tài chính: mở tab Tài chính đúng danh sách (QtTaiChinhFragment.RUT_CHO...). */
    public void moTaiChinh(int loc) {
        QtTaiChinhFragment f = layFragment(R.id.nav_qt_tai_chinh);
        f.datLoc(loc);
        chonTab(R.id.nav_qt_tai_chinh);
    }
}
