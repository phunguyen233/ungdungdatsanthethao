package com.example.datsanthethao.ui.chusan.lichtong;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.OverScroller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DatSanDAO.SanTrongNgay;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;

import java.util.ArrayList;
import java.util.List;

/**
 * Bảng lịch tổng: mỗi CỘT là 1 sân, trục dọc là giờ trong ngày (ô 30 phút).
 * Hàng tên sân (trên) và cột giờ (trái) đứng yên; phần lịch kéo được 2 chiều.
 *  - Khối màu = đơn đã đặt (xanh: đã xác nhận, cam: giữ chỗ, xám: hoàn thành). Chạm -> mở đơn.
 *  - Nền gạch xám = sân đóng cửa; nền vàng nhạt = giờ vàng. Chạm ô trống -> tạo lịch đúng sân + giờ đó.
 *  - Vạch đỏ = giờ hiện tại (khi xem hôm nay).
 */
public class LichTongView extends View {

    public interface KhiChon {
        void chonDon(DonDat don);

        void chonOTrong(San san, String gioBatDau);
    }

    private final float rongCotGio, caoHeader, cao30Phut, rongCotToiThieu, boGoc, le, dem;
    private final Paint pNen = new Paint(), pVach = new Paint(), pDong = new Paint(), pVang = new Paint(),
            pKhoi = new Paint(Paint.ANTI_ALIAS_FLAG), pVachKhoi = new Paint(Paint.ANTI_ALIAS_FLAG),
            pBayGio = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tGio = new TextPaint(Paint.ANTI_ALIAS_FLAG), tSan = new TextPaint(Paint.ANTI_ALIAS_FLAG),
            tKhoi = new TextPaint(Paint.ANTI_ALIAS_FLAG), tKhoiPhu = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    private List<SanTrongNgay> ds = new ArrayList<>();
    private String ngay;
    private int phutMo = 6 * 60, phutDong = 22 * 60;
    private int phutBayGio = -1;
    private float rongCot;
    private float cuonX, cuonY;
    private final OverScroller troi;
    private final GestureDetector cuChi;
    private KhiChon khiChon;

    public LichTongView(Context c) {
        this(c, null);
    }

