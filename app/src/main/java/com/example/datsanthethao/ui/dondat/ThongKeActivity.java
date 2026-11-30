package com.example.datsanthethao.ui.dondat;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.ThongKe;

import java.util.List;

/**
 * NGƯỜI 3 – THỐNG KÊ SỐ LƯỢNG ĐƠN VÀ DOANH THU trong khoảng ngày.
 * Mặc định: 30 ngày gần nhất tính đến hôm nay.
 */
public class ThongKeActivity extends BaseActivity {

    private TextView tvTuNgay, tvDenNgay, tvDoanhThu, tvTongDon,
            tvSoChoXacNhan, tvSoDaXacNhan, tvSoHoanThanh, tvSoDaHuy;
    private LinearLayout layoutTheoSan;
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

        // TODO (Người 3): bấm tvTuNgay / tvDenNgay -> DatePickerDialog -> gán lại rồi taiThongKe()
        //                 (kiểm tra tuNgay <= denNgay)
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiThongKe();
    }

    private void taiThongKe() {
        tvTuNgay.setText(FormatUtils.ngayDbSangVn(tuNgay));
        tvDenNgay.setText(FormatUtils.ngayDbSangVn(denNgay));

        ThongKe tk = donDatDAO.thongKe(tuNgay, denNgay);
        List<ThongKe.TheoSan> theoSan = donDatDAO.thongKeTheoSan(tuNgay, denNgay);

        tvDoanhThu.setText(FormatUtils.tien(tk.doanhThu));
        // TODO (Người 3): hiện tk.tongDon và số đơn từng trạng thái lên các TextView
        // TODO (Người 3): duyệt theoSan, thêm mỗi sân 1 dòng vào layoutTheoSan
        //                 (có thể vẽ thanh ngang tỉ lệ doanh thu, hoặc dùng thư viện biểu đồ)
    }
}
