package com.example.datsanthethao.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.datsanthethao.R;

import java.util.Calendar;
import java.util.Locale;

/** FILE CHUNG – tiện ích giao diện dùng lại giữa các màn hình. */
public final class UiUtils {

    private UiUtils() {
    }

    /** Máy đang bật giao diện tối? */
    public static boolean laCheDoToi(Context c) {
        return (c.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    public static int dp(Context c, int giaTri) {
        return Math.round(giaTri * c.getResources().getDisplayMetrics().density);
    }

    @ColorInt
    public static int mau(Context c, @ColorRes int res) {
        return ContextCompat.getColor(c, res);
    }

    /** Nền nhạt (~12% độ đậm) của một màu – dùng cho nhãn, ô icon. */
    @ColorInt
    public static int mauNhat(@ColorInt int mau) {
        return ColorUtils.setAlphaComponent(mau, 0x24);
    }

    /** Tô nhãn dạng "soft pill": chữ màu đậm trên nền cùng màu nhạt. */
    public static void toNhan(TextView tv, String chu, @ColorRes int mauRes) {
        int m = mau(tv.getContext(), mauRes);
        tv.setText(chu);
        tv.setTextColor(m);
        tv.setBackgroundTintList(ColorStateList.valueOf(mauNhat(m)));
    }

    /** Tô ô icon tròn/vuông: icon màu đậm, nền nhạt. */
    public static void toIcon(android.widget.ImageView iv, @ColorRes int mauRes) {
        int m = mau(iv.getContext(), mauRes);
        iv.setImageTintList(ColorStateList.valueOf(m));
        iv.setBackgroundTintList(ColorStateList.valueOf(mauNhat(m)));
    }

    // ===== Danh mục sân -> màu + icon =====
    /** Mã biểu tượng chọn được cho danh mục (cùng thứ tự với TEN_BIEU_TUONG). */
    public static final String[] BIEU_TUONG = {"bong_da", "cau_long", "tennis", "bong_ro", "pickleball", "khac"};
    public static final String[] TEN_BIEU_TUONG = {"Bóng đá", "Cầu lông", "Tennis", "Bóng rổ", "Pickleball", "Khác"};
    /** Mã màu chọn được cho danh mục. */
    public static final String[] MAU_DANH_MUC = {"xanh_chinh", "xanh_duong", "cam", "hong", "tim", "mau_do", "xanh_ngoc"};

    @ColorRes
    public static int mauTheoMa(String ma) {
        if ("xanh_duong".equals(ma)) return R.color.xanh_duong;
        if ("cam".equals(ma)) return R.color.cam;
        if ("hong".equals(ma)) return R.color.hong;
        if ("tim".equals(ma)) return R.color.tim;
        if ("mau_do".equals(ma)) return R.color.mau_do;
        if ("xanh_ngoc".equals(ma)) return R.color.xanh_ngoc;
        return R.color.xanh_chinh;
    }

    @DrawableRes
    public static int iconTheoBieuTuong(String bt) {
        if ("cau_long".equals(bt) || "tennis".equals(bt) || "pickleball".equals(bt)) return R.drawable.ic_vot;
        if ("bong_ro".equals(bt)) return R.drawable.ic_bong_ro;
        if ("bong_da".equals(bt)) return R.drawable.ic_bong;
        return R.drawable.ic_san;
    }

    @DrawableRes
    public static int hinhTheoBieuTuong(String bt) {
        if ("cau_long".equals(bt)) return R.drawable.hinh_san_cau_long;
        if ("tennis".equals(bt) || "khac".equals(bt)) return R.drawable.hinh_san_tennis;
        if ("pickleball".equals(bt)) return R.drawable.hinh_san_pickleball;
        if ("bong_ro".equals(bt)) return R.drawable.hinh_san_bong_ro;
        return R.drawable.hinh_san_bong_da;
    }

    /** Màu của loại sân: theo danh mục (nếu đã tải), không thì đoán theo tên. */
    @ColorRes
    public static int mauLoaiSan(String loai) {
        com.example.datsanthethao.model.DanhMucSan dm = com.example.datsanthethao.model.DanhMucSan.timTheoTen(loai);
        if (dm != null) return mauTheoMa(dm.getMau());
        if ("Cầu lông".equals(loai)) return R.color.xanh_duong;
        if ("Tennis".equals(loai)) return R.color.cam;
        if ("Bóng rổ".equals(loai)) return R.color.hong;
        if ("Pickleball".equals(loai)) return R.color.tim;
        return R.color.xanh_chinh; // Bóng đá mini
    }

    /** Minh hoạ mặt sân (vạch kẻ trắng) theo loại sân. */
    @DrawableRes
    public static int hinhSan(String loai) {
        com.example.datsanthethao.model.DanhMucSan dm = com.example.datsanthethao.model.DanhMucSan.timTheoTen(loai);
        if (dm != null) return hinhTheoBieuTuong(dm.getBieuTuong());
        if ("Cầu lông".equals(loai)) return R.drawable.hinh_san_cau_long;
        if ("Tennis".equals(loai)) return R.drawable.hinh_san_tennis;
        if ("Pickleball".equals(loai)) return R.drawable.hinh_san_pickleball;
        if ("Bóng rổ".equals(loai)) return R.drawable.hinh_san_bong_ro;
        return R.drawable.hinh_san_bong_da;
    }

    @DrawableRes
    public static int iconLoaiSan(String loai) {
        com.example.datsanthethao.model.DanhMucSan dm = com.example.datsanthethao.model.DanhMucSan.timTheoTen(loai);
        if (dm != null) return iconTheoBieuTuong(dm.getBieuTuong());
        if ("Cầu lông".equals(loai) || "Tennis".equals(loai) || "Pickleball".equals(loai)) {
            return R.drawable.ic_vot;
        }
        if ("Bóng rổ".equals(loai)) return R.drawable.ic_bong_ro;
        return R.drawable.ic_bong;
    }

    // ===== Trạng thái -> màu =====
    @ColorRes
    public static int mauTrangThaiSan(String tt) {
        if (Constants.SAN_HOAT_DONG.equals(tt)) return R.color.xanh_chinh;
        if (Constants.SAN_BAO_TRI.equals(tt)) return R.color.cam;
        return R.color.chu_phu;
    }

    @ColorRes
    public static int mauTrangThaiDon(String tt) {
        if (Constants.DON_CHO_XAC_NHAN.equals(tt)) return R.color.cam;
        if (Constants.DON_DA_XAC_NHAN.equals(tt)) return R.color.xanh_duong;
        if (Constants.DON_DA_HUY.equals(tt) || Constants.DON_TU_CHOI.equals(tt)) return R.color.mau_do;
        return R.color.xanh_chinh; // hoàn thành
    }

    @ColorRes
    public static int mauTrangThaiCoSo(String tt) {
        if (Constants.CO_SO_BI_KHOA.equals(tt)) return R.color.mau_do;
        return R.color.xanh_chinh;
    }

    /** Màu trạng thái tài khoản chủ sân: chờ duyệt cam, đã duyệt xanh, bị từ chối đỏ. */
    @ColorRes
    public static int mauTrangThaiChu(String tt) {
        if (Constants.CHU_DA_DUYET.equals(tt)) return R.color.xanh_chinh;
        if (Constants.CHU_TU_CHOI.equals(tt)) return R.color.mau_do;
        return R.color.cam;
    }

    // ===== Chữ =====
    /** "Nguyễn Văn An" -> "NA" (chữ cái đầu của từ đầu và từ cuối). */
    public static String chuCaiDau(String hoTen) {
        if (hoTen == null || hoTen.trim().isEmpty()) return "?";
        String[] tu = hoTen.trim().split("\\s+");
        String kq = tu[0].substring(0, 1);
        if (tu.length > 1) kq += tu[tu.length - 1].substring(0, 1);
        return kq.toUpperCase(Locale.forLanguageTag("vi"));
    }

    public static String loiChao() {
        int gio = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (gio < 11) return "Chào buổi sáng";
        if (gio < 14) return "Chào buổi trưa";
        if (gio < 18) return "Chào buổi chiều";
        return "Chào buổi tối";
    }

    private static final String[] THU = {"Chủ nhật", "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy"};
    private static final String[] THU_NGAN = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};

    public static String thu(Calendar c) {
        return THU[c.get(Calendar.DAY_OF_WEEK) - 1];
    }

    public static String thuNgan(Calendar c) {
        return THU_NGAN[c.get(Calendar.DAY_OF_WEEK) - 1];
    }

    /** "Thứ hai, 14/12/2026" */
    public static String homNayDayDu() {
        Calendar c = Calendar.getInstance();
        return thu(c) + ", " + FormatUtils.ngayDbSangVn(FormatUtils.homNay());
    }

    /** "2026-12-14" -> Calendar */
    public static Calendar ngayDbSangLich(String ngayDb) {
        String[] p = ngayDb.split("-");
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        return c;
    }

    // ===== Tràn viền (edge-to-edge) =====
    /**
     * Tab có header xanh tràn dưới thanh trạng thái: khi cuộn qua header thì hiện nền sáng phía sau
     * thanh trạng thái và đổi icon sang màu tối để không bị chìm vào nội dung.
     */
    public static void ganNenThanhTrangThai(androidx.core.widget.NestedScrollView cuon, View nen, View header,
                                            android.app.Activity activity) {
        ViewCompat.setOnApplyWindowInsetsListener(nen, (view, insets) -> {
            android.view.ViewGroup.LayoutParams lp = view.getLayoutParams();
            lp.height = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            view.setLayoutParams(lp);
            return insets;
        });
        cuon.setOnScrollChangeListener((androidx.core.widget.NestedScrollView.OnScrollChangeListener)
                (v, x, y, xCu, yCu) -> capNhatNenThanhTrangThai(cuon, nen, header, activity));
    }

    /** Gọi lại khi tab hiện ra để đồng bộ màu icon thanh trạng thái với vị trí cuộn hiện tại. */
    public static void capNhatNenThanhTrangThai(androidx.core.widget.NestedScrollView cuon, View nen, View header,
                                                android.app.Activity activity) {
        int cuonToiDa = cuon.getChildCount() > 0 ? cuon.getChildAt(0).getHeight() - cuon.getHeight() : 0;
        int nguong = Math.max(1, Math.min(header.getHeight() - nen.getHeight() * 2, cuonToiDa));
        float tiLe = Math.min(1f, cuon.getScrollY() / (float) nguong);
        nen.setAlpha(tiLe);
        androidx.core.view.WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView())
                .setAppearanceLightStatusBars(tiLe >= 1f && !laCheDoToi(activity));
    }

    /**
     * Cộng thêm chiều cao thanh trạng thái vào paddingTop của view
     * (dùng cho header nằm sát mép trên màn hình, để nền tràn dưới thanh trạng thái).
     */
    public static void chenInsetTren(View v) {
        final int dauTren = v.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(v, (view, insets) -> {
            int tren = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            view.setPadding(view.getPaddingLeft(), dauTren + tren, view.getPaddingRight(), view.getPaddingBottom());
            return insets;
        });
        if (v.isAttachedToWindow()) {
            ViewCompat.requestApplyInsets(v);
        } else {
            v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View view) {
                    view.removeOnAttachStateChangeListener(this);
                    ViewCompat.requestApplyInsets(view);
                }

                @Override
                public void onViewDetachedFromWindow(View view) {
                }
            });
        }
    }
}
