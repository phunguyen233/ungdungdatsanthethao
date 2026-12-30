package com.example.datsanthethao.ui.chusan.lichtong;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DatSanDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.chusan.dondat.ChiTietDonActivity;
import com.example.datsanthethao.ui.chusan.dondat.DatSanActivity;

import java.util.Calendar;

/**
 * BẢNG LỊCH TỔNG – xem cùng lúc mọi sân trong 1 ngày để trả lời nhanh khách gọi:
 * "tối nay còn sân nào trống?". Chạm ô trống -> tạo lịch đúng sân + giờ; chạm đơn -> xem đơn.
 */
public class LichTongActivity extends BaseActivity {

    private LichTongView bangLich;
    private TextView tvThu, tvNgay, tvTomTat;
    private View dangTai, tvTrong;
    private DatSanDAO datSanDAO;
    private String ngay = FormatUtils.homNay();
    private int lanTai = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lich_tong);
        datTieuDe("Lịch tổng các sân", true);
        datSanDAO = new DatSanDAO(this);

        bangLich = findViewById(R.id.bangLich);
        tvThu = findViewById(R.id.tvThu);
        tvNgay = findViewById(R.id.tvNgay);
        tvTomTat = findViewById(R.id.tvTomTat);
        dangTai = findViewById(R.id.dangTai);
        tvTrong = findViewById(R.id.tvTrong);

        findViewById(R.id.btnNgayTruoc).setOnClickListener(v -> doiNgay(-1));
        findViewById(R.id.btnNgaySau).setOnClickListener(v -> doiNgay(1));
        findViewById(R.id.btnHomNay).setOnClickListener(v -> datNgay(FormatUtils.homNay()));
        findViewById(R.id.khungNgay).setOnClickListener(v -> {
            Calendar c = UiUtils.ngayDbSangLich(ngay);
            new DatePickerDialog(this, (dp, y, m, d) -> datNgay(FormatUtils.taoNgayDb(y, m, d)),
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        bangLich.setKhiChon(new LichTongView.KhiChon() {
            @Override
            public void chonDon(DonDat don) {
                Intent i = new Intent(LichTongActivity.this, ChiTietDonActivity.class);
                i.putExtra(Constants.EXTRA_DON_ID, don.getId());
                startActivity(i);
            }

            @Override
            public void chonOTrong(San san, String gioBatDau) {
                Intent i = new Intent(LichTongActivity.this, DatSanActivity.class);
                i.putExtra(Constants.EXTRA_SAN_ID, san.getId());
                i.putExtra(Constants.EXTRA_NGAY, ngay);
                i.putExtra(Constants.EXTRA_GIO, gioBatDau);
                startActivity(i);
            }
        });
        veNgay();
    }

    @Override
    protected void onResume() {
        super.onResume();
        tai();
    }

    private void doiNgay(int soNgay) {
        Calendar c = UiUtils.ngayDbSangLich(ngay);
        c.add(Calendar.DAY_OF_MONTH, soNgay);
        datNgay(FormatUtils.taoNgayDb(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)));
    }

    private void datNgay(String n) {
        ngay = n;
        veNgay();
        tai();
    }

    private void veNgay() {
        Calendar c = UiUtils.ngayDbSangLich(ngay);
        boolean homNay = ngay.equals(FormatUtils.homNay());
        tvThu.setText(homNay ? "Hôm nay" : UiUtils.thu(c));
        tvNgay.setText(FormatUtils.ngayDbSangVn(ngay));
        findViewById(R.id.btnHomNay).setVisibility(homNay ? View.GONE : View.VISIBLE);
    }

    private void tai() {
        String n = ngay;
        int lan = ++lanTai;
        dangTai.setVisibility(View.VISIBLE);
        ChayNen.chay(this, () -> datSanDAO.layLichTong(n), ds -> {
            if (lan != lanTai) return;
            dangTai.setVisibility(View.GONE);
            tvTrong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
            int phutBayGio = -1;
            if (n.equals(FormatUtils.homNay())) {
                Calendar now = Calendar.getInstance();
                phutBayGio = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
            }
            int soDon = 0;
            long tien = 0;
            for (DatSanDAO.SanTrongNgay s : ds) {
                for (DonDat d : s.don) {
                    soDon++;
                    tien += d.getTongTien();
                }
            }
            tvTomTat.setText(ds.size() + " sân · " + soDon + " đơn · " + FormatUtils.tien(tien)
                    + "  —  chạm ô trống để tạo lịch");
            bangLich.datDuLieu(n, ds, phutBayGio);
        }, loi -> {
            if (lan != lanTai) return;
            dangTai.setVisibility(View.GONE);
            thongBao(loi);
        });
    }
}
