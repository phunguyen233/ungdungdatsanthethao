package com.example.datsanthethao.ui.datsan;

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
import com.example.datsanthethao.data.DatSanDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.dondat.ChiTietDonActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * NGƯỜI 2 – ĐẶT LỊCH SÂN.
 * Luồng: chọn sân (thẻ) -> chọn ngày (dải 14 ngày) -> chọn khung giờ (lưới ô 30 phút)
 *        -> nhập khách -> kiểm tra trùng lịch -> xác nhận -> mở ChiTietDonActivity (Phân hệ 3).
 *
 * Lưới giờ: mỗi ô = 30 phút (Constants.BUOC_PHUT) từ giờ mở cửa đến giờ đóng cửa.
 *  - Ô đã có người đặt / đã qua giờ: bị khoá.
 *  - Chạm 1 ô: chọn giờ bắt đầu (tự chọn sẵn 60 phút nếu ô kế tiếp trống).
 *  - Chạm 1 ô phía sau: kéo dài đến hết ô đó.
 *
 * Có thể nhận Constants.EXTRA_SAN_ID (từ Chi tiết sân) để chọn sẵn sân.
 */
public class DatSanActivity extends BaseActivity {

    private static final int SO_NGAY_HIEN = 14;

    private LinearLayout dsChonSan, dsNgay;
    private GridLayout luoiGio;
    private TextView tvGiaSan, tvNgay, tvGioBatDau, tvGioKetThuc, tvLichDaDat, tvThoiLuong, tvTongTien;
    private TextInputLayout tilTenKhach, tilSdtKhach, tilGhiChu;

    private SanDAO sanDAO;
    private DatSanDAO datSanDAO;
    private List<San> dsSan = new java.util.ArrayList<>();
    /** Đổi sân / ngày liên tục thì chỉ dùng lịch của lần chọn cuối. */
    private int lanTaiLich = 0;

    // Giá trị đang chọn (định dạng lưu DB)
    private San sanDaChon;
    private String ngayDaChon;      // yyyy-MM-dd
    private String gioBatDau;       // HH:mm
    private String gioKetThuc;      // HH:mm

    // Lưới giờ
    private final List<TextView> oGio = new ArrayList<>();
    private int[] phutOGio;          // phút bắt đầu của từng ô
    private boolean[] oBiKhoa;       // ô đã đặt hoặc đã qua
    private boolean[] oDaDat;        // ô đã có người đặt
    private int chiSoBD = -1, chiSoKT = -1; // khoảng ô đang chọn (gồm cả 2 đầu)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dat_san);
        datTieuDe("Đặt lịch sân", true);

        sanDAO = new SanDAO(this);
        datSanDAO = new DatSanDAO(this);

        dsChonSan = findViewById(R.id.dsChonSan);
        dsNgay = findViewById(R.id.dsNgay);
        luoiGio = findViewById(R.id.luoiGio);
        tvGiaSan = findViewById(R.id.tvGiaSan);
        tvNgay = findViewById(R.id.tvNgay);
        tvGioBatDau = findViewById(R.id.tvGioBatDau);
        tvGioKetThuc = findViewById(R.id.tvGioKetThuc);
        tvLichDaDat = findViewById(R.id.tvLichDaDat);
        tvThoiLuong = findViewById(R.id.tvThoiLuong);
        tvTongTien = findViewById(R.id.tvTongTien);
        tilTenKhach = findViewById(R.id.tilTenKhach);
        tilSdtKhach = findViewById(R.id.tilSdtKhach);
        tilGhiChu = findViewById(R.id.tilGhiChu);
        KiemTra.xoaLoiKhiGo(tilTenKhach, tilSdtKhach);

        // Các ô 30 phút trong ngày
        int mo = FormatUtils.gioSangPhut(Constants.GIO_MO_CUA);
        int dong = FormatUtils.gioSangPhut(Constants.GIO_DONG_CUA);
        int soO = (dong - mo) / Constants.BUOC_PHUT;
        phutOGio = new int[soO];
        oBiKhoa = new boolean[soO];
        oDaDat = new boolean[soO];
        for (int i = 0; i < soO; i++) phutOGio[i] = mo + i * Constants.BUOC_PHUT;
        taoLuoiGio();

