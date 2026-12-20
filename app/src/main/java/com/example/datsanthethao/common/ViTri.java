package com.example.datsanthethao.common;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.os.CancellationSignal;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Vị trí: xin quyền, lấy vị trí hiện tại của máy, đổi địa chỉ thành toạ độ, định dạng khoảng cách.
 * Dùng cho khách (tìm sân gần nhất) và chủ sân (ghim vị trí cơ sở).
 */
public final class ViTri {

    /** Quyền cần xin (gần đúng là đủ để xếp sân theo khoảng cách; chính xác thì tốt hơn khi ghim cơ sở). */
    public static final String[] QUYEN = {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};

    /** Vị trí gần nhất đã lấy được trong lần chạy này của app (dùng lại khi mở màn khác). */
    private static double[] ganNhat;

    private ViTri() {
    }

    public static boolean coQuyen(Context c) {
        return ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** {vĩ độ, kinh độ} đã biết gần nhất, hoặc null. */
    @Nullable
    public static double[] daBiet() {
        return ganNhat;
    }

    /**
     * Lấy vị trí hiện tại (đã có quyền). Trả về trên luồng chính: {vĩ độ, kinh độ} hoặc null nếu không lấy được
     * (tắt định vị, không có tín hiệu…). Thử vị trí mới trước, không có thì dùng vị trí cũ gần nhất của máy.
     */
    @SuppressWarnings("MissingPermission")
    public static void layHienTai(Context ctx, Consumer<double[]> xong) {
        Context c = ctx.getApplicationContext();
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null || !coQuyen(c)) {
            xong.accept(null);
            return;
        }
        String nguon = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                : lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER : null;
        if (nguon == null) {
            xong.accept(viTriCu(lm));
            return;
        }
        boolean[] daTra = {false};
        CancellationSignal huy = new CancellationSignal();
        android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        // Quá 8 giây chưa có thì dùng vị trí cũ
        h.postDelayed(() -> {
            if (daTra[0]) return;
            daTra[0] = true;
            huy.cancel();
            xong.accept(viTriCu(lm));
        }, 8000);
        LocationManagerCompat.getCurrentLocation(lm, nguon, huy, ContextCompat.getMainExecutor(c), loc -> {
            if (daTra[0]) return;
            daTra[0] = true;
            xong.accept(loc != null ? ghiNho(loc) : viTriCu(lm));
        });
    }

    @SuppressWarnings("MissingPermission")
    @Nullable
    private static double[] viTriCu(LocationManager lm) {
        Location tot = null;
        for (String p : lm.getProviders(true)) {
            Location l = lm.getLastKnownLocation(p);
            if (l != null && (tot == null || l.getTime() > tot.getTime())) tot = l;
        }
        return tot == null ? ganNhat : ghiNho(tot);
    }

    private static double[] ghiNho(Location l) {
        ganNhat = new double[]{l.getLatitude(), l.getLongitude()};
        return ganNhat;
    }

    /** Địa chỉ -> {vĩ độ, kinh độ}; null nếu không tìm thấy / không có mạng. Gọi trong ChayNen (chạy chặn). */
    @Nullable
    @SuppressWarnings("deprecation")
    public static double[] timToaDo(Context c, String diaChi) {
        if (diaChi == null || diaChi.trim().isEmpty() || !Geocoder.isPresent()) return null;
        try {
            List<Address> ds = new Geocoder(c, new Locale("vi", "VN")).getFromLocationName(diaChi.trim() + ", Việt Nam", 1);
            if (ds == null || ds.isEmpty()) return null;
            return new double[]{ds.get(0).getLatitude(), ds.get(0).getLongitude()};
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    /** 0.65 -> "650 m", 1.234 -> "1,2 km", 23.4 -> "23 km". */
    public static String dinhDang(double km) {
        if (km < 1) return Math.max(50, Math.round(km * 20) * 50) + " m";
        if (km < 10) return String.format(new Locale("vi", "VN"), "%.1f km", km);
        return Math.round(km) + " km";
    }
}
