package com.example.datsanthethao.ui.quantri.adapter;

import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.google.android.material.button.MaterialButton;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 1 thẻ trong danh sách của Super Admin (item_qt_the): ảnh chữ cái hoặc icon, tên, dòng phụ, nhãn trạng thái,
 * số tiền nổi bật, chip số liệu, khối thông tin nhãn – giá trị, lý do, chân thẻ (thời gian) và tối đa 2 nút.
 * Gọi datLai() đầu mỗi lần gắn dữ liệu rồi chỉ bật những phần cần.
 */
public class TheQt extends RecyclerView.ViewHolder {

    private static final int[] MAU_ANH = {R.color.xanh_duong, R.color.tim, R.color.cam, R.color.hong,
            R.color.xanh_ngoc, R.color.xanh_chinh};

    final TextView tvAnh, tvTen, tvPhu, tvTrangThai, tvSoTien, tvLyDo, tvChan;
    public final ImageView ivAnh, ivKhoa;
    final LinearLayout hangChip, khungThongTin, hangNut;
    final MaterialButton btnChinh, btnPhu;
    final Space khoangNut;

    TheQt(View v) {
        super(v);
        tvAnh = v.findViewById(R.id.tvAnh);
        ivAnh = v.findViewById(R.id.ivAnh);
        ivKhoa = v.findViewById(R.id.ivKhoa);
        tvTen = v.findViewById(R.id.tvTen);
        tvPhu = v.findViewById(R.id.tvPhu);
        tvTrangThai = v.findViewById(R.id.tvTrangThai);
        tvSoTien = v.findViewById(R.id.tvSoTien);
        hangChip = v.findViewById(R.id.hangChip);
        khungThongTin = v.findViewById(R.id.khungThongTin);
        tvLyDo = v.findViewById(R.id.tvLyDo);
        tvChan = v.findViewById(R.id.tvChan);
        thuNhoIcon(tvChan, 14);
        thuNhoIcon(v.findViewById(R.id.tvLyDo), 18);
        hangNut = v.findViewById(R.id.hangNut);
        btnChinh = v.findViewById(R.id.btnChinh);
        btnPhu = v.findViewById(R.id.btnPhu);
        khoangNut = v.findViewById(R.id.khoangNut);
    }

    public static TheQt tao(ViewGroup p) {
        return new TheQt(LayoutInflater.from(p.getContext()).inflate(R.layout.item_qt_the, p, false));
    }

    public void datLai() {
        tvAnh.setVisibility(View.VISIBLE);
        ivAnh.setVisibility(View.GONE);
        ivKhoa.setVisibility(View.GONE);
        tvPhu.setVisibility(View.VISIBLE);
        tvSoTien.setVisibility(View.GONE);
        hangChip.removeAllViews();
        hangChip.setVisibility(View.GONE);
        khungThongTin.removeAllViews();
        khungThongTin.setVisibility(View.GONE);
        tvLyDo.setVisibility(View.GONE);
        tvChan.setVisibility(View.GONE);
        hangNut.setVisibility(View.GONE);
        btnChinh.setVisibility(View.GONE);
        btnPhu.setVisibility(View.GONE);
        khoangNut.setVisibility(View.GONE);
        itemView.setOnClickListener(null);
        itemView.setClickable(false);
    }

    // ===== Đầu thẻ =====

