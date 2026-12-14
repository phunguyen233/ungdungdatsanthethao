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

    protected void thongBao(String noiDung) {
        Toast.makeText(requireContext(), noiDung, Toast.LENGTH_SHORT).show();
    }
}
