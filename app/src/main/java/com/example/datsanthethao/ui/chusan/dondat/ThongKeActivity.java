package com.example.datsanthethao.ui.chusan.dondat;

import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.ThongKe;
import com.google.android.material.chip.Chip;
import com.google.android.material.progressindicator.LinearProgressIndicator;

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
    /** Đổi khoảng ngày liên tục thì chỉ hiện kết quả của lần cuối. */
    private int lanTai = 0;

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

        UiUtils.toIcon(findViewById(R.id.ivChoXacNhan), R.color.cam);
        UiUtils.toIcon(findViewById(R.id.ivDaXacNhan), R.color.xanh_duong);
        UiUtils.toIcon(findViewById(R.id.ivHoanThanh), R.color.xanh_chinh);
        UiUtils.toIcon(findViewById(R.id.ivDaHuy), R.color.mau_do);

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

        String tu = tuNgay, den = denNgay;
        int lan = ++lanTai;
        ChayNen.chay(this, () -> new Object[]{donDatDAO.thongKe(tu, den), donDatDAO.thongKeTheoSan(tu, den)}, kq -> {
            if (lan != lanTai) return; // đã đổi khoảng ngày khác
            @SuppressWarnings("unchecked")
            List<ThongKe.TheoSan> theoSan = (List<ThongKe.TheoSan>) kq[1];
            hienThi((ThongKe) kq[0], theoSan);
        });
    }

    private void hienThi(ThongKe tk, List<ThongKe.TheoSan> theoSan) {
        tvDoanhThu.setText(FormatUtils.tien(tk.doanhThu));
        ((TextView) findViewById(R.id.tvDaThuConLai)).setText("Đã thu " + FormatUtils.tien(tk.daThu)
                + (tk.conPhaiThu > 0 ? " · còn phải thu " + FormatUtils.tien(tk.conPhaiThu) : " · đã thu đủ"));
        tvTongDon.setText(tk.tongDon + " đơn · " + FormatUtils.ngayDbSangVn(tuNgay) + " – " + FormatUtils.ngayDbSangVn(denNgay));
        tvSoChoXacNhan.setText(String.valueOf(tk.soChoXacNhan));
        tvSoDaXacNhan.setText(String.valueOf(tk.soDaXacNhan));
        tvSoHoanThanh.setText(String.valueOf(tk.soHoanThanh));
        tvSoDaHuy.setText(String.valueOf(tk.soDaHuy));

        hienThiTheoSan(theoSan, tk.doanhThu);
    }

    /** Mỗi sân: hạng, tên, số đơn, doanh thu, % và thanh tỉ lệ doanh thu (màu theo loại sân). */
    private void hienThiTheoSan(List<ThongKe.TheoSan> theoSan, long tongDoanhThu) {
        layoutTheoSan.removeAllViews();

        if (theoSan.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("Chưa có đơn nào trong khoảng ngày này");
            tv.setTextColor(ContextCompat.getColor(this, R.color.chu_phu));
            tv.setPadding(0, dp(8), 0, dp(8));
            layoutTheoSan.addView(tv);
            return;
        }

        LayoutInflater inf = getLayoutInflater();
        for (int i = 0; i < theoSan.size(); i++) {
            ThongKe.TheoSan s = theoSan.get(i);
            int phanTram = tongDoanhThu > 0 ? (int) Math.round(s.doanhThu * 100.0 / tongDoanhThu) : 0;
            int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(s.loaiSan));

            View dong = inf.inflate(R.layout.item_thong_ke_san, layoutTheoSan, false);
            TextView tvHang = dong.findViewById(R.id.tvHang);
            tvHang.setText(String.valueOf(i + 1));
            tvHang.setTextColor(mau);
            tvHang.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
            ((TextView) dong.findViewById(R.id.tvTenSan)).setText(s.tenSan);
            ((TextView) dong.findViewById(R.id.tvSoDon)).setText(s.soDon + " đơn");
            ((TextView) dong.findViewById(R.id.tvDoanhThu)).setText(FormatUtils.tien(s.doanhThu));
            ((TextView) dong.findViewById(R.id.tvPhanTram)).setText(phanTram + "%");
            LinearProgressIndicator thanh = dong.findViewById(R.id.thanhTiLe);
            thanh.setIndicatorColor(mau);
            thanh.setProgress(phanTram);
            layoutTheoSan.addView(dong);
        }
    }

    private int dp(int giaTri) {
        return Math.round(giaTri * getResources().getDisplayMetrics().density);
    }
}
