package com.example.datsanthethao.ui.datsan;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.data.DatSanDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.dondat.ChiTietDonActivity;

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
        // TODO (Người 2): đổ dsSan vào spSan (ArrayAdapter<San>), chọn sẵn sân có id = sanIdTruyenVao
        // TODO (Người 2): khi chọn sân -> sanDaChon = ..., hiện giá, gọi capNhatLichDaDat() + capNhatTongTien()

        tvNgay.setOnClickListener(v -> chonNgay());
        tvGioBatDau.setOnClickListener(v -> chonGio(true));
        tvGioKetThuc.setOnClickListener(v -> chonGio(false));
        findViewById(R.id.btnXacNhanDat).setOnClickListener(v -> xacNhanDatSan());
    }

    /** Mở DatePickerDialog, không cho chọn ngày đã qua. */
    private void chonNgay() {
        // TODO (Người 2): ngayDaChon = FormatUtils.taoNgayDb(...); tvNgay hiện dd/MM/yyyy
        //                 rồi capNhatLichDaDat();
    }

    /** Mở TimePickerDialog cho giờ bắt đầu hoặc kết thúc. */
    private void chonGio(boolean laGioBatDau) {
        // TODO (Người 2): làm tròn theo Constants.BUOC_PHUT, gán gioBatDau / gioKetThuc
        //                 rồi capNhatTongTien();
    }

    /** Hiện các khung giờ đã bị đặt của sân + ngày đang chọn. */
    private void capNhatLichDaDat() {
        // TODO (Người 2): datSanDAO.layLichDaDat(sanDaChon.getId(), ngayDaChon)
        //                 -> tvLichDaDat: "Đã có người đặt: 17:00–19:00, 19:00–21:00"
    }

    /** Tổng tiền = FormatUtils.tinhTongTien(giá sân, giờ BD, giờ KT). */
    private void capNhatTongTien() {
        // TODO (Người 2): hiện tvThoiLuong (FormatUtils.thoiLuong) và tvTongTien (FormatUtils.tien)
    }

    /**
     * @return null nếu hợp lệ, ngược lại là câu báo lỗi.
     * Cần kiểm tra: đã chọn sân/ngày/giờ; giờ KT > giờ BD; trong Constants.GIO_MO_CUA–GIO_DONG_CUA;
     * thời lượng >= Constants.THOI_LUONG_TOI_THIEU_PHUT; nếu là hôm nay thì giờ BD chưa qua;
     * tên khách không rỗng; SĐT 10 số bắt đầu bằng 0.
     */
    private String kiemTraHopLe() {
        // TODO (Người 2)
        return "Chưa làm phần kiểm tra";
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
        // TODO (Người 2): có thể hiện AlertDialog tóm tắt đơn trước khi lưu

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
