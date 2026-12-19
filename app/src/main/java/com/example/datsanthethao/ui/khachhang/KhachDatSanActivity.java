package com.example.datsanthethao.ui.khachhang;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.KhachHangDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Khách hàng xem sân và tự đặt: chọn ngày → chọn khung giờ trống (ô 30 phút) → gửi yêu cầu.
 * Đơn tạo ra ở trạng thái "chờ xác nhận"; máy chủ kiểm tra lại trùng lịch, giờ mở cửa, giờ đã qua.
 */
public class KhachDatSanActivity extends BaseActivity {

    private static final int SO_NGAY_HIEN = 14;

    private KhachHangDAO dao;
    private San san;
    private String ngayDaChon = FormatUtils.homNay();
    private LinearLayout dsNgay;
    private GridLayout luoiGio;
    private TextView tvNgay, tvLichDaDat, tvGioChon, tvThoiLuong, tvTongTien;
    private TextInputLayout tilGhiChu;
    private MaterialButton btnDatSan;

    private final List<TextView> oGio = new ArrayList<>();
    private int[] phutOGio = new int[0];
    private boolean[] oBiKhoa = new boolean[0], oDaDat = new boolean[0];
    private int chiSoBD = -1, chiSoKT = -1, lanTaiLich;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kh_dat_san);
        datTieuDe("Đặt sân", true);
        dao = new KhachHangDAO(this);
        dsNgay = findViewById(R.id.dsNgay);
        luoiGio = findViewById(R.id.luoiGio);
        tvNgay = findViewById(R.id.tvNgay);
        tvLichDaDat = findViewById(R.id.tvLichDaDat);
        tvGioChon = findViewById(R.id.tvGioChon);
        tvThoiLuong = findViewById(R.id.tvThoiLuong);
        tvTongTien = findViewById(R.id.tvTongTien);
        tilGhiChu = findViewById(R.id.tilGhiChu);
        btnDatSan = findViewById(R.id.btnDatSan);
        btnDatSan.setEnabled(false);
        btnDatSan.setOnClickListener(v -> hoiXacNhan());

        long sanId = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);
        ChayNen.chay(this, () -> dao.laySan(sanId), s -> {
            if (s == null) {
                thongBao("Sân này hiện không nhận đặt");
                finish();
                return;
            }
            san = s;
            veThongTinSan();
            veDanhSachNgay();
            taoLuoiGio();
            taiLich();
        }, loi -> {
            thongBao(loi);
            finish();
        });
    }

    // ===================== Thông tin sân =====================

    private void veThongTinSan() {
        int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(san.getLoaiSan()));
        ImageView iv = findViewById(R.id.ivLoaiSan);
        iv.setImageResource(UiUtils.iconLoaiSan(san.getLoaiSan()));
        iv.setImageTintList(ColorStateList.valueOf(mau));
        iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        ((TextView) findViewById(R.id.tvTenSan)).setText(san.getTenSan());
        ((TextView) findViewById(R.id.tvLoaiSan)).setText(san.getLoaiSan());
        ((TextView) findViewById(R.id.tvGia)).setText(FormatUtils.tien(san.getGiaThue()) + "/giờ");
        dong(R.id.dongCoSo, R.drawable.ic_san, "Cơ sở", san.getTenCoSo());
        String dc = co(san.getDiaChi()) ? san.getDiaChi() : san.getDiaChiCoSo();
        dong(R.id.dongDiaChi, R.drawable.ic_location, "Địa chỉ", dc);
        dong(R.id.dongLienHe, R.drawable.ic_phone, "Liên hệ", san.getSdtCoSo());
        dong(R.id.dongGioMo, R.drawable.ic_clock, "Giờ mở cửa", san.getGioMoCua() + " – " + san.getGioDongCua()
                + (san.coGioVang() ? "\n" + san.moTaGioVang() : ""));
        dong(R.id.dongMoTa, R.drawable.ic_notes, "Giới thiệu", san.getMoTa());
    }

    private void dong(int id, int icon, String nhan, String giaTri) {
        View d = findViewById(id);
        if (!co(giaTri)) {
            d.setVisibility(View.GONE);
            return;
        }
        ((ImageView) d.findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) d.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) d.findViewById(R.id.tvGiaTri)).setText(giaTri);
    }

    private static boolean co(String s) {
        return s != null && !s.trim().isEmpty();
    }

    // ===================== 1. Chọn ngày =====================

    private void veDanhSachNgay() {
        dsNgay.removeAllViews();
        LayoutInflater inf = getLayoutInflater();
        Calendar c = Calendar.getInstance();
        boolean daChonTrongDai = false;
        for (int i = 0; i < SO_NGAY_HIEN; i++) {
            String ngayDb = FormatUtils.taoNgayDb(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            View o = inf.inflate(R.layout.item_ngay, dsNgay, false);
            ((TextView) o.findViewById(R.id.tvThu)).setText(i == 0 ? "Hôm nay" : UiUtils.thuNgan(c));
            ((TextView) o.findViewById(R.id.tvSoNgay)).setText(String.valueOf(c.get(Calendar.DAY_OF_MONTH)));
            ((TextView) o.findViewById(R.id.tvThang)).setText("Th" + (c.get(Calendar.MONTH) + 1));
            boolean chon = ngayDb.equals(ngayDaChon);
            daChonTrongDai |= chon;
            danhDauNgay(o, chon);
            o.setOnClickListener(v -> doiNgay(ngayDb));
            dsNgay.addView(o);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        View khac = inf.inflate(R.layout.item_ngay, dsNgay, false);
        ((TextView) khac.findViewById(R.id.tvThu)).setText("Khác");
        Calendar n = UiUtils.ngayDbSangLich(ngayDaChon);
        ((TextView) khac.findViewById(R.id.tvSoNgay)).setText(daChonTrongDai ? "📅" : String.valueOf(n.get(Calendar.DAY_OF_MONTH)));
        ((TextView) khac.findViewById(R.id.tvThang)).setText(daChonTrongDai ? "Lịch" : "Th" + (n.get(Calendar.MONTH) + 1));
        danhDauNgay(khac, !daChonTrongDai);
        khac.setOnClickListener(v -> {
            Calendar cal = UiUtils.ngayDbSangLich(ngayDaChon);
            DatePickerDialog d = new DatePickerDialog(this,
                    (view, y, m, day) -> doiNgay(FormatUtils.taoNgayDb(y, m, day)),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            d.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            d.show();
        });
        dsNgay.addView(khac);
        tvNgay.setText(UiUtils.thu(UiUtils.ngayDbSangLich(ngayDaChon)) + ", " + FormatUtils.ngayDbSangVn(ngayDaChon));
    }

    private void danhDauNgay(View o, boolean chon) {
        o.setSelected(chon);
        int chu = UiUtils.mau(this, chon ? R.color.white : R.color.chu_chinh);
        int phu = chon ? 0xCCFFFFFF : UiUtils.mau(this, R.color.chu_phu);
        ((TextView) o.findViewById(R.id.tvSoNgay)).setTextColor(chu);
        ((TextView) o.findViewById(R.id.tvThu)).setTextColor(phu);
        ((TextView) o.findViewById(R.id.tvThang)).setTextColor(phu);
    }

    private void doiNgay(String ngay) {
        ngayDaChon = ngay;
        veDanhSachNgay();
        taiLich();
    }

    // ===================== 2. Chọn khung giờ =====================

    private void taoLuoiGio() {
        luoiGio.removeAllViews();
        oGio.clear();
        int mo = FormatUtils.gioSangPhut(san.getGioMoCua());
        int dong = FormatUtils.gioSangPhut(san.getGioDongCua());
        int soO = Math.max(0, (dong - mo) / Constants.BUOC_PHUT);
        phutOGio = new int[soO];
        oBiKhoa = new boolean[soO];
        oDaDat = new boolean[soO];
        int le = UiUtils.dp(this, 3);
        for (int i = 0; i < soO; i++) {
            phutOGio[i] = mo + i * Constants.BUOC_PHUT;
            TextView o = new TextView(this);
            o.setText(FormatUtils.phutSangGio(phutOGio[i]));
            o.setGravity(Gravity.CENTER);
            o.setTextSize(14);
            o.setBackgroundResource(R.drawable.bg_slot);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            lp.height = UiUtils.dp(this, 40);
            lp.setMargins(le, le, le, le);
            final int chiSo = i;
            o.setOnClickListener(v -> chamOGio(chiSo));
            luoiGio.addView(o, lp);
            oGio.add(o);
        }
    }

    private void taiLich() {
        int lan = ++lanTaiLich;
        String ngay = ngayDaChon;
        tvLichDaDat.setText("Đang tải…");
        ChayNen.chay(this, () -> dao.layLichDaDat(san.getId(), ngay), lich -> {
            if (lan == lanTaiLich) apLich(lich);
        }, loi -> {
            tvLichDaDat.setText("");
            thongBao(loi);
        });
    }

    private void apLich(List<DonDat> lich) {
        int phutHienTai = -1;
        if (ngayDaChon.equals(FormatUtils.homNay())) {
            Calendar now = Calendar.getInstance();
            phutHienTai = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        }
        int soTrong = 0;
        for (int i = 0; i < phutOGio.length; i++) {
            int bd = phutOGio[i], kt = bd + Constants.BUOC_PHUT;
            boolean daDat = false;
            for (DonDat d : lich) {
                if (bd < FormatUtils.gioSangPhut(d.getGioKetThuc()) && kt > FormatUtils.gioSangPhut(d.getGioBatDau())) {
                    daDat = true;
                    break;
                }
            }
            boolean daQua = bd <= phutHienTai;
            oDaDat[i] = daDat;
            oBiKhoa[i] = daDat || daQua;
            if (!oBiKhoa[i]) soTrong++;
            TextView o = oGio.get(i);
            o.setEnabled(!oBiKhoa[i]);
            o.setBackgroundResource(daDat ? R.drawable.bg_slot_da_dat : R.drawable.bg_slot);
            o.setPaintFlags(daDat ? o.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                    : o.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            boolean vang = san.phutGioVang(ngayDaChon, FormatUtils.phutSangGio(bd), FormatUtils.phutSangGio(kt)) > 0;
            o.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, vang ? R.drawable.cham_gio_vang : 0);
        }
        tvLichDaDat.setText(soTrong == 0 ? "Hết giờ trống" : soTrong + " ô trống");
        if (chiSoBD != -1 && !khoangTrong(chiSoBD, chiSoKT)) chiSoBD = chiSoKT = -1;
        veLuaChon();
    }

    private boolean khoangTrong(int tu, int den) {
        for (int i = tu; i <= den; i++) if (oBiKhoa[i]) return false;
        return true;
    }

    private void chamOGio(int i) {
        if (oBiKhoa[i]) return;
        if (chiSoBD == -1 || i <= chiSoKT) {
            chiSoBD = i;
            chiSoKT = (i + 1 < phutOGio.length && !oBiKhoa[i + 1]) ? i + 1 : i; // mặc định 60 phút
        } else if (khoangTrong(chiSoKT + 1, i)) {
            chiSoKT = i;
        } else {
            thongBaoNhe("Khoảng giờ này vướng lịch đã đặt, đã chọn lại từ " + FormatUtils.phutSangGio(phutOGio[i]));
            chiSoBD = i;
            chiSoKT = (i + 1 < phutOGio.length && !oBiKhoa[i + 1]) ? i + 1 : i;
        }
        veLuaChon();
    }

    private String gioBD() {
        return chiSoBD == -1 ? null : FormatUtils.phutSangGio(phutOGio[chiSoBD]);
    }

    private String gioKT() {
        return chiSoBD == -1 ? null : FormatUtils.phutSangGio(phutOGio[chiSoKT] + Constants.BUOC_PHUT);
    }

    private void veLuaChon() {
        for (int i = 0; i < oGio.size(); i++) {
            TextView o = oGio.get(i);
            boolean chon = chiSoBD != -1 && i >= chiSoBD && i <= chiSoKT;
            o.setSelected(chon);
            o.setTextColor(UiUtils.mau(this, chon ? R.color.white : oDaDat[i] ? R.color.mau_do
                    : oBiKhoa[i] ? R.color.chu_mo : R.color.chu_chinh));
        }
        if (chiSoBD == -1) {
            tvGioChon.setText("Chạm 1 ô để chọn giờ bắt đầu, chạm ô sau để kéo dài");
            tvThoiLuong.setText(FormatUtils.tien(san.getGiaThue()) + "/giờ");
            tvTongTien.setText("0 đ");
            btnDatSan.setEnabled(false);
            return;
        }
        int soPhut = FormatUtils.soPhut(gioBD(), gioKT());
        boolean du = soPhut >= Constants.THOI_LUONG_TOI_THIEU_PHUT;
        tvGioChon.setText(gioBD() + " – " + gioKT() + " · " + FormatUtils.thoiLuong(soPhut)
                + (du ? "" : "\nĐặt tối thiểu " + Constants.THOI_LUONG_TOI_THIEU_PHUT + " phút"));
        tvThoiLuong.setText("Tổng " + FormatUtils.thoiLuong(soPhut));
        tvTongTien.setText(FormatUtils.tien(san.tinhTien(ngayDaChon, gioBD(), gioKT())));
        btnDatSan.setEnabled(du);
    }

    // ===================== 3. Xác nhận + gửi =====================

    private void hoiXacNhan() {
        if (chiSoBD == -1) return;
        String bd = gioBD(), kt = gioKT(), ngay = ngayDaChon;
        String ghiChu = KiemTra.chu(tilGhiChu);
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_xac_nhan_dat_san, null);
        int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(san.getLoaiSan()));
        ImageView iv = v.findViewById(R.id.ivLoaiSan);
        iv.setImageResource(UiUtils.iconLoaiSan(san.getLoaiSan()));
        iv.setImageTintList(ColorStateList.valueOf(mau));
        iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        ((TextView) v.findViewById(R.id.tvTieuDeSheet)).setText("Gửi yêu cầu đặt sân");
        ((TextView) v.findViewById(R.id.tvPhuDeSheet)).setText("Chủ sân sẽ xác nhận đơn của bạn. Thanh toán tại sân.");
        ((TextView) v.findViewById(R.id.tvTenSan)).setText(san.getTenSan());
        ((TextView) v.findViewById(R.id.tvLoaiGia)).setText(san.getLoaiSan() + " · " + san.getTenCoSo());
        dongSheet(v.findViewById(R.id.dongNgay), R.drawable.ic_calendar, "Ngày", tvNgay.getText().toString());
        dongSheet(v.findViewById(R.id.dongGio), R.drawable.ic_clock, "Giờ",
                bd + " – " + kt + " (" + FormatUtils.thoiLuong(FormatUtils.soPhut(bd, kt)) + ")");
        dongSheet(v.findViewById(R.id.dongKhach), R.drawable.ic_location, "Địa chỉ",
                co(san.getDiaChi()) ? san.getDiaChi() : co(san.getDiaChiCoSo()) ? san.getDiaChiCoSo() : "—");
        dongSheet(v.findViewById(R.id.dongThanhToan), R.drawable.ic_notes, "Ghi chú", ghiChu.isEmpty() ? "Không có" : ghiChu);
        ((TextView) v.findViewById(R.id.tvTongTien)).setText(FormatUtils.tien(san.tinhTien(ngay, bd, kt)));
        MaterialButton ok = v.findViewById(R.id.btnXacNhan);
        ok.setText("Gửi yêu cầu");
        v.findViewById(R.id.btnXemLai).setOnClickListener(x -> sheet.dismiss());
        ok.setOnClickListener(x -> {
            sheet.dismiss();
            gui(ngay, bd, kt, ghiChu);
        });
        sheet.setContentView(v);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    private static void dongSheet(View dong, int icon, String nhan, String giaTri) {
        ((ImageView) dong.findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) dong.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) dong.findViewById(R.id.tvGiaTri)).setText(giaTri);
    }

    private void gui(String ngay, String bd, String kt, String ghiChu) {
        btnDatSan.setEnabled(false);
        ChayNen.chay(this, () -> dao.datSan(san.getId(), ngay, bd, kt, ghiChu), don -> {
            thongBao("Đã gửi yêu cầu đặt sân #" + don.getId() + ". Chờ chủ sân xác nhận.");
            Intent i = new Intent(this, KhachMainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            i.putExtra(Constants.EXTRA_TAB, R.id.nav_kh_don);
            startActivity(i);
            finish();
        }, loi -> {
            thongBao(loi);
            chiSoBD = chiSoKT = -1; // lịch có thể vừa thay đổi: tải lại
            taiLich();
        });
    }
}
