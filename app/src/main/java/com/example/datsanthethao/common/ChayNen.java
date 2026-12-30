package com.example.datsanthethao.common;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.example.datsanthethao.data.ApiClient;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Chạy việc có mạng (gọi DAO) ở luồng nền rồi trả kết quả về luồng giao diện.
 * Android cấm gọi mạng trên luồng giao diện, nên MỌI lời gọi DAO đều đi qua đây:
 *
 *   ChayNen.chay(this, () -> sanDAO.layTatCa(), ds -> adapter.capNhat(ds));
 *
 * Nếu màn hình đã đóng khi có kết quả thì bỏ qua. Lỗi mạng / máy chủ tự hiện Toast,
 * hoặc truyền thêm khiLoi để tự xử lý.
 */
public final class ChayNen {

    private static final ExecutorService LUONG_NEN = Executors.newFixedThreadPool(4);
    private static final Handler LUONG_GIAO_DIEN = new Handler(Looper.getMainLooper());

    private ChayNen() {
    }

    public interface Viec<T> {
        T chay() throws Exception;
    }

    public interface KetQua<T> {
        void nhan(T ketQua);
    }

    public interface KhiLoi {
        void nhan(String thongBao);
    }

    /** @param chu Activity hoặc Fragment đang mở (để biết màn hình còn sống không). */
    public static <T> void chay(LifecycleOwner chu, Viec<T> viec, KetQua<T> ketQua) {
        chay(chu, viec, ketQua, null);
    }

    public static <T> void chay(LifecycleOwner chu, Viec<T> viec, KetQua<T> ketQua, KhiLoi khiLoi) {
        Context app = layContext(chu);
        LUONG_NEN.execute(() -> {
            T kq = null;
            String loi = null;
            boolean hetPhien = false;
            try {
                kq = viec.chay();
            } catch (ApiClient.ApiException e) {
                loi = e.thongBao();
                hetPhien = "phien_het_han".equals(e.loi) || "chua_dang_nhap".equals(e.loi)
                        || "tai_khoan_bi_khoa".equals(e.loi);
            } catch (Exception e) {
                loi = "Có lỗi xảy ra: " + e.getMessage();
            }
            final T ketQuaCuoi = kq;
            final String loiCuoi = loi;
            final boolean canDangNhapLai = hetPhien;
            LUONG_GIAO_DIEN.post(() -> {
                if (!conSong(chu)) return;
                if (canDangNhapLai && app != null && PhienDangNhap.daDangNhap(app)) {
                    veDangNhap(app, loiCuoi);
                    return;
                }
                if (loiCuoi == null) {
                    if (ketQua != null) ketQua.nhan(ketQuaCuoi);
                } else if (khiLoi != null) {
                    khiLoi.nhan(loiCuoi);
                } else if (chu instanceof BaseActivity) {
                    ((BaseActivity) chu).thongBao(loiCuoi);
                } else if (chu instanceof BaseFragment) {
                    ((BaseFragment) chu).thongBao(loiCuoi);
                } else if (app != null) {
                    Toast.makeText(app, loiCuoi, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    /** Phiên hết hạn hoặc tài khoản vừa bị khoá: đăng xuất, về màn Đăng nhập và báo lý do. */
    private static void veDangNhap(Context app, String lyDo) {
        PhienDangNhap.dangXuat(app);
        app.startActivity(new Intent(app, com.example.datsanthethao.ui.chung.taikhoan.DangNhapActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        Toast.makeText(app, lyDo, Toast.LENGTH_LONG).show();
    }

    private static boolean conSong(LifecycleOwner chu) {
        if (chu instanceof Fragment && !((Fragment) chu).isAdded()) return false;
        return chu.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.CREATED);
    }

    private static Context layContext(LifecycleOwner chu) {
        if (chu instanceof Fragment) {
            Context c = ((Fragment) chu).getContext();
            return c == null ? null : c.getApplicationContext();
        }
        if (chu instanceof Context) return ((Context) chu).getApplicationContext();
        return null;
    }
}
