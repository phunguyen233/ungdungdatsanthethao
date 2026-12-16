package com.example.datsanthethao.common;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;

/**
 * "Khung xương" (skeleton) khi đang tải dữ liệu từ máy chủ, cách Airbnb, Facebook, YouTube làm:
 * hiện sẵn hình dạng nội dung bằng các khối xám nhấp nháy thay vì màn hình trống hay vòng xoay.
 */
public final class KhungXuong {

    private static final int THOI_GIAN_NHAP_NHAY = 800;

    private KhungXuong() {
    }

    /** Adapter gồm soThe thẻ khung xương – gắn vào RecyclerView trong lúc chờ adapter thật. */
    public static RecyclerView.Adapter<RecyclerView.ViewHolder> adapter(int soThe) {
        return new AdapterKhungXuong(soThe);
    }

    /**
     * Gắn adapter dữ liệu thật. Nếu đang hiện khung xương thì cho các thẻ hiện lần lượt (mờ -> rõ, trượt lên);
     * các lần sau (gõ tìm kiếm, đổi lọc) thì thay ngay, không chạy hiệu ứng.
     */
    public static void ganDuLieu(RecyclerView rv, RecyclerView.Adapter<?> adapter) {
        boolean dangLaKhungXuong = rv.getAdapter() instanceof AdapterKhungXuong;
        rv.setAdapter(adapter);
        if (dangLaKhungXuong) {
            rv.setLayoutAnimation(android.view.animation.AnimationUtils.loadLayoutAnimation(
                    rv.getContext(), R.anim.danh_sach_vao));
            rv.scheduleLayoutAnimation();
        }
    }

    private static class AdapterKhungXuong extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final int soThe;

        AdapterKhungXuong(int soThe) {
            this.soThe = soThe;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_khung_xuong, parent, false);
            nhapNhay(v);
            return new RecyclerView.ViewHolder(v) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        }

        @Override
        public int getItemCount() {
            return soThe;
        }
    }

    /** Thêm soThe thẻ khung xương vào 1 ViewGroup thường (vd danh sách lịch hôm nay). */
    public static void themThe(ViewGroup cha, int soThe) {
        LayoutInflater inf = LayoutInflater.from(cha.getContext());
        for (int i = 0; i < soThe; i++) {
            View v = inf.inflate(R.layout.item_khung_xuong, cha, false);
            nhapNhay(v);
            cha.addView(v);
        }
    }

    /**
     * Biến 1 ô chữ (số liệu) thành khối xám nhấp nháy cho tới khi gọi tat().
     * @param trenNenMau true nếu ô chữ nằm trên header màu (khối sẽ là trắng mờ).
     */
    public static void choChu(TextView tv, boolean trenNenMau) {
        if (tv.getTag(R.id.khung_xuong_chu) != null) return; // đang hiện rồi
        tv.setTag(R.id.khung_xuong_chu, tv.getCurrentTextColor());
        tv.setTag(R.id.khung_xuong_nen, new Object[]{tv.getBackground(), tv.getBackgroundTintList()});
        if (tv.getText().length() < 4) tv.setText("0000"); // đủ rộng để thấy khối xám
        tv.setTextColor(0x00000000);
        tv.setBackgroundResource(R.drawable.bg_khung_xuong);
        if (trenNenMau) tv.setBackgroundTintList(ColorStateList.valueOf(0x40FFFFFF));
        nhapNhay(tv);
    }

    /** Trả ô chữ về bình thường. */
    public static void tat(TextView tv) {
        Object mau = tv.getTag(R.id.khung_xuong_chu);
        if (mau == null) return;
        tv.setTag(R.id.khung_xuong_chu, null);
        tv.setTextColor((int) mau);
        Object[] nen = (Object[]) tv.getTag(R.id.khung_xuong_nen); // trả lại nền gốc (vd viên "Tháng này")
        tv.setBackground((android.graphics.drawable.Drawable) nen[0]);
        tv.setBackgroundTintList((ColorStateList) nen[1]);
        dungNhapNhay(tv);
    }

    private static void nhapNhay(View v) {
        ObjectAnimator a = ObjectAnimator.ofFloat(v, View.ALPHA, 1f, 0.45f);
        a.setDuration(THOI_GIAN_NHAP_NHAY);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.start();
        v.setTag(R.id.khung_xuong_hieu_ung, a);
    }

    private static void dungNhapNhay(View v) {
        Object a = v.getTag(R.id.khung_xuong_hieu_ung);
        if (a instanceof ObjectAnimator) ((ObjectAnimator) a).cancel();
        v.setTag(R.id.khung_xuong_hieu_ung, null);
        v.setAlpha(1f);
    }
}
