package com.example.datsanthethao.ui.khachhang.trangchu;

import androidx.fragment.app.Fragment;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.TabActivity;
import com.example.datsanthethao.ui.chung.taikhoan.TaiKhoanFragment;
import com.example.datsanthethao.ui.khachhang.dondat.KhachDonFragment;

/** App KHÁCH HÀNG: Trang chủ (tìm sân) · Đơn của tôi · Tài khoản. */
public class KhachMainActivity extends TabActivity {

    @Override
    protected int menuTab() {
        return R.menu.menu_tab_khach;
    }

    @Override
    protected int tabDau() {
        return R.id.nav_kh_trang_chu;
    }

    @Override
    protected Fragment taoFragment(int tab) {
        if (tab == R.id.nav_kh_don) return new KhachDonFragment();
        if (tab == R.id.nav_kh_tai_khoan) return new TaiKhoanFragment();
        return new KhachTrangChuFragment();
    }

    @Override
    protected Class<?> lopManChinh() {
        return KhachMainActivity.class;
    }

    @Override
    protected boolean nenSang(int tab) {
        return tab == R.id.nav_kh_don; // Trang chủ + Tài khoản có header xanh
    }
}
