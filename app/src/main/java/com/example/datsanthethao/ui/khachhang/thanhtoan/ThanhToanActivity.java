package com.example.datsanthethao.ui.khachhang.thanhtoan;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.KhachHangDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.ThanhToan;
import com.example.datsanthethao.ui.khachhang.datsan.DatSanKhach;
import com.example.datsanthethao.ui.khachhang.trangchu.KhachMainActivity;
import com.google.android.material.button.MaterialButton;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;

/**
 * Khách chuyển khoản cho 1 đơn: mã QR (VietQR qua SePay) có sẵn số tiền + nội dung "BSP…",
 * đếm ngược thời gian giữ sân, tự hỏi máy chủ vài giây một lần và báo ngay khi SePay xác nhận tiền đã về.
 */
public class ThanhToanActivity extends BaseActivity {

    public static final String EXTRA_DON_ID = "don_id";
    public static final String EXTRA_THANH_TOAN_ID = "thanh_toan_id";
    private static final long HOI_LAI_MS = 4000;

    private KhachHangDAO dao;
    private long donId, ttId;
    private DonDat don;
    private ThanhToan tt;
    private TextView tvTrangThai, tvDemNguoc, tvLoai, tvSoTien, tvLuuY;
    private ProgressBar pbCho, pbQr;
    private ImageView ivTrangThai, ivQr;
    private LinearLayout dsThongTin, khungTrangThai;
    private String qrDaTai;
    private long hetHanLuc; // mốc hết giữ chỗ theo đồng hồ máy (0 = không giới hạn)
    private boolean xong, dangHoi, dangMo;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final Runnable demNguoc = new Runnable() {
        @Override
        public void run() {
            if (xong || hetHanLuc == 0) return;
            long con = Math.max(0, (hetHanLuc - System.currentTimeMillis()) / 1000);
            tvDemNguoc.setText(String.format(Locale.US, "%02d:%02d", con / 60, con % 60));
            if (con == 0) {
                tai(); // máy chủ sẽ báo hết hạn
                return;
            }
            h.postDelayed(this, 1000);
        }
    };

    private final Runnable hoiLai = new Runnable() {
        @Override
        public void run() {
            if (xong) return;
            tai();
            h.postDelayed(this, HOI_LAI_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_thanh_toan);
        datTieuDe("Thanh toán", true);
        dao = new KhachHangDAO(this);
        donId = getIntent().getLongExtra(EXTRA_DON_ID, 0);
        ttId = getIntent().getLongExtra(EXTRA_THANH_TOAN_ID, 0);
        tvTrangThai = findViewById(R.id.tvTrangThai);
        tvDemNguoc = findViewById(R.id.tvDemNguoc);
        tvLoai = findViewById(R.id.tvLoai);
        tvSoTien = findViewById(R.id.tvSoTien);
        tvLuuY = findViewById(R.id.tvLuuY);
        pbCho = findViewById(R.id.pbCho);
        pbQr = findViewById(R.id.pbQr);
        ivTrangThai = findViewById(R.id.ivTrangThai);
        ivQr = findViewById(R.id.ivQr);
        dsThongTin = findViewById(R.id.dsThongTin);
        khungTrangThai = findViewById(R.id.khungTrangThai);
        findViewById(R.id.btnXong).setOnClickListener(v -> veDonCuaToi());
    }

    @Override
    protected void onResume() {
        super.onResume();
        dangMo = true;
        h.post(hoiLai);
        if (hetHanLuc > 0) h.post(demNguoc); // quay lại từ app ngân hàng: đếm tiếp
    }

    @Override
    protected void onPause() {
        super.onPause();
        dangMo = false;
        h.removeCallbacks(hoiLai);
        h.removeCallbacks(demNguoc);
    }

    private void tai() {
        if (dangHoi || donId <= 0) return;
        dangHoi = true;
        ChayNen.chay(this, () -> dao.layDon(donId), d -> {
            dangHoi = false;
            hien(d);
        }, loi -> {
            dangHoi = false;
            if (don == null) thongBao(loi);
        });
    }

    private void hien(DonDat d) {
        don = d;
        ThanhToan moi = ttId > 0 ? d.timThanhToan(ttId) : d.thanhToanDangCho();
        if (moi == null && tt != null) moi = d.timThanhToan(tt.getId());
        if (moi == null) {
            // Không còn khoản nào cần chuyển
            ketThuc(true, d.conPhaiTra() == 0 ? "Đơn đã được thanh toán đủ" : "Không có khoản nào cần chuyển");
            return;
        }
        tt = moi;
        ttId = moi.getId();
        tvLoai.setText(moi.tenLoai() + " · Đơn #" + d.getId() + " · " + d.getTenSan());
        tvSoTien.setText(FormatUtils.tien(moi.conPhaiChuyen() > 0 ? moi.conPhaiChuyen() : moi.getSoTien()));
        if (moi.daNhan()) {
            boolean coc = ThanhToan.LOAI_COC.equals(moi.getLoai());
            ketThuc(true, coc ? "Đã nhận cọc! Sân đã được xác nhận." : "Đã nhận tiền! Cảm ơn bạn.");
            tvLuuY.setVisibility(View.VISIBLE);
            tvLuuY.setText(coc && d.conPhaiTra() > 0
                    ? "Còn " + FormatUtils.tien(d.conPhaiTra()) + " trả tại sân, hoặc chuyển khoản sau trong \"Đơn của tôi\"."
                    : "Hẹn gặp bạn ở sân lúc " + d.getGioBatDau() + ", " + DatSanKhach.nhanNgay(d.getNgayDat()) + ".");
            tvLuuY.setBackgroundTintList(android.content.res.ColorStateList.valueOf(UiUtils.mau(this, R.color.xanh_nhat)));
            return;
        }
        if (!moi.dangCho()) {
            ketThuc(false, ThanhToan.HET_HAN.equals(moi.getTrangThai())
                    ? "Hết " + DatSanKhach.GIU_CHO_PHUT + " phút giữ sân, đơn đã tự huỷ" : "Khoản thanh toán đã huỷ");
            tvLuuY.setText("Nếu bạn đã lỡ chuyển tiền, tiền tới sẽ vào Ví của tôi. Bạn có thể đặt lại khung giờ khác.");
            return;
        }
        // Đang chờ tiền về
        tvTrangThai.setText(moi.getSoTienNhan() > 0
                ? "Đã nhận " + FormatUtils.tien(moi.getSoTienNhan()) + ", còn thiếu " + FormatUtils.tien(moi.conPhaiChuyen())
                : "Đang chờ tiền về…");
        Integer con = moi.getConGiay();
        if (con != null) {
            long moc = System.currentTimeMillis() + con * 1000L;
            boolean batDau = hetHanLuc == 0;
            hetHanLuc = moc;
            tvDemNguoc.setVisibility(View.VISIBLE);
            if (batDau && dangMo) h.post(demNguoc);
        } else {
            tvDemNguoc.setVisibility(View.GONE);
        }
        veThongTin(d, moi);
        taiQr(d, moi);
        tvLuuY.setText("Nhập ĐÚNG nội dung " + moi.getMa() + " để hệ thống tự xác nhận. "
                + (con != null ? "Quá thời gian giữ sân mà chưa nhận được tiền, đơn sẽ tự huỷ." : ""));
    }

    private void ketThuc(boolean thanhCong, String chu) {
        xong = true;
        h.removeCallbacks(hoiLai);
        h.removeCallbacks(demNguoc);
        pbCho.setVisibility(View.GONE);
        tvDemNguoc.setVisibility(View.GONE);
        ivTrangThai.setVisibility(View.VISIBLE);
        ivTrangThai.setImageResource(thanhCong ? R.drawable.ic_check_circle : R.drawable.ic_hourglass);
        int mau = UiUtils.mau(this, thanhCong ? R.color.xanh_chinh : R.color.mau_do);
        ivTrangThai.setImageTintList(android.content.res.ColorStateList.valueOf(mau));
        tvTrangThai.setText(chu);
        tvTrangThai.setTextColor(mau);
        khungTrangThai.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                UiUtils.mau(this, thanhCong ? R.color.xanh_nhat : R.color.do_nhat)));
        ivQr.setAlpha(0.25f);
        // Xong rồi thì không cần thông tin chuyển khoản tay nữa
        findViewById(R.id.tvTieuDeThuCong).setVisibility(View.GONE);
        dsThongTin.setVisibility(View.GONE);
        ((MaterialButton) findViewById(R.id.btnXong)).setText("Xem đơn của tôi");
    }

    /** Các dòng ngân hàng / số tài khoản / chủ tài khoản / số tiền / nội dung, bấm để sao chép. */
    private void veThongTin(DonDat d, ThanhToan t) {
        dsThongTin.removeAllViews();
        dong("Ngân hàng", d.getNganHang(), false);
        dong("Số tài khoản", d.getSoTaiKhoan(), true);
        dong("Chủ tài khoản", d.getChuTaiKhoan() == null ? "—" : d.getChuTaiKhoan(), false);
        dong("Số tiền", String.valueOf(t.conPhaiChuyen()), true);
        dong("Nội dung", t.getMa(), true);
    }

    private void dong(String nhan, String giaTri, boolean saoChep) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(UiUtils.dp(this, 48));
        TextView tvNhan = new TextView(this);
        tvNhan.setText(nhan);
        tvNhan.setTextColor(UiUtils.mau(this, R.color.chu_phu));
        tvNhan.setTextSize(13);
        r.addView(tvNhan, new LinearLayout.LayoutParams(UiUtils.dp(this, 104), LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView tv = new TextView(this);
        tv.setText("Số tiền".equals(nhan) ? FormatUtils.tien(Long.parseLong(giaTri)) : giaTri);
        tv.setTextColor(UiUtils.mau(this, R.color.chu_chinh));
        tv.setTextSize(15);
        tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        r.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (saoChep) {
            MaterialButton b = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setText("Sao chép");
            b.setStrokeWidth(0);
            b.setTextColor(UiUtils.mau(this, R.color.xanh_chinh));
            b.setMinWidth(0);
            b.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(nhan, giaTri));
                thongBaoNhe("Đã sao chép " + nhan.toLowerCase());
            });
            r.addView(b);
        }
        dsThongTin.addView(r);
    }

    /** Ảnh QR động của SePay (vietqr.app): số tiền + nội dung điền sẵn. Chỉ tải lại khi số tiền / mã đổi. */
    private void taiQr(DonDat d, ThanhToan t) {
        String url = "https://vietqr.app/img?acc=" + ma(d.getSoTaiKhoan()) + "&bank=" + ma(d.getNganHang())
                + "&amount=" + t.conPhaiChuyen() + "&des=" + ma(t.getMa()) + "&template=compact";
        if (url.equals(qrDaTai)) return;
        qrDaTai = url;
        pbQr.setVisibility(View.VISIBLE);
        ChayNen.chay(this, () -> taiAnh(url), bmp -> {
            pbQr.setVisibility(View.GONE);
            ivQr.setImageBitmap(bmp);
        }, loi -> {
            pbQr.setVisibility(View.GONE);
            qrDaTai = null;
            thongBaoNhe("Không tải được mã QR. Bạn có thể chuyển khoản thủ công theo thông tin bên dưới.");
        });
    }

    private static Bitmap taiAnh(String url) throws java.io.IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        try (InputStream in = c.getInputStream()) {
            Bitmap b = BitmapFactory.decodeStream(in);
            if (b == null) throw new java.io.IOException("Ảnh QR lỗi");
            return b;
        } finally {
            c.disconnect();
        }
    }

    private static String ma(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            return "";
        }
    }

    private void veDonCuaToi() {
        Intent i = new Intent(this, KhachMainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        i.putExtra(Constants.EXTRA_TAB, R.id.nav_kh_don);
        startActivity(i);
        finish();
    }
}
