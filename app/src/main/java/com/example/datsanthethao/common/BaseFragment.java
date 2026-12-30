package com.example.datsanthethao.common;

import android.widget.Toast;

import androidx.fragment.app.Fragment;

/**
 * Fragment của các tab trong MainActivity.
 * lamMoi() được gọi mỗi khi tab hiện ra (mở tab, quay lại từ màn khác) để số liệu luôn mới.
 */
public abstract class BaseFragment extends Fragment {

    /** Tải lại dữ liệu lên giao diện. */
    protected abstract void lamMoi();

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) lamMoi();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && isResumed()) lamMoi();
    }

    /** Gắn "kéo xuống để làm mới" (màu theo app) – khi kéo sẽ gọi lamMoi(). */
    protected void ganKeoLamMoi(androidx.swiperefreshlayout.widget.SwipeRefreshLayout keo) {
        keo.setColorSchemeResources(com.example.datsanthethao.R.color.xanh_chinh);
        keo.setProgressBackgroundColorSchemeResource(com.example.datsanthethao.R.color.be_mat);
        keo.setOnRefreshListener(this::lamMoi);
    }

    /** Báo lỗi tải dữ liệu và tắt vòng xoay "kéo để làm mới" (nếu có). */
    protected void loiTai(androidx.swiperefreshlayout.widget.SwipeRefreshLayout keo, String loi) {
        if (keo != null) keo.setRefreshing(false);
        if (getContext() != null) thongBao(loi);
    }

    protected void thongBao(String noiDung) {
        if (getActivity() instanceof BaseActivity) {
            ((BaseActivity) getActivity()).thongBao(noiDung);
            return;
        }
        if (getContext() != null) Toast.makeText(getContext(), noiDung, Toast.LENGTH_LONG).show();
    }
}
