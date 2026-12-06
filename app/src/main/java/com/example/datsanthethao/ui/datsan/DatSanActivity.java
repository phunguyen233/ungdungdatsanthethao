package com.example.datsanthethao.ui.datsan;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.data.DatSanDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.dondat.ChiTietDonActivity;

import java.util.Calendar;
import java.util.List;

/**
 * NGƯỜI 2 – ĐẶT LỊCH SÂN.
 * Luồng: chọn sân -> chọn ngày -> chọn giờ BD/KT -> nhập khách -> tính tiền
 *        -> kiểm tra trùng lịch -> xác nhận -> mở ChiTietDonActivity (Phân hệ 3).
 *
 * Có thể nhận Constants.EXTRA_SAN_ID (từ Chi tiết sân) để chọn sẵn sân.
 */
public class DatSanActivity extends BaseActivity {

    private Spinner spSan;
    private TextView tvGiaSan, tvNgay, tvGioBatDau, tvGioKetThuc, tvLichDaDat, tvThoiLuong, tvTongTien;
    private EditText edtTenKhach, edtSdtKhach, edtGhiChu;

    private SanDAO sanDAO;
    private DatSanDAO datSanDAO;
    private List<San> dsSan;

    // Giá trị đang chọn (định dạng lưu DB)
    private San sanDaChon;
    private String ngayDaChon;      // yyyy-MM-dd
    private String gioBatDau;       // HH:mm
    private String gioKetThuc;      // HH:mm

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dat_san);
        datTieuDe("Đặt lịch sân", true);

        sanDAO = new SanDAO(this);
        datSanDAO = new DatSanDAO(this);

        spSan = findViewById(R.id.spSan);
        tvGiaSan = findViewById(R.id.tvGiaSan);
        tvNgay = findViewById(R.id.tvNgay);
        tvGioBatDau = findViewById(R.id.tvGioBatDau);
        tvGioKetThuc = findViewById(R.id.tvGioKetThuc);
        tvLichDaDat = findViewById(R.id.tvLichDaDat);
        tvThoiLuong = findViewById(R.id.tvThoiLuong);
        tvTongTien = findViewById(R.id.tvTongTien);
        edtTenKhach = findViewById(R.id.edtTenKhach);
        edtSdtKhach = findViewById(R.id.edtSdtKhach);
        edtGhiChu = findViewById(R.id.edtGhiChu);

        dsSan = sanDAO.layDangHoatDong();
        long sanIdTruyenVao = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);

        // 1. Đổ dsSan vào spSan bằng ArrayAdapter<San>
        ArrayAdapter<San> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, dsSan);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSan.setAdapter(adapter);

        // Nếu mở từ Chi tiết sân -> tìm và chọn sẵn sân tương ứng
        if (sanIdTruyenVao != -1 && dsSan != null) {
            for (int i = 0; i < dsSan.size(); i++) {
                if (dsSan.get(i).getId() == sanIdTruyenVao) {
                    spSan.setSelection(i);
                    break;
                }
            }
        }

        // Lắng nghe sự kiện đổi sân trên Spinner
        spSan.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                sanDaChon = dsSan.get(position);
                tvGiaSan.setText("Giá thuê: " + FormatUtils.tien(sanDaChon.getGiaThue()) + "/giờ");
                capNhatLichDaDat();
                capNhatTongTien();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                sanDaChon = null;
            }
        });

        // Mặc định chọn sẵn ngày hôm nay để nhân viên tiện thao tác
        ngayDaChon = FormatUtils.homNay();
        tvNgay.setText(FormatUtils.ngayDbSangVn(ngayDaChon));

        tvNgay.setOnClickListener(v -> chonNgay());
        tvGioBatDau.setOnClickListener(v -> chonGio(true));
        tvGioKetThuc.setOnClickListener(v -> chonGio(false));
        findViewById(R.id.btnXacNhanDat).setOnClickListener(v -> xacNhanDatSan());
    }

    /** Mở DatePickerDialog, không cho chọn ngày đã qua. */
    private void chonNgay() {
        Calendar cal = Calendar.getInstance();
        if (ngayDaChon != null && ngayDaChon.contains("-")) {
            String[] parts = ngayDaChon.split("-");
            cal.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    ngayDaChon = FormatUtils.taoNgayDb(year, month, dayOfMonth);
                    tvNgay.setText(FormatUtils.ngayDbSangVn(ngayDaChon));
                    capNhatLichDaDat();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        // Chặn ngày quá khứ (- 1000ms để không chặn nhầm ngày hôm nay)
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    /** Mở TimePickerDialog cho giờ bắt đầu hoặc kết thúc. */
    private void chonGio(boolean laGioBatDau) {
        int gioMacDinh = 7;
        int phutMacDinh = 0;

        String gioHienTai = laGioBatDau ? gioBatDau : gioKetThuc;
        if (gioHienTai != null && gioHienTai.contains(":")) {
            String[] p = gioHienTai.split(":");
            gioMacDinh = Integer.parseInt(p[0]);
            phutMacDinh = Integer.parseInt(p[1]);
        } else if (!laGioBatDau && gioBatDau != null) {
            int phutBD = FormatUtils.gioSangPhut(gioBatDau) + 60;
            gioMacDinh = Math.min(22, phutBD / 60);
            phutMacDinh = (phutBD > 22 * 60) ? 0 : (phutBD % 60);
        }

        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    // Làm tròn theo Constants.BUOC_PHUT (30 phút)
                    int buoc = Constants.BUOC_PHUT;
                    int phutTron = Math.round((float) minute / buoc) * buoc;
                    int gioTron = hourOfDay;
                    if (phutTron == 60) {
                        phutTron = 0;
                        gioTron = (gioTron + 1) % 24;
                    }

                    String chuoiGio = FormatUtils.taoGio(gioTron, phutTron);
                    if (laGioBatDau) {
                        gioBatDau = chuoiGio;
                        tvGioBatDau.setText(gioBatDau);

                        // Tự gợi ý giờ kết thúc = giờ bắt đầu + 1 tiếng nếu chưa chọn
                        if (gioKetThuc == null) {
                            int phutGoiY = FormatUtils.gioSangPhut(gioBatDau) + 60;
                            if (phutGoiY <= FormatUtils.gioSangPhut(Constants.GIO_DONG_CUA)) {
                                gioKetThuc = FormatUtils.phutSangGio(phutGoiY);
                                tvGioKetThuc.setText(gioKetThuc);
                            }
                        }
                    } else {
                        gioKetThuc = chuoiGio;
                        tvGioKetThuc.setText(gioKetThuc);
                    }
                    capNhatTongTien();
                },
                gioMacDinh,
                phutMacDinh,
                true // Chế độ 24 giờ
        );
        dialog.show();
    }

    /** Hiện các khung giờ đã bị đặt của sân + ngày đang chọn. */
    private void capNhatLichDaDat() {
        if (sanDaChon == null || ngayDaChon == null) {
            tvLichDaDat.setText("");
            return;
        }
        List<DonDat> lichDaDat = datSanDAO.layLichDaDat(sanDaChon.getId(), ngayDaChon);
        if (lichDaDat == null || lichDaDat.isEmpty()) {
            tvLichDaDat.setText("Cả ngày còn trống");
        } else {
            StringBuilder sb = new StringBuilder("Đã có người đặt: ");
            for (int i = 0; i < lichDaDat.size(); i++) {
                DonDat d = lichDaDat.get(i);
                sb.append(d.getGioBatDau()).append("–").append(d.getGioKetThuc());
                if (i < lichDaDat.size() - 1) {
                    sb.append(", ");
                }
            }
            tvLichDaDat.setText(sb.toString());
        }
    }

    /** Tổng tiền = FormatUtils.tinhTongTien(giá sân, giờ BD, giờ KT). */
    private void capNhatTongTien() {
        if (sanDaChon == null || gioBatDau == null || gioKetThuc == null) {
            tvThoiLuong.setText("");
            tvTongTien.setText("Tổng tiền: 0 đ");
            return;
        }
        int soPhut = FormatUtils.soPhut(gioBatDau, gioKetThuc);
        if (soPhut <= 0) {
            tvThoiLuong.setText("Giờ kết thúc phải sau giờ bắt đầu");
            tvTongTien.setText("Tổng tiền: 0 đ");
            return;
        }
        long tongTien = FormatUtils.tinhTongTien(sanDaChon.getGiaThue(), gioBatDau, gioKetThuc);
        tvThoiLuong.setText("Thời lượng: " + FormatUtils.thoiLuong(soPhut));
        tvTongTien.setText("Tổng tiền: " + FormatUtils.tien(tongTien));
    }

    /**
     * @return null nếu hợp lệ, ngược lại là câu báo lỗi.
     */
    private String kiemTraHopLe() {
        if (sanDaChon == null) {
            return "Vui lòng chọn sân thể thao";
        }
        if (ngayDaChon == null || ngayDaChon.isEmpty()) {
            return "Vui lòng chọn ngày đặt sân";
        }
        if (gioBatDau == null || gioBatDau.isEmpty()) {
            return "Vui lòng chọn giờ bắt đầu";
        }
        if (gioKetThuc == null || gioKetThuc.isEmpty()) {
            return "Vui lòng chọn giờ kết thúc";
        }

        int phutBD = FormatUtils.gioSangPhut(gioBatDau);
        int phutKT = FormatUtils.gioSangPhut(gioKetThuc);

        if (phutKT <= phutBD) {
            return "Giờ kết thúc phải sau giờ bắt đầu";
        }

        int phutMoCua = FormatUtils.gioSangPhut(Constants.GIO_MO_CUA);
        int phutDongCua = FormatUtils.gioSangPhut(Constants.GIO_DONG_CUA);
        if (phutBD < phutMoCua || phutKT > phutDongCua) {
            return "Chỉ nhận đặt sân trong khung giờ " + Constants.GIO_MO_CUA + " – " + Constants.GIO_DONG_CUA;
        }

        if (phutKT - phutBD < Constants.THOI_LUONG_TOI_THIEU_PHUT) {
            return "Thời lượng đặt tối thiểu là " + Constants.THOI_LUONG_TOI_THIEU_PHUT + " phút";
        }

        // Nếu đặt cho hôm nay thì giờ bắt đầu phải sau giờ hiện tại
        if (ngayDaChon.equals(FormatUtils.homNay())) {
            Calendar now = Calendar.getInstance();
            int phutHienTai = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
            if (phutBD <= phutHienTai) {
                return "Giờ bắt đầu phải sau thời điểm hiện tại";
            }
        }

        String tenKhach = edtTenKhach.getText().toString().trim();
        if (tenKhach.isEmpty()) {
            edtTenKhach.requestFocus();
            return "Vui lòng nhập họ tên khách hàng";
        }

        String sdt = edtSdtKhach.getText().toString().trim();
        if (!sdt.matches("0\\d{9}")) {
            edtSdtKhach.requestFocus();
            return "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0";
        }

        return null;
    }

    private void xacNhanDatSan() {
        String loi = kiemTraHopLe();
        if (loi != null) {
            thongBao(loi);
            return;
        }
        if (datSanDAO.kiemTraTrungLich(sanDaChon.getId(), ngayDaChon, gioBatDau, gioKetThuc)) {
            thongBao("Khung giờ này đã có người đặt, vui lòng chọn giờ khác");
            return;
        }

        String tenKhach = edtTenKhach.getText().toString().trim();
        String sdt = edtSdtKhach.getText().toString().trim();
        long tongTien = FormatUtils.tinhTongTien(sanDaChon.getGiaThue(), gioBatDau, gioKetThuc);

        // Hiện AlertDialog tóm tắt đơn trước khi lưu
        String tomTat = "Sân: " + sanDaChon.getTenSan()
                + "\nNgày: " + FormatUtils.ngayDbSangVn(ngayDaChon)
                + "\nGiờ: " + gioBatDau + " – " + gioKetThuc
                + "\nKhách hàng: " + tenKhach + " (" + sdt + ")"
                + "\nTổng tiền: " + FormatUtils.tien(tongTien);

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận thông tin đặt sân")
                .setMessage(tomTat)
                .setPositiveButton("Xác nhận", (dialog, which) -> luuDonDatSan())
                .setNegativeButton("Huỷ", null)
                .show();
    }

    private void luuDonDatSan() {
        DonDat don = new DonDat();
        don.setSanId(sanDaChon.getId());
        don.setTenKhach(edtTenKhach.getText().toString().trim());
        don.setSdtKhach(edtSdtKhach.getText().toString().trim());
        don.setGhiChu(edtGhiChu.getText().toString().trim());
        don.setNgayDat(ngayDaChon);
        don.setGioBatDau(gioBatDau);
        don.setGioKetThuc(gioKetThuc);
        don.setDonGia(sanDaChon.getGiaThue());

        long donId = datSanDAO.taoDon(don);
        if (donId == -1) {
            thongBao("Đặt sân thất bại (có thể vừa bị trùng lịch)");
            return;
        }
        thongBao("Đặt sân thành công!");

        // ===== TÍCH HỢP: sang Phân hệ 3 xem đơn vừa tạo =====
        Intent i = new Intent(this, ChiTietDonActivity.class);
        i.putExtra(Constants.EXTRA_DON_ID, donId);
        startActivity(i);
        finish();
    }
}