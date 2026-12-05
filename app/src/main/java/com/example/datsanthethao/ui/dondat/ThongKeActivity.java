package com.example.datsanthethao.ui.dondat;

import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.ThongKe;
import com.google.android.material.chip.Chip;

import java.util.Calendar;
import java.util.List;

/**
 * NGƯỜI 3 – THỐNG KÊ SỐ LƯỢNG ĐƠN VÀ DOANH THU trong khoảng ngày.
 * Mặc định: 30 ngày gần nhất tính đến hôm nay.
 */
public class ThongKeActivity extends BaseActivity {

    private TextView tvTuNgay, tvDenNgay, tvDoanhThu, tvTongDon,
            tvSoChoXacNhan, tvSoDaXacNhan, tvSoHoanThanh, tvSoDaHuy;
    private LinearLayout layoutTheoSan;
    private Chip chipHomNay, chip7Ngay, chipThangNay, chip30Ngay;
    private DonDatDAO donDatDAO;

    private String tuNgay = FormatUtils.ngayCachHomNay(-30);
    private String denNgay = FormatUtils.homNay();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_thong_ke);
        datTieuDe("Thống kê", true);

        donDatDAO = new DonDatDAO(this);
        tvTuNgay = findViewById(R.id.tvTuNgay);
        tvDenNgay = findViewById(R.id.tvDenNgay);
        tvDoanhThu = findViewById(R.id.tvDoanhThu);
        tvTongDon = findViewById(R.id.tvTongDon);
        tvSoChoXacNhan = findViewById(R.id.tvSoChoXacNhan);
        tvSoDaXacNhan = findViewById(R.id.tvSoDaXacNhan);
        tvSoHoanThanh = findViewById(R.id.tvSoHoanThanh);
        tvSoDaHuy = findViewById(R.id.tvSoDaHuy);
        layoutTheoSan = findViewById(R.id.layoutTheoSan);
        chipHomNay = findViewById(R.id.chipHomNay);
        chip7Ngay = findViewById(R.id.chip7Ngay);
        chipThangNay = findViewById(R.id.chipThangNay);
        chip30Ngay = findViewById(R.id.chip30Ngay);

        tvTuNgay.setOnClickListener(v -> chonNgay(true));
        tvDenNgay.setOnClickListener(v -> chonNgay(false));

        chipHomNay.setOnClickListener(v -> datKhoang(FormatUtils.homNay()));
        chip7Ngay.setOnClickListener(v -> datKhoang(FormatUtils.ngayCachHomNay(-6)));
        chipThangNay.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            datKhoang(FormatUtils.taoNgayDb(c.get(Calendar.YEAR), c.get(Calendar.MONTH), 1));
        });
        chip30Ngay.setOnClickListener(v -> datKhoang(FormatUtils.ngayCachHomNay(-30)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiThongKe();
    }

    /** Khoảng nhanh: từ ngày "tu" đến hôm nay. */
    private void datKhoang(String tu) {
        tuNgay = tu;
        denNgay = FormatUtils.homNay();
        taiThongKe();
    }

    /** Mở DatePicker cho ô Từ ngày (laTuNgay = true) hoặc Đến ngày. Chặn từ ngày > đến ngày. */
    private void chonNgay(boolean laTuNgay) {
        String hienTai = laTuNgay ? tuNgay : denNgay;
        String[] p = hienTai.split("-");
        int nam = Integer.parseInt(p[0]);
        int thang0 = Integer.parseInt(p[1]) - 1;
        int ngay = Integer.parseInt(p[2]);

        new DatePickerDialog(this, (picker, y, m, d) -> {
            String chon = FormatUtils.taoNgayDb(y, m, d);
            String tu = laTuNgay ? chon : tuNgay;
            String den = laTuNgay ? denNgay : chon;
            if (tu.compareTo(den) > 0) {
                thongBao("\"Từ ngày\" không được sau \"Đến ngày\"");
                return;
            }
            tuNgay = tu;
            denNgay = den;
            taiThongKe();
        }, nam, thang0, ngay).show();
    }

    /** Đánh dấu chip khớp với khoảng đang xem (chọn ngày tay thì bỏ chọn hết). */
    private void capNhatChip() {
        String homNay = FormatUtils.homNay();
        Calendar c = Calendar.getInstance();
        String dauThang = FormatUtils.taoNgayDb(c.get(Calendar.YEAR), c.get(Calendar.MONTH), 1);
        boolean denHomNay = homNay.equals(denNgay);

        chipHomNay.setChecked(denHomNay && homNay.equals(tuNgay));
        chip7Ngay.setChecked(denHomNay && FormatUtils.ngayCachHomNay(-6).equals(tuNgay));
        chipThangNay.setChecked(denHomNay && dauThang.equals(tuNgay) && !homNay.equals(tuNgay));
        chip30Ngay.setChecked(denHomNay && FormatUtils.ngayCachHomNay(-30).equals(tuNgay));
    }

    private void taiThongKe() {
        tvTuNgay.setText(FormatUtils.ngayDbSangVn(tuNgay));
        tvDenNgay.setText(FormatUtils.ngayDbSangVn(denNgay));
        capNhatChip();

        ThongKe tk = donDatDAO.thongKe(tuNgay, denNgay);
        List<ThongKe.TheoSan> theoSan = donDatDAO.thongKeTheoSan(tuNgay, denNgay);

        tvDoanhThu.setText(FormatUtils.tien(tk.doanhThu));
        tvTongDon.setText("Tổng " + tk.tongDon + " đơn trong khoảng đã chọn");
        tvSoChoXacNhan.setText(String.valueOf(tk.soChoXacNhan));
        tvSoDaXacNhan.setText(String.valueOf(tk.soDaXacNhan));
        tvSoHoanThanh.setText(String.valueOf(tk.soHoanThanh));
        tvSoDaHuy.setText(String.valueOf(tk.soDaHuy));

        hienThiTheoSan(theoSan, tk.doanhThu);
    }

    /** Mỗi sân: dòng "Tên sân – 3 đơn – 900.000 đ" + thanh ngang tỉ lệ doanh thu. */
    private void hienThiTheoSan(List<ThongKe.TheoSan> theoSan, long tongDoanhThu) {
        layoutTheoSan.removeAllViews();

        if (theoSan.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("Chưa có dữ liệu");
            tv.setTextColor(ContextCompat.getColor(this, R.color.chu_phu));
            layoutTheoSan.addView(tv);
            return;
        }

        int mauChinh = ContextCompat.getColor(this, R.color.xanh_chinh);
        for (int i = 0; i < theoSan.size(); i++) {
            ThongKe.TheoSan s = theoSan.get(i);
            int phanTram = tongDoanhThu > 0 ? (int) Math.round(s.doanhThu * 100.0 / tongDoanhThu) : 0;

            TextView tvTen = new TextView(this);
            tvTen.setText(s.tenSan);
            tvTen.setTextColor(ContextCompat.getColor(this, R.color.black));
            tvTen.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            LinearLayout.LayoutParams lpTen = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lpTen.topMargin = dp(12);
            layoutTheoSan.addView(tvTen, lpTen);

            TextView tvSo = new TextView(this);
            tvSo.setText(s.soDon + " đơn – " + FormatUtils.tien(s.doanhThu) + " (" + phanTram + "%)");
            tvSo.setTextColor(ContextCompat.getColor(this, R.color.chu_phu));
            tvSo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            layoutTheoSan.addView(tvSo);

            ProgressBar thanh = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            thanh.setMax(100);
            thanh.setProgress(phanTram);
            thanh.setProgressTintList(ColorStateList.valueOf(mauChinh));
            LinearLayout.LayoutParams lpThanh = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
            lpThanh.topMargin = dp(4);
            layoutTheoSan.addView(thanh, lpThanh);
        }
    }

    private int dp(int giaTri) {
        return Math.round(giaTri * getResources().getDisplayMetrics().density);
    }
}