    /** Ảnh đại diện = chữ cái đầu của tên; màu cố định theo tên (cùng người luôn cùng màu). */
    public void anhChu(String hoTen) {
        int m = mau(MAU_ANH[Math.abs((hoTen == null ? "" : hoTen).hashCode()) % MAU_ANH.length]);
        tvAnh.setText(UiUtils.chuCaiDau(hoTen));
        tvAnh.setTextColor(m);
        tvAnh.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(m)));
    }

    public void anhIcon(@DrawableRes int icon, @ColorRes int mau) {
        tvAnh.setVisibility(View.GONE);
        ivAnh.setVisibility(View.VISIBLE);
        ivAnh.setImageResource(icon);
        UiUtils.toIcon(ivAnh, mau);
    }

    public void tieuDe(String ten, @Nullable String phu) {
        tvTen.setText(ten);
        tvPhu.setText(phu);
        tvPhu.setVisibility(phu == null || phu.isEmpty() ? View.GONE : View.VISIBLE);
    }

    public void trangThai(String chu, @ColorRes int mau) {
        UiUtils.toNhan(tvTrangThai, chu, mau);
    }

    public void soTien(String chu, @ColorRes int mau) {
        tvSoTien.setVisibility(View.VISIBLE);
        tvSoTien.setText(chu);
        tvSoTien.setTextColor(mau(mau));
    }

    /** Chip nhỏ có icon (vd "3 cơ sở", "12 đơn"). */
    public void chip(@DrawableRes int icon, String chu) {
        hangChip.setVisibility(View.VISIBLE);
        TextView c = new TextView(itemView.getContext());
        c.setText(chu);
        c.setTextSize(12.5f);
        c.setTextColor(mau(R.color.chu_chinh));
        c.setBackgroundResource(R.drawable.bg_nhan_trang_thai);
        c.setBackgroundTintList(ColorStateList.valueOf(mau(R.color.xam_nhat)));
        int p = dp(10), pd = dp(5);
        c.setPadding(dp(8), pd, p, pd);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setCompoundDrawablePadding(dp(5));
        android.graphics.drawable.Drawable d = ContextCompat.getDrawable(itemView.getContext(), icon);
        if (d != null) {
            d = d.mutate();
            d.setBounds(0, 0, dp(15), dp(15));
            d.setTint(mau(R.color.chu_phu));
            c.setCompoundDrawablesRelative(d, null, null, null);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(6));
        hangChip.addView(c, lp);
    }

    // ===== Khối thông tin =====

    /** Hàng nhãn (trái, mờ) – giá trị (phải, đậm). */
    public View thongTin(String nhan, String giaTri) {
        return thongTin(nhan, null, giaTri, R.color.chu_chinh, false);
    }

    /**
     * Hàng thông tin: bên trái tiêu đề (+ dòng dưới tuỳ chọn), bên phải giá trị màu mauPhai.
     * tieuDeDam = true: tiêu đề chữ đậm màu chính (dùng cho danh sách cơ sở); false: nhãn mờ.
     */
    public View thongTin(String trai, @Nullable String duoi, String phai, @ColorRes int mauPhai, boolean tieuDeDam) {
        khungThongTin.setVisibility(View.VISIBLE);
        if (khungThongTin.getChildCount() > 0) {
            View vach = new View(itemView.getContext());
            vach.setBackgroundColor(mau(R.color.vien));
            khungThongTin.addView(vach, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
        LinearLayout h = new LinearLayout(itemView.getContext());
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(0, dp(8), 0, dp(8));
        LinearLayout trai_ = new LinearLayout(itemView.getContext());
        trai_.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(itemView.getContext());
        t.setText(trai);
        t.setTextSize(13);
        t.setTextColor(mau(tieuDeDam ? R.color.chu_chinh : R.color.chu_phu));
        if (tieuDeDam) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        trai_.addView(t);
        if (duoi != null && !duoi.isEmpty()) {
            TextView d = new TextView(itemView.getContext());
            d.setText(duoi);
            d.setTextSize(12);
            d.setTextColor(mau(R.color.chu_phu));
            trai_.addView(d);
        }
        // Hàng cơ sở (tiêu đề đậm) nhường chỗ cho tên + địa chỉ; hàng nhãn – giá trị chia đôi
        float wTrai = phai == null ? 1 : tieuDeDam ? 0.72f : 0.42f;
        h.addView(trai_, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, wTrai));
        if (phai != null) {
            TextView p = new TextView(itemView.getContext());
            p.setText(phai);
            p.setTextSize(13);
            p.setGravity(Gravity.END);
            p.setTextColor(mau(mauPhai));
            p.setTypeface(p.getTypeface(), android.graphics.Typeface.BOLD);
            p.setTextIsSelectable(false);
            h.addView(p, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1 - wTrai));
        }
        khungThongTin.addView(h);
        return h;
    }

    /** Hàng thông tin có nút sao chép ở cuối. */
    public void thongTinChep(String nhan, String giaTri, Runnable chep) {
        LinearLayout h = (LinearLayout) thongTin(nhan, giaTri);
        ImageView iv = new ImageView(itemView.getContext());
        iv.setImageResource(R.drawable.ic_copy);
        iv.setImageTintList(ColorStateList.valueOf(mau(R.color.xanh_chinh)));
        iv.setContentDescription("Sao chép " + nhan.toLowerCase(Locale.forLanguageTag("vi")));
        int p = dp(4);
        iv.setPadding(p, p, p, p);
        android.util.TypedValue tv = new android.util.TypedValue();
        itemView.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true);
        iv.setBackgroundResource(tv.resourceId);
        iv.setOnClickListener(x -> chep.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(26), dp(26));
        lp.setMarginStart(dp(6));
        h.addView(iv, lp);
    }

    public void lyDo(String chu) {
        tvLyDo.setVisibility(View.VISIBLE);
        tvLyDo.setText(chu);
    }

    public void chan(String chu) {
        tvChan.setVisibility(View.VISIBLE);
        tvChan.setText(chu);
    }

    // ===== Nút =====

    /** Nút chính: nền đặc màu mau. */
    public void nutChinh(String chu, @ColorRes int mau, Runnable khiBam) {
        hangNut.setVisibility(View.VISIBLE);
        btnChinh.setVisibility(View.VISIBLE);
        btnChinh.setText(chu);
        btnChinh.setBackgroundTintList(ColorStateList.valueOf(mau(mau)));
        btnChinh.setTextColor(mau(R.color.white));
        btnChinh.setOnClickListener(x -> khiBam.run());
        khoangNut.setVisibility(btnPhu.getVisibility());
    }

    /** Nút phụ: viền, chữ màu mau. */
    public void nutPhu(String chu, @ColorRes int mau, Runnable khiBam) {
        hangNut.setVisibility(View.VISIBLE);
        btnPhu.setVisibility(View.VISIBLE);
        btnPhu.setText(chu);
        btnPhu.setTextColor(mau(mau));
        btnPhu.setOnClickListener(x -> khiBam.run());
        khoangNut.setVisibility(btnChinh.getVisibility());
    }

    // ===== Tiện ích =====

    /** Icon đầu dòng của TextView về đúng cỡ chữ (drawableStart trong XML vẽ theo cỡ gốc 24dp). */
    private static void thuNhoIcon(TextView tv, int dp) {
        android.graphics.drawable.Drawable d = tv.getCompoundDrawablesRelative()[0];
        if (d == null) return;
        int px = UiUtils.dp(tv.getContext(), dp);
        d.setBounds(0, 0, px, px);
        tv.setCompoundDrawablesRelative(d, null, null, null);
    }

    private int mau(@ColorRes int m) {
        return UiUtils.mau(itemView.getContext(), m);
    }

    private int dp(int v) {
        return UiUtils.dp(itemView.getContext(), v);
    }

    /** "2026-12-20 23:38:40" -> "3 giờ trước" / "Hôm qua 23:38" / "20/12/2026 23:38". */
    @NonNull
    public static String thoiGian(@Nullable String thoiDiem) {
        if (thoiDiem == null || thoiDiem.isEmpty()) return "";
        try {
            Date d = new SimpleDateFormat(FormatUtils.DINH_DANG_THOI_DIEM, Locale.US).parse(thoiDiem);
            if (d == null) return thoiDiem;
            long phut = (System.currentTimeMillis() - d.getTime()) / 60000;
            String gio = thoiDiem.substring(11, 16);
            if (phut < 1) return "Vừa xong";
            if (phut < 60) return phut + " phút trước";
            if (phut < 24 * 60) return (phut / 60) + " giờ trước";
            if (phut < 48 * 60) return "Hôm qua " + gio;
            return FormatUtils.ngayDbSangVn(thoiDiem.substring(0, 10)) + " " + gio;
        } catch (ParseException | StringIndexOutOfBoundsException e) {
            return thoiDiem;
        }
    }

    /** "2026-12-20 23:38:40" -> "20/12/2026". */
    @NonNull
    public static String ngay(@Nullable String thoiDiem) {
        if (thoiDiem == null || thoiDiem.length() < 10) return "";
        return FormatUtils.ngayDbSangVn(thoiDiem.substring(0, 10));
    }
}