    public LichTongView(Context c, @Nullable AttributeSet a) {
        super(c, a);
        float d = getResources().getDisplayMetrics().density;
        rongCotGio = 52 * d;
        caoHeader = 52 * d;
        cao30Phut = 34 * d;
        rongCotToiThieu = 118 * d;
        boGoc = 8 * d;
        le = 2.5f * d;
        dem = 10 * d; // khoảng trống trên vạch giờ đầu để nhãn giờ không bị che

        Typeface thuong = ResourcesCompat.getFont(c, R.font.be_vietnam_pro_regular);
        Typeface dam = ResourcesCompat.getFont(c, R.font.be_vietnam_pro_bold);
        pNen.setColor(UiUtils.mau(c, R.color.be_mat));
        pVach.setColor(UiUtils.mau(c, R.color.vien));
        pVach.setStrokeWidth(Math.max(1, d * 0.8f));
        pDong.setColor(UiUtils.mau(c, R.color.khung_xuong));
        pVang.setColor((UiUtils.mau(c, R.color.cam) & 0x00FFFFFF) | 0x1F000000);
        pVachKhoi.setStrokeWidth(3 * d);
        pBayGio.setColor(UiUtils.mau(c, R.color.mau_do));
        pBayGio.setStrokeWidth(2 * d);
        tGio.setTypeface(thuong);
        tGio.setTextSize(11 * d);
        tGio.setColor(UiUtils.mau(c, R.color.chu_phu));
        tSan.setTypeface(dam);
        tSan.setTextSize(13 * d);
        tSan.setColor(UiUtils.mau(c, R.color.chu_chinh));
        tKhoi.setTypeface(dam);
        tKhoi.setTextSize(12 * d);
        tKhoiPhu.setTypeface(thuong);
        tKhoiPhu.setTextSize(11 * d);

        troi = new OverScroller(c);
        cuChi = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(@NonNull MotionEvent e) {
                troi.forceFinished(true);
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, @NonNull MotionEvent e2, float dx, float dy) {
                cuonDen(cuonX + dx, cuonY + dy);
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, @NonNull MotionEvent e2, float vx, float vy) {
                troi.fling((int) cuonX, (int) cuonY, (int) -vx, (int) -vy, 0, (int) maxX(), 0, (int) maxY());
                postInvalidateOnAnimation();
                return true;
            }

            @Override
            public boolean onSingleTapUp(@NonNull MotionEvent e) {
                cham(e.getX(), e.getY());
                return true;
            }
        });
    }

    public void setKhiChon(KhiChon k) {
        khiChon = k;
    }

    /** Đổ dữ liệu ngày mới. Giữ vị trí cuộn ngang, cuộn dọc tới giờ hiện tại (hôm nay) hoặc giờ đơn đầu tiên. */
    public void datDuLieu(String ngay, List<SanTrongNgay> ds, int phutBayGio) {
        boolean doiNgay = !ngay.equals(this.ngay);
        this.ngay = ngay;
        this.ds = ds;
        this.phutBayGio = phutBayGio;
        phutMo = 24 * 60;
        phutDong = 0;
        for (SanTrongNgay s : ds) {
            phutMo = Math.min(phutMo, FormatUtils.gioSangPhut(s.san.getGioMoCua()));
            phutDong = Math.max(phutDong, FormatUtils.gioSangPhut(s.san.getGioDongCua()));
        }
        if (ds.isEmpty()) {
            phutMo = FormatUtils.gioSangPhut(Constants.GIO_MO_CUA);
            phutDong = FormatUtils.gioSangPhut(Constants.GIO_DONG_CUA);
        }
        phutMo = phutMo / 60 * 60;
        tinhRongCot();
        if (doiNgay) {
            // Hôm nay trong giờ mở cửa: tới giờ hiện tại; còn lại: tới đơn đầu tiên
            int phutDau = phutBayGio >= phutMo && phutBayGio < phutDong ? phutBayGio - 60 : phutDauTien();
            cuonDen(cuonX, yCuaPhut(Math.max(phutMo, phutDau)) - caoHeader);
        } else {
            cuonDen(cuonX, cuonY);
        }
        invalidate();
    }

    private int phutDauTien() {
        int p = Integer.MAX_VALUE;
        for (SanTrongNgay s : ds) for (DonDat d : s.don) p = Math.min(p, FormatUtils.gioSangPhut(d.getGioBatDau()));
        return p == Integer.MAX_VALUE ? phutMo : p - 30;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        tinhRongCot();
        cuonDen(cuonX, cuonY);
    }

    private void tinhRongCot() {
        int n = Math.max(1, ds.size());
        rongCot = Math.max(rongCotToiThieu, (getWidth() - rongCotGio) / n);
    }

    private float noiDungRong() {
        return rongCotGio + rongCot * ds.size();
    }

    private float noiDungCao() {
        return caoHeader + dem + (phutDong - phutMo) / 30f * cao30Phut + cao30Phut / 2;
    }

    private float maxX() {
        return Math.max(0, noiDungRong() - getWidth());
    }

    private float maxY() {
        return Math.max(0, noiDungCao() - getHeight());
    }

    private void cuonDen(float x, float y) {
        cuonX = Math.max(0, Math.min(x, maxX()));
        cuonY = Math.max(0, Math.min(y, maxY()));
        invalidate();
    }

    /** Toạ độ y (trong nội dung, chưa trừ cuộn) của 1 phút trong ngày. */
    private float yCuaPhut(int phut) {
        return caoHeader + dem + (phut - phutMo) / 30f * cao30Phut;
    }

    @Override
    public void computeScroll() {
        if (troi.computeScrollOffset()) {
            cuonDen(troi.getCurrX(), troi.getCurrY());
            postInvalidateOnAnimation();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        return cuChi.onTouchEvent(e) || super.onTouchEvent(e);
    }

    private void cham(float x, float y) {
        if (khiChon == null || x < rongCotGio || y < caoHeader) return;
        int cot = (int) ((x + cuonX - rongCotGio) / rongCot);
        if (cot < 0 || cot >= ds.size()) return;
        float yNoiDung = y + cuonY - caoHeader - dem;
        if (yNoiDung < 0) return;
        int phut = phutMo + (int) (yNoiDung / cao30Phut) * 30;
        SanTrongNgay s = ds.get(cot);
        for (DonDat d : s.don) {
            if (phut >= FormatUtils.gioSangPhut(d.getGioBatDau()) && phut < FormatUtils.gioSangPhut(d.getGioKetThuc())) {
                khiChon.chonDon(d);
                return;
            }
        }
        boolean trongGio = phut >= FormatUtils.gioSangPhut(s.san.getGioMoCua())
                && phut + 30 <= FormatUtils.gioSangPhut(s.san.getGioDongCua());
        boolean daQua = phutBayGio >= 0 && phut <= phutBayGio;
        if (trongGio && !daQua && Constants.SAN_HOAT_DONG.equals(s.san.getTrangThai())) {
            khiChon.chonOTrong(s.san, FormatUtils.phutSangGio(phut));
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas c) {
        float w = getWidth(), h = getHeight();
        c.drawRect(0, 0, w, h, pNen);

        // ---- Phần lịch (cuộn 2 chiều), cắt bỏ vùng header + cột giờ
        c.save();
        c.clipRect(rongCotGio, caoHeader, w, h);
        c.translate(-cuonX, -cuonY);
        for (int i = 0; i < ds.size(); i++) {
            SanTrongNgay s = ds.get(i);
            float x0 = rongCotGio + i * rongCot, x1 = x0 + rongCot;
            if (x1 < cuonX || x0 > cuonX + w) continue;
            San san = s.san;
            int mo = FormatUtils.gioSangPhut(san.getGioMoCua()), dong = FormatUtils.gioSangPhut(san.getGioDongCua());
            boolean baoTri = Constants.SAN_BAO_TRI.equals(san.getTrangThai());
            // ngoài giờ mở cửa / bảo trì
            if (baoTri) {
                c.drawRect(x0, yCuaPhut(phutMo), x1, yCuaPhut(phutDong), pDong);
            } else {
                if (mo > phutMo) c.drawRect(x0, yCuaPhut(phutMo), x1, yCuaPhut(mo), pDong);
                if (dong < phutDong) c.drawRect(x0, yCuaPhut(dong), x1, yCuaPhut(phutDong), pDong);
                // giờ vàng
                for (int p = mo; p < dong; p += 30) {
                    if (san.phutGioVang(ngay, FormatUtils.phutSangGio(p), FormatUtils.phutSangGio(p + 30)) > 0) {
                        c.drawRect(x0, yCuaPhut(p), x1, yCuaPhut(p + 30), pVang);
                    }
                }
            }
            c.drawLine(x1, yCuaPhut(phutMo), x1, yCuaPhut(phutDong), pVach);
        }
        // vạch ngang mỗi 30 phút
        for (int p = phutMo; p <= phutDong; p += 30) {
            pVach.setAlpha(p % 60 == 0 ? 255 : 110);
            c.drawLine(rongCotGio, yCuaPhut(p), noiDungRong(), yCuaPhut(p), pVach);
        }
        pVach.setAlpha(255);
        // các đơn
        for (int i = 0; i < ds.size(); i++) {
            float x0 = rongCotGio + i * rongCot;
            for (DonDat d : ds.get(i).don) veKhoi(c, d, x0);
        }
        // giờ hiện tại
        if (phutBayGio >= phutMo && phutBayGio <= phutDong) {
            float y = yCuaPhut(phutBayGio);
            c.drawLine(rongCotGio, y, noiDungRong(), y, pBayGio);
        }
        c.restore();

        // ---- Cột giờ (chỉ cuộn dọc)
        c.save();
        c.clipRect(0, caoHeader, rongCotGio, h);
        c.drawRect(0, caoHeader, rongCotGio, h, pNen);
        c.translate(0, -cuonY);
        for (int p = phutMo; p <= phutDong; p += 60) {
            String g = FormatUtils.phutSangGio(p);
            c.drawText(g, rongCotGio - 8 * getResources().getDisplayMetrics().density - tGio.measureText(g),
                    yCuaPhut(p) + tGio.getTextSize() / 3, tGio);
        }
        if (phutBayGio >= phutMo && phutBayGio <= phutDong) {
            c.drawCircle(rongCotGio - 3, yCuaPhut(phutBayGio), 4 * getResources().getDisplayMetrics().density, pBayGio);
        }
        c.restore();

        // ---- Hàng tên sân (chỉ cuộn ngang)
        c.drawRect(0, 0, w, caoHeader, pNen);
        c.save();
        c.clipRect(rongCotGio, 0, w, caoHeader);
        c.translate(-cuonX, 0);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < ds.size(); i++) {
            San san = ds.get(i).san;
            float x0 = rongCotGio + i * rongCot;
            Paint cham = new Paint(Paint.ANTI_ALIAS_FLAG);
            cham.setColor(UiUtils.mau(getContext(), UiUtils.mauLoaiSan(san.getLoaiSan())));
            c.drawCircle(x0 + 12 * d, caoHeader / 2 - 6 * d, 4 * d, cham);
            CharSequence ten = TextUtils.ellipsize(san.getTenSan(), tSan, rongCot - 26 * d, TextUtils.TruncateAt.END);
            c.drawText(ten, 0, ten.length(), x0 + 20 * d, caoHeader / 2 - 2 * d, tSan);
            String phu = Constants.SAN_BAO_TRI.equals(san.getTrangThai()) ? "Bảo trì"
                    : ds.get(i).don.size() + " đơn · " + san.getLoaiSan();
            CharSequence phuNgan = TextUtils.ellipsize(phu, tGio, rongCot - 14 * d, TextUtils.TruncateAt.END);
            c.drawText(phuNgan, 0, phuNgan.length(), x0 + 8 * d, caoHeader / 2 + 14 * d, tGio);
        }
        c.restore();
        c.drawLine(0, caoHeader, w, caoHeader, pVach);
        c.drawLine(rongCotGio, 0, rongCotGio, h, pVach);
    }

    private void veKhoi(Canvas c, DonDat d, float x0) {
        int bd = FormatUtils.gioSangPhut(d.getGioBatDau()), kt = FormatUtils.gioSangPhut(d.getGioKetThuc());
        r.set(x0 + le, yCuaPhut(bd) + le, x0 + rongCot - le, yCuaPhut(kt) - le);
        int mau = UiUtils.mau(getContext(), Constants.DON_CHO_XAC_NHAN.equals(d.getTrangThai()) ? R.color.cam
                : Constants.DON_HOAN_THANH.equals(d.getTrangThai()) ? R.color.chu_phu : R.color.xanh_chinh);
        pKhoi.setColor(UiUtils.mauNhat(mau));
        c.drawRoundRect(r, boGoc, boGoc, pKhoi);
        pVachKhoi.setColor(mau);
        c.drawLine(r.left + 1.5f, r.top + boGoc / 2, r.left + 1.5f, r.bottom - boGoc / 2, pVachKhoi);

        float d1 = getResources().getDisplayMetrics().density;
        float rongChu = r.width() - 12 * d1;
        tKhoi.setColor(UiUtils.mau(getContext(), R.color.chu_chinh));
        tKhoiPhu.setColor(UiUtils.mau(getContext(), R.color.chu_phu));
        float y = r.top + tKhoi.getTextSize() + 4 * d1;
        CharSequence ten = TextUtils.ellipsize(d.getTenKhach(), tKhoi, rongChu, TextUtils.TruncateAt.END);
        c.drawText(ten, 0, ten.length(), r.left + 8 * d1, y, tKhoi);
        if (r.height() > 40 * d1) {
            String phu = d.getGioBatDau() + "–" + d.getGioKetThuc() + (d.getLichCoDinhId() > 0 ? " ↻" : "");
            CharSequence p = TextUtils.ellipsize(phu, tKhoiPhu, rongChu, TextUtils.TruncateAt.END);
            c.drawText(p, 0, p.length(), r.left + 8 * d1, y + tKhoiPhu.getTextSize() + 3 * d1, tKhoiPhu);
        }
    }
}
