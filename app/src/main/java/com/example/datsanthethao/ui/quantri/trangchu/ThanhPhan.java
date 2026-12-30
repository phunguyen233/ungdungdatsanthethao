package com.example.datsanthethao.ui.quantri.trangchu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/** Thanh tỉ lệ nhiều đoạn màu (cơ cấu tiền / trạng thái đơn), bo tròn, có khe giữa các đoạn. */
public class ThanhPhan extends View {

    private long[] giaTri = new long[0];
    private int[] mau = new int[0];
    private int mauNen;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;

    public ThanhPhan(Context c, @Nullable AttributeSet a) {
        super(c, a);
        d = c.getResources().getDisplayMetrics().density;
    }

    public void datDuLieu(long[] giaTri, int[] mau, int mauNen) {
        this.giaTri = giaTri;
        this.mau = mau;
        this.mauNen = mauNen;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), bo = h / 2;
        long tong = 0;
        int coGiaTri = 0;
        for (long v : giaTri) {
            tong += Math.max(v, 0);
            if (v > 0) coGiaTri++;
        }
        if (tong == 0) {
            p.setColor(mauNen);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, bo, bo, p);
            return;
        }
        float khe = 3 * d;
        float conLai = w - khe * Math.max(coGiaTri - 1, 0);
        float x = 0;
        for (int i = 0; i < giaTri.length; i++) {
            if (giaTri[i] <= 0) continue;
            float rong = Math.max(conLai * giaTri[i] / tong, h);
            p.setColor(mau[i]);
            r.set(x, 0, Math.min(x + rong, w), h);
            c.drawRoundRect(r, bo, bo, p);
            x += rong + khe;
        }
    }
}
