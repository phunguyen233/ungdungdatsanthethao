package com.example.datsanthethao.ui.quantri.trangchu;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.example.datsanthethao.R;

/**
 * Biểu đồ cột nhỏ vẽ trên nền gradient của Tổng quan Admin: cột trắng mờ, cột đang chọn (mặc định hôm nay) trắng đặc
 * kèm bong bóng giá trị. Chạm / kéo ngang để xem từng ngày.
 */
public class BieuDoCot extends View {

    public interface DinhDang {
        String chu(long giaTri);
    }

    private long[] giaTri = new long[0];
    private String[] nhan = new String[0];
    private int chon = -1;
    private DinhDang dinhDang = String::valueOf;
    private final Paint cot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chu = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bong = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chuBong = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint luoi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;

    public BieuDoCot(Context c, @Nullable AttributeSet a) {
        super(c, a);
        d = c.getResources().getDisplayMetrics().density;
        android.graphics.Typeface font = ResourcesCompat.getFont(c, R.font.be_vietnam_pro);
        chu.setColor(0xB3FFFFFF);
        chu.setTextSize(10.5f * d);
        chu.setTextAlign(Paint.Align.CENTER);
        chu.setTypeface(font);
        bong.setColor(Color.WHITE);
        chuBong.setColor(0xFF0E7A3A);
        chuBong.setTextSize(12 * d);
        chuBong.setTextAlign(Paint.Align.CENTER);
        chuBong.setFakeBoldText(true);
        chuBong.setTypeface(font);
        luoi.setColor(0x33FFFFFF);
        luoi.setStrokeWidth(d);
        luoi.setPathEffect(new android.graphics.DashPathEffect(new float[]{4 * d, 4 * d}, 0));
    }

    /** Đặt dữ liệu; cột được chọn mặc định là cột cuối (hôm nay). */
    public void datDuLieu(long[] giaTri, String[] nhan, DinhDang dinhDang) {
        this.giaTri = giaTri;
        this.nhan = nhan;
        this.dinhDang = dinhDang;
        chon = giaTri.length - 1;
        StringBuilder mo = new StringBuilder("Biểu đồ ").append(giaTri.length).append(" ngày");
        if (chon >= 0) mo.append(", hôm nay ").append(dinhDang.chu(giaTri[chon]));
        setContentDescription(mo);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        int n = giaTri.length;
        if (n == 0) return;
        float trai = getPaddingLeft(), phai = getWidth() - getPaddingRight();
        float tren = getPaddingTop() + 30 * d;          // chừa chỗ cho bong bóng giá trị
        float day = getHeight() - getPaddingBottom() - 18 * d;
        long max = 1;
        for (long v : giaTri) max = Math.max(max, v);
        float o = (phai - trai) / n;
        float rong = Math.min(o * 0.56f, 18 * d);
        c.drawLine(trai, day, phai, day, luoi);
        for (int i = 0; i < n; i++) {
            float giua = trai + o * i + o / 2;
            float cao = Math.max((day - tren) * giaTri[i] / max, giaTri[i] > 0 ? 4 * d : 2 * d);
            r.set(giua - rong / 2, day - cao, giua + rong / 2, day);
            cot.setColor(i == chon ? Color.WHITE : 0x59FFFFFF);
            c.drawRoundRect(r, 5 * d, 5 * d, cot);
            // nhãn ngày: cách 1 cột, luôn có cột cuối
            if ((n - 1 - i) % 2 == 0) {
                chu.setColor(i == chon ? Color.WHITE : 0xB3FFFFFF);
                c.drawText(nhan[i], giua, getHeight() - getPaddingBottom() - 3 * d, chu);
            }
            if (i == chon) {
                String s = dinhDang.chu(giaTri[i]);
                float w = chuBong.measureText(s) + 16 * d;
                float x = Math.max(trai + w / 2, Math.min(phai - w / 2, giua));
                float y = day - cao - 8 * d;
                r.set(x - w / 2, y - 22 * d, x + w / 2, y);
                c.drawRoundRect(r, 11 * d, 11 * d, bong);
                c.drawText(s, x, y - 7 * d, chuBong);
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int n = giaTri.length;
        if (n == 0) return false;
        if (e.getAction() == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        float o = (getWidth() - getPaddingLeft() - getPaddingRight()) / (float) n;
        int i = (int) ((e.getX() - getPaddingLeft()) / o);
        i = Math.max(0, Math.min(n - 1, i));
        if (i != chon) {
            chon = i;
            performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            invalidate();
        }
        return true;
    }
}