        // Mặc định chọn sẵn ngày hôm nay; nếu hôm nay không còn đủ giờ đặt thì chọn ngày mai
        Calendar now = Calendar.getInstance();
        int phutHienTai = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        boolean hetGioHomNay = phutHienTai + Constants.THOI_LUONG_TOI_THIEU_PHUT > dong;
        ngayDaChon = hetGioHomNay ? FormatUtils.ngayCachHomNay(1) : FormatUtils.homNay();
        veDanhSachNgay();

        findViewById(R.id.btnXacNhanDat).setOnClickListener(v -> xacNhanDatSan());

        ChayNen.chay(this, () -> sanDAO.layDangHoatDong(), ds -> {
            dsSan = ds;
            findViewById(R.id.tvKhongCoSan).setVisibility(dsSan.isEmpty() ? View.VISIBLE : View.GONE);
            long sanIdTruyenVao = getIntent().getLongExtra(Constants.EXTRA_SAN_ID, -1);
            int viTriChon = 0;
            for (int i = 0; i < dsSan.size(); i++) {
                if (dsSan.get(i).getId() == sanIdTruyenVao) viTriChon = i;
            }
            veDanhSachSan();
            if (!dsSan.isEmpty()) chonSan(viTriChon);
        });
    }

    // ===================== 1. CHỌN SÂN =====================

    private void veDanhSachSan() {
        LayoutInflater inf = getLayoutInflater();
        for (int i = 0; i < dsSan.size(); i++) {
            San s = dsSan.get(i);
            View the = inf.inflate(R.layout.item_chon_san, dsChonSan, false);
            int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(s.getLoaiSan()));
            ImageView iv = the.findViewById(R.id.ivLoai);
            iv.setImageResource(UiUtils.iconLoaiSan(s.getLoaiSan()));
            iv.setImageTintList(ColorStateList.valueOf(mau));
            iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
            ((TextView) the.findViewById(R.id.tvTenSan)).setText(s.getTenSan());
            ((TextView) the.findViewById(R.id.tvGiaThue)).setText(FormatUtils.tien(s.getGiaThue()) + "/giờ");
            final int viTri = i;
            the.setOnClickListener(v -> chonSan(viTri));
            dsChonSan.addView(the);
        }
    }

    private void chonSan(int viTri) {
        sanDaChon = dsSan.get(viTri);
        for (int i = 0; i < dsChonSan.getChildCount(); i++) {
            dsChonSan.getChildAt(i).setSelected(i == viTri);
        }
        View the = dsChonSan.getChildAt(viTri);
        the.post(() -> ((View) dsChonSan.getParent()).scrollTo(Math.max(0, the.getLeft() - UiUtils.dp(this, 16)), 0));
        tvGiaSan.setText(sanDaChon.getLoaiSan());
        capNhatLichDaDat();
    }

    // ===================== 2. CHỌN NGÀY =====================

    /** Dải 14 ngày kể từ hôm nay + 1 ô "Khác" mở lịch. */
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

        // Ô "Khác": chọn ngày xa hơn bằng DatePicker
        View khac = inf.inflate(R.layout.item_ngay, dsNgay, false);
        ((TextView) khac.findViewById(R.id.tvThu)).setText("Khác");
        TextView tvSo = khac.findViewById(R.id.tvSoNgay);
        TextView tvThang = khac.findViewById(R.id.tvThang);
        if (daChonTrongDai) {
            tvSo.setText("📅");
            tvThang.setText("Lịch");
        } else {
            Calendar n = UiUtils.ngayDbSangLich(ngayDaChon);
            tvSo.setText(String.valueOf(n.get(Calendar.DAY_OF_MONTH)));
            tvThang.setText("Th" + (n.get(Calendar.MONTH) + 1));
        }
        danhDauNgay(khac, !daChonTrongDai);
        khac.setOnClickListener(v -> moLichChonNgay());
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

    private void doiNgay(String ngayDb) {
        ngayDaChon = ngayDb;
        veDanhSachNgay();
        capNhatLichDaDat();
    }

    /** Mở DatePickerDialog, không cho chọn ngày đã qua. */
    private void moLichChonNgay() {
        Calendar cal = UiUtils.ngayDbSangLich(ngayDaChon);
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> doiNgay(FormatUtils.taoNgayDb(year, month, dayOfMonth)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        // Chặn ngày quá khứ (- 1000ms để không chặn nhầm ngày hôm nay)
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    // ===================== 3. CHỌN KHUNG GIỜ =====================

    private void taoLuoiGio() {
        int le = UiUtils.dp(this, 3);
        for (int i = 0; i < phutOGio.length; i++) {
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

    /** Tính lại ô nào bị khoá cho sân + ngày đang chọn, xoá lựa chọn cũ nếu không còn hợp lệ. */
    private void capNhatLichDaDat() {
        if (sanDaChon == null || ngayDaChon == null) return;
        long sanId = sanDaChon.getId();
        String ngay = ngayDaChon;
        int lan = ++lanTaiLich;
        tvLichDaDat.setText("Đang tải lịch…");
        ChayNen.chay(this, () -> datSanDAO.layLichDaDat(sanId, ngay), lich -> {
            if (lan == lanTaiLich) apLichDaDat(lich);
        });
    }

    private void apLichDaDat(List<DonDat> lichDaDat) {

        int phutHienTai = -1;
        if (ngayDaChon.equals(FormatUtils.homNay())) {
            Calendar now = Calendar.getInstance();
            phutHienTai = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        }

        int soODaDat = 0, soOTrong = 0;
        for (int i = 0; i < phutOGio.length; i++) {
            int bd = phutOGio[i], kt = bd + Constants.BUOC_PHUT;
            boolean daDat = false;
            for (DonDat d : lichDaDat) {
                // Ô [bd, kt) chồng với đơn [BD, KT) khi bd < KT và kt > BD
                if (bd < FormatUtils.gioSangPhut(d.getGioKetThuc()) && kt > FormatUtils.gioSangPhut(d.getGioBatDau())) {
                    daDat = true;
                    break;
                }
            }
            boolean daQua = bd <= phutHienTai;
            oDaDat[i] = daDat;
            oBiKhoa[i] = daDat || daQua;
            if (daDat) soODaDat++;
            else if (!daQua) soOTrong++;

            TextView o = oGio.get(i);
            o.setEnabled(!oBiKhoa[i]);
            o.setBackgroundResource(daDat ? R.drawable.bg_slot_da_dat : R.drawable.bg_slot);
            o.setPaintFlags(daDat ? o.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                    : o.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }
        tvLichDaDat.setText(soOTrong == 0 ? "Hết khung trống"
                : soODaDat == 0 ? "Cả ngày còn trống" : soOTrong + " ô trống");

        // Lựa chọn cũ còn hợp lệ thì giữ, không thì bỏ
        if (chiSoBD != -1 && !khoangTrong(chiSoBD, chiSoKT)) {
            chiSoBD = chiSoKT = -1;
        }
        veLuaChonGio();
    }

    private boolean khoangTrong(int tu, int den) {
        for (int i = tu; i <= den; i++) if (oBiKhoa[i]) return false;
        return true;
    }

    private void chamOGio(int i) {
        if (oBiKhoa[i]) return;
        if (chiSoBD == -1 || i <= chiSoKT) {
            // Chọn mới: tự lấy luôn ô kế tiếp để đủ 60 phút nếu được
            chiSoBD = i;
            chiSoKT = (i + 1 < phutOGio.length && !oBiKhoa[i + 1]) ? i + 1 : i;
        } else if (khoangTrong(chiSoKT + 1, i)) {
            chiSoKT = i; // kéo dài
        } else {
            thongBaoNhe("Khoảng giờ này vướng lịch đã đặt, đã chọn lại từ " + FormatUtils.phutSangGio(phutOGio[i]));
            chiSoBD = i;
            chiSoKT = (i + 1 < phutOGio.length && !oBiKhoa[i + 1]) ? i + 1 : i;
        }
        veLuaChonGio();
    }

    private void veLuaChonGio() {
        for (int i = 0; i < oGio.size(); i++) {
            TextView o = oGio.get(i);
            boolean chon = chiSoBD != -1 && i >= chiSoBD && i <= chiSoKT;
            o.setSelected(chon);
            int mau = chon ? R.color.white
                    : oDaDat[i] ? R.color.mau_do
                    : oBiKhoa[i] ? R.color.chu_mo
                    : R.color.chu_chinh;
            o.setTextColor(UiUtils.mau(this, mau));
            o.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(this,
                    chon ? R.font.be_vietnam_pro_bold : R.font.be_vietnam_pro_regular));
        }
        if (chiSoBD == -1) {
            gioBatDau = gioKetThuc = null;
            tvGioBatDau.setText("");
            tvGioKetThuc.setText("");
        } else {
            gioBatDau = FormatUtils.phutSangGio(phutOGio[chiSoBD]);
            gioKetThuc = FormatUtils.phutSangGio(phutOGio[chiSoKT] + Constants.BUOC_PHUT);
            tvGioBatDau.setText(gioBatDau);
            tvGioKetThuc.setText(gioKetThuc);
        }
        capNhatTongTien();
    }

    /** Tổng tiền = FormatUtils.tinhTongTien(giá sân, giờ BD, giờ KT). */
    private void capNhatTongTien() {
        if (sanDaChon == null || gioBatDau == null || gioKetThuc == null) {
            tvThoiLuong.setText(sanDaChon == null ? "Tổng tiền" : FormatUtils.tien(sanDaChon.getGiaThue()) + "/giờ");
            tvTongTien.setText("0 đ");
            return;
        }
        int soPhut = FormatUtils.soPhut(gioBatDau, gioKetThuc);
        long tongTien = FormatUtils.tinhTongTien(sanDaChon.getGiaThue(), gioBatDau, gioKetThuc);
        tvThoiLuong.setText("Tổng tiền · " + FormatUtils.thoiLuong(soPhut));
        tvTongTien.setText(FormatUtils.tien(tongTien));
    }

    // ===================== 4. XÁC NHẬN =====================

    /**
     * @return null nếu hợp lệ, ngược lại là câu báo lỗi ("" = lỗi đã hiện ngay dưới ô nhập).
     */
    private String kiemTraHopLe() {
        if (sanDaChon == null) {
            return "Vui lòng chọn sân thể thao";
        }
        if (ngayDaChon == null || ngayDaChon.isEmpty()) {
            return "Vui lòng chọn ngày đặt sân";
        }
        if (gioBatDau == null || gioKetThuc == null) {
            return "Vui lòng chọn khung giờ trên lưới giờ";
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
            return "Thời lượng đặt tối thiểu là " + Constants.THOI_LUONG_TOI_THIEU_PHUT
                    + " phút – chạm thêm ô giờ phía sau để kéo dài";
        }

        // Nếu đặt cho hôm nay thì giờ bắt đầu phải sau giờ hiện tại
        if (ngayDaChon.equals(FormatUtils.homNay())) {
            Calendar now = Calendar.getInstance();
            int phutHienTai = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
            if (phutBD <= phutHienTai) {
                return "Giờ bắt đầu phải sau thời điểm hiện tại";
            }
        }

        if (KiemTra.chu(tilTenKhach).isEmpty()) {
            KiemTra.baoLoi(tilTenKhach, "Vui lòng nhập họ tên khách hàng");
            return "";
        }

        if (!KiemTra.laSdt(KiemTra.chu(tilSdtKhach))) {
            KiemTra.baoLoi(tilSdtKhach, "SĐT gồm 10 chữ số, bắt đầu bằng 0");
            return "";
        }

        return null;
    }

    private void xacNhanDatSan() {
        String loi = kiemTraHopLe();
        if (loi != null) {
            if (!loi.isEmpty()) thongBaoNhe(loi);
            return;
        }
        View btn = findViewById(R.id.btnXacNhanDat);
        btn.setEnabled(false);
        ChayNen.chay(this, () -> datSanDAO.kiemTraTrungLich(sanDaChon.getId(), ngayDaChon, gioBatDau, gioKetThuc),
                trung -> {
                    btn.setEnabled(true);
                    if (trung) {
                        thongBaoNhe("Khung giờ này vừa có người đặt, vui lòng chọn giờ khác");
                        capNhatLichDaDat();
                        return;
                    }
                    hoiXacNhan();
                }, loiMang -> {
                    btn.setEnabled(true);
                    thongBao(loiMang);
                });
    }

    /** Tóm tắt đơn trước khi lưu. */
    private void hoiXacNhan() {
        String tenKhach = KiemTra.chu(tilTenKhach);
        String sdt = KiemTra.chu(tilSdtKhach);
        long tongTien = FormatUtils.tinhTongTien(sanDaChon.getGiaThue(), gioBatDau, gioKetThuc);

        // Bảng trượt từ đáy tóm tắt đơn (giống cách các app đặt chỗ lớn xác nhận trước khi thanh toán)
        com.google.android.material.bottomsheet.BottomSheetDialog sheet =
                new com.google.android.material.bottomsheet.BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_xac_nhan_dat_san, null);

        int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(sanDaChon.getLoaiSan()));
        ImageView iv = v.findViewById(R.id.ivLoaiSan);
        iv.setImageResource(UiUtils.iconLoaiSan(sanDaChon.getLoaiSan()));
        iv.setImageTintList(ColorStateList.valueOf(mau));
        iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        ((TextView) v.findViewById(R.id.tvTenSan)).setText(sanDaChon.getTenSan());
        ((TextView) v.findViewById(R.id.tvLoaiGia)).setText(
                sanDaChon.getLoaiSan() + " · " + FormatUtils.tien(sanDaChon.getGiaThue()) + "/giờ");
        dongThongTin(v.findViewById(R.id.dongNgay), R.drawable.ic_calendar, "Ngày", tvNgay.getText().toString());
        dongThongTin(v.findViewById(R.id.dongGio), R.drawable.ic_clock, "Giờ", gioBatDau + " – " + gioKetThuc
                + " (" + FormatUtils.thoiLuong(FormatUtils.soPhut(gioBatDau, gioKetThuc)) + ")");
        dongThongTin(v.findViewById(R.id.dongKhach), R.drawable.ic_person, "Khách", tenKhach + "\n" + sdt);
        ((TextView) v.findViewById(R.id.tvTongTien)).setText(FormatUtils.tien(tongTien));

        v.findViewById(R.id.btnXemLai).setOnClickListener(x -> sheet.dismiss());
        v.findViewById(R.id.btnXacNhan).setOnClickListener(x -> {
            sheet.dismiss();
            luuDonDatSan();
        });
        sheet.setContentView(v);
        sheet.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    private static void dongThongTin(View dong, int icon, String nhan, String giaTri) {
        ((ImageView) dong.findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) dong.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) dong.findViewById(R.id.tvGiaTri)).setText(giaTri);
    }


    private void luuDonDatSan() {
        DonDat don = new DonDat();
        don.setSanId(sanDaChon.getId());
        don.setTenKhach(KiemTra.chu(tilTenKhach));
        don.setSdtKhach(KiemTra.chu(tilSdtKhach));
        don.setGhiChu(KiemTra.chu(tilGhiChu));
        don.setNgayDat(ngayDaChon);
        don.setGioBatDau(gioBatDau);
        don.setGioKetThuc(gioKetThuc);
        don.setDonGia(sanDaChon.getGiaThue());

        View btn = findViewById(R.id.btnXacNhanDat);
        btn.setEnabled(false);
        ChayNen.chay(this, () -> datSanDAO.taoDon(don), donId -> {
            btn.setEnabled(true);
            if (donId == -1) {
                thongBaoNhe("Đặt sân thất bại (có thể vừa bị trùng lịch)");
                capNhatLichDaDat();
                return;
            }
            thongBao("Đặt sân thành công!");

            // ===== TÍCH HỢP: sang Phân hệ 3 xem đơn vừa tạo =====
            Intent i = new Intent(this, ChiTietDonActivity.class);
            i.putExtra(Constants.EXTRA_DON_ID, donId);
            startActivity(i);
            finish();
        }, loi -> {
            btn.setEnabled(true);
            thongBao(loi);
        });
    }
}
