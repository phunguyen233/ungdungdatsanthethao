package com.example.datsanthethao.ui.datsan;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.ChonKhungGio;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DatSanDAO;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.data.KhachDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.LichCoDinh;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.dondat.ChiTietDonActivity;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * NGƯỜI 2 – TẠO LỊCH ĐẶT (chủ sân ghi lịch cho khách gọi điện / nhắn Zalo / đến sân).
 * Luồng: chọn sân (thẻ) -> chọn ngày (dải 14 ngày) -> chọn thời lượng + giờ bắt đầu
 *        -> nhập khách -> tiền cọc / giữ chỗ / lặp hằng tuần -> xác nhận -> mở ChiTietDonActivity.
 *
 * Lưới giờ: mỗi ô = 30 phút từ giờ mở cửa đến giờ đóng cửa CỦA SÂN ĐANG CHỌN.
 *  - Ô đã có người đặt / đã qua giờ: bị khoá. Ô giờ vàng có chấm vàng.
 *  - Chạm 1 ô: chọn giờ bắt đầu (tự chọn sẵn 60 phút nếu ô kế tiếp trống).
 *  - Chạm 1 ô phía sau: kéo dài đến hết ô đó.
 *
 * Extra nhận vào:
 *  - EXTRA_SAN_ID, EXTRA_NGAY, EXTRA_GIO: chọn sẵn sân / ngày / giờ (từ Chi tiết sân, Bảng lịch tổng)
 *  - EXTRA_TEN_KHACH, EXTRA_SDT_KHACH: điền sẵn khách (từ Khách hàng)
 *  - EXTRA_SUA_DON_ID: SỬA đơn có sẵn (đổi sân / ngày / giờ / khách)
 */
public class DatSanActivity extends BaseActivity {

    private static final int SO_NGAY_HIEN = 14;
    private static final String[] TEN_THU = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

    private LinearLayout dsChonSan, dsNgay;
    private ChonKhungGio chonGio;
    private TextView tvGiaSan, tvNgay, tvThoiLuong, tvTongTien;
    private TextInputLayout tilTenKhach, tilSdtKhach, tilGhiChu, tilDaThu;
    private MaterialSwitch swGiuCho, swLapLai;
    private ChipGroup cgThu;
    private MaterialButton btnDenNgay, btnXacNhanDat;

    private SanDAO sanDAO;
    private DatSanDAO datSanDAO;
    private KhachDAO khachDAO;
    private List<San> dsSan = new ArrayList<>();
    /** Đổi sân / ngày liên tục thì chỉ dùng lịch của lần chọn cuối. */
    private int lanTaiLich = 0;

    /** Đơn đang sửa (null = tạo mới). */
    private DonDat donSua;
    /** Giờ cần chọn sẵn khi lịch tải xong (từ đơn đang sửa / Bảng lịch tổng). */
    private String gioChoChonBD, gioChoChonKT;

    // Giá trị đang chọn (định dạng lưu DB)
    private San sanDaChon;
    private String ngayDaChon;      // yyyy-MM-dd
    private String gioBatDau;       // HH:mm
    private String gioKetThuc;      // HH:mm
    private String denNgayLap;      // yyyy-MM-dd – lặp lịch đến ngày này

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dat_san);

        long suaDonId = getIntent().getLongExtra(Constants.EXTRA_SUA_DON_ID, -1);
        datTieuDe(suaDonId > 0 ? "Sửa đơn đặt" : "Tạo lịch đặt", true);

        sanDAO = new SanDAO(this);
        datSanDAO = new DatSanDAO(this);
        khachDAO = new KhachDAO(this);

        dsChonSan = findViewById(R.id.dsChonSan);
        dsNgay = findViewById(R.id.dsNgay);
        chonGio = findViewById(R.id.chonGio);
        tvGiaSan = findViewById(R.id.tvGiaSan);
        tvNgay = findViewById(R.id.tvNgay);
        tvThoiLuong = findViewById(R.id.tvThoiLuong);
        tvTongTien = findViewById(R.id.tvTongTien);
        tilTenKhach = findViewById(R.id.tilTenKhach);
        tilSdtKhach = findViewById(R.id.tilSdtKhach);
        tilGhiChu = findViewById(R.id.tilGhiChu);
        tilDaThu = findViewById(R.id.tilDaThu);
        swGiuCho = findViewById(R.id.swGiuCho);
        swLapLai = findViewById(R.id.swLapLai);
        cgThu = findViewById(R.id.cgThu);
        btnDenNgay = findViewById(R.id.btnDenNgay);
        btnXacNhanDat = findViewById(R.id.btnXacNhanDat);
        KiemTra.xoaLoiKhiGo(tilTenKhach, tilSdtKhach, tilDaThu);

        chonGio.datKhiDoi(() -> {
            gioBatDau = chonGio.gioBatDau();
            gioKetThuc = chonGio.gioKetThuc();
            capNhatTongTien();
        });
        ganTuyChon();
        ganTuDienKhachQuen();

        // Điền sẵn từ màn khác
        Intent it = getIntent();
        String ngayTruyen = it.getStringExtra(Constants.EXTRA_NGAY);
        gioChoChonBD = it.getStringExtra(Constants.EXTRA_GIO);
        datChu(tilTenKhach, it.getStringExtra(Constants.EXTRA_TEN_KHACH));
        datChu(tilSdtKhach, it.getStringExtra(Constants.EXTRA_SDT_KHACH));

        // Mặc định chọn sẵn ngày hôm nay; nếu hôm nay đã quá 21:00 thì chọn ngày mai
        Calendar now = Calendar.getInstance();
        boolean muon = now.get(Calendar.HOUR_OF_DAY) >= 21;
        ngayDaChon = ngayTruyen != null ? ngayTruyen : muon ? FormatUtils.ngayCachHomNay(1) : FormatUtils.homNay();
        veDanhSachNgay();

        btnXacNhanDat.setOnClickListener(v -> xacNhanDatSan());
        if (suaDonId > 0) {
            findViewById(R.id.khungTuyChon).setVisibility(View.GONE);
            btnXacNhanDat.setText("Lưu thay đổi");
        }

        long sanIdTruyenVao = it.getLongExtra(Constants.EXTRA_SAN_ID, -1);
        DonDatDAO donDatDAO = new DonDatDAO(this);
        ChayNen.chay(this, () -> {
            DuLieu d = new DuLieu();
            d.dsSan = sanDAO.layDangHoatDong();
            if (suaDonId > 0) {
                d.don = donDatDAO.layTheoId(suaDonId);
                // Sân của đơn có thể đang bảo trì (không nằm trong danh sách) -> thêm vào để vẫn sửa được
                if (d.don != null && timViTri(d.dsSan, d.don.getSanId()) < 0) {
                    San s = sanDAO.layTheoId(d.don.getSanId());
                    if (s != null) d.dsSan.add(0, s);
                }
            }
            return d;
        }, d -> {
            dsSan = d.dsSan;
            long sanCanChon = sanIdTruyenVao;
            if (suaDonId > 0) {
                if (d.don == null || !d.don.suaDuoc()) {
                    thongBao(d.don == null ? "Không tìm thấy đơn" : "Đơn đã hoàn thành hoặc đã huỷ, không sửa được");
                    finish();
                    return;
                }
                donSua = d.don;
                sanCanChon = donSua.getSanId();
                ngayDaChon = donSua.getNgayDat();
                gioChoChonBD = donSua.getGioBatDau();
                gioChoChonKT = donSua.getGioKetThuc();
                datChu(tilTenKhach, donSua.getTenKhach());
                datChu(tilSdtKhach, donSua.getSdtKhach());
                datChu(tilGhiChu, donSua.getGhiChu());
                veDanhSachNgay();
            }
            findViewById(R.id.tvKhongCoSan).setVisibility(dsSan.isEmpty() ? View.VISIBLE : View.GONE);
            veDanhSachSan();
            if (!dsSan.isEmpty()) chonSan(Math.max(0, timViTri(dsSan, sanCanChon)));
        });
    }

    private static class DuLieu {
        List<San> dsSan;
        DonDat don;
    }

    private static int timViTri(List<San> ds, long sanId) {
        for (int i = 0; i < ds.size(); i++) if (ds.get(i).getId() == sanId) return i;
        return -1;
    }

    private static void datChu(TextInputLayout til, String chu) {
        if (chu != null && til.getEditText() != null) til.getEditText().setText(chu);
    }

    // ===================== 1. CHỌN SÂN =====================

    private void veDanhSachSan() {
        dsChonSan.removeAllViews();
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
        tvGiaSan.setText(sanDaChon.getLoaiSan() + " · mở " + sanDaChon.getGioMoCua() + "–" + sanDaChon.getGioDongCua());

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
        if (swLapLai.isChecked()) {
            chonThuTheoNgay();
            if (denNgayLap.compareTo(ngayDaChon) < 0) datDenNgay(cachNgay(ngayDaChon, 27));
        }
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

    /** Tải lịch của sân + ngày đang chọn rồi hiện các giờ còn trống. Giờ đang chọn được giữ nếu vẫn trống. */
    private void capNhatLichDaDat() {
        if (sanDaChon == null || ngayDaChon == null) return;
        long sanId = sanDaChon.getId();
        String ngay = ngayDaChon;
        int lan = ++lanTaiLich;
        if (gioChoChonBD != null) {
            chonGio.chonSan(gioChoChonBD, gioChoChonKT);
            gioChoChonBD = gioChoChonKT = null;
        }
        chonGio.dangTai(sanDaChon, ngay);
        ChayNen.chay(this, () -> datSanDAO.layLichDaDat(sanId, ngay), lich -> {
            if (lan == lanTaiLich) chonGio.datLich(lich, donSua == null ? 0 : donSua.getId());
        }, loi -> {
            if (lan == lanTaiLich) chonGio.loiTai(this::capNhatLichDaDat);
            thongBao(loi);
        });
    }

    /** Tổng tiền theo giá sân (giờ vàng tính giá vàng) – máy chủ tính lại y hệt khi lưu. */
    private void capNhatTongTien() {
        if (sanDaChon == null || gioBatDau == null || gioKetThuc == null) {
            tvThoiLuong.setText(sanDaChon == null ? "Tổng tiền" : FormatUtils.tien(sanDaChon.getGiaThue()) + "/giờ");
            tvTongTien.setText("0 đ");
            return;
        }
        int soPhut = FormatUtils.soPhut(gioBatDau, gioKetThuc);
        long tongTien = sanDaChon.tinhTien(ngayDaChon, gioBatDau, gioKetThuc);
        boolean coVang = sanDaChon.phutGioVang(ngayDaChon, gioBatDau, gioKetThuc) > 0;
        tvThoiLuong.setText((swLapLai.isChecked() ? "Mỗi buổi · " : "Tổng tiền · ")
                + FormatUtils.thoiLuong(soPhut) + (coVang ? " · có giờ vàng" : ""));
        tvTongTien.setText(FormatUtils.tien(tongTien));
    }

    // ===================== 4. KHÁCH QUEN =====================

    /** Gõ đủ 10 số của khách đã từng đặt -> tự điền tên + báo "khách quen". */
    private void ganTuDienKhachQuen() {
        EditText edt = tilSdtKhach.getEditText();
        if (edt == null) return;
        edt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                String sdt = s.toString().trim();
                tilSdtKhach.setHelperText(null);
                if (!KiemTra.laSdt(sdt)) return;
                ChayNen.chay(DatSanActivity.this, () -> khachDAO.layTheoSdt(sdt), k -> {
                    if (k == null || !sdt.equals(KiemTra.chu(tilSdtKhach))) return;
                    tilSdtKhach.setHelperText("Khách quen · " + k.soDon + " lần đặt"
                            + (k.soDonHuy > 0 ? " · huỷ " + k.soDonHuy : "")
                            + (k.conNo > 0 ? " · còn nợ " + FormatUtils.tien(k.conNo) : ""));
                    if (KiemTra.chu(tilTenKhach).isEmpty()) datChu(tilTenKhach, k.tenKhach);
                }, loi -> { });
            }
        });
    }

    // ===================== 5. CỌC / GIỮ CHỖ / LẶP LỊCH =====================

    private void ganTuyChon() {
        swGiuCho.setOnCheckedChangeListener((b, giu) -> {
            tilDaThu.setEnabled(!giu && !swLapLai.isChecked());
            if (giu && tilDaThu.getEditText() != null) tilDaThu.getEditText().setText("");
        });

        for (int i = 0; i < TEN_THU.length; i++) {
            Chip c = new Chip(this);
            c.setText(TEN_THU[i]);
            c.setCheckable(true);
            c.setTag(i + 1);
            cgThu.addView(c);
        }
        swLapLai.setOnCheckedChangeListener((b, lap) -> {
            findViewById(R.id.khungLapLai).setVisibility(lap ? View.VISIBLE : View.GONE);
            tilDaThu.setEnabled(!lap && !swGiuCho.isChecked());
            tilDaThu.setHelperText(lap ? "Lịch cố định: thu tiền từng buổi trong chi tiết đơn"
                    : "Để trống nếu khách chưa đưa tiền");
            if (lap) {
                chonThuTheoNgay();
                datDenNgay(cachNgay(ngayDaChon, 27)); // mặc định 4 tuần
            }
            btnXacNhanDat.setText(lap ? "Tạo lịch" : "Đặt sân");
            capNhatTongTien();
        });
        btnDenNgay.setOnClickListener(v -> {
            Calendar cal = UiUtils.ngayDbSangLich(denNgayLap);
            DatePickerDialog dialog = new DatePickerDialog(this,
                    (view, y, m, d) -> datDenNgay(FormatUtils.taoNgayDb(y, m, d)),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            dialog.getDatePicker().setMinDate(UiUtils.ngayDbSangLich(ngayDaChon).getTimeInMillis());
            dialog.getDatePicker().setMaxDate(UiUtils.ngayDbSangLich(cachNgay(ngayDaChon, 365)).getTimeInMillis());
            dialog.show();
        });
    }

    /** Chọn sẵn đúng thứ của ngày đang chọn (bỏ các thứ khác). */
    private void chonThuTheoNgay() {
        int thu = thuCuaNgay(ngayDaChon);
        for (int i = 0; i < cgThu.getChildCount(); i++) {
            Chip c = (Chip) cgThu.getChildAt(i);
            c.setChecked((int) c.getTag() == thu);
        }
    }

    private void datDenNgay(String ngay) {
        denNgayLap = ngay;
        btnDenNgay.setText(FormatUtils.ngayDbSangVn(ngay));
    }

    /** 1 = thứ 2 ... 7 = chủ nhật */
    private static int thuCuaNgay(String ngay) {
        int t = UiUtils.ngayDbSangLich(ngay).get(Calendar.DAY_OF_WEEK); // CN = 1
        return t == Calendar.SUNDAY ? 7 : t - 1;
    }

    private static String cachNgay(String ngay, int soNgay) {
        Calendar c = UiUtils.ngayDbSangLich(ngay);
        c.add(Calendar.DAY_OF_MONTH, soNgay);
        return FormatUtils.taoNgayDb(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
    }

    private List<Integer> thuDaChon() {
        List<Integer> ds = new ArrayList<>();
        for (int i = 0; i < cgThu.getChildCount(); i++) {
            Chip c = (Chip) cgThu.getChildAt(i);
            if (c.isChecked()) ds.add((int) c.getTag());
        }
        return ds;
    }

    private long tienCoc() {
        String s = KiemTra.chu(tilDaThu);
        try {
            return s.isEmpty() || !tilDaThu.isEnabled() ? 0 : Long.parseLong(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ===================== 6. XÁC NHẬN =====================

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
            return "Vui lòng chọn giờ bắt đầu";
        }

        int phutBD = FormatUtils.gioSangPhut(gioBatDau);
        int phutKT = FormatUtils.gioSangPhut(gioKetThuc);
        if (phutKT <= phutBD) {
            return "Giờ kết thúc phải sau giờ bắt đầu";
        }
        if (phutBD < FormatUtils.gioSangPhut(sanDaChon.getGioMoCua())
                || phutKT > FormatUtils.gioSangPhut(sanDaChon.getGioDongCua())) {
            return "Sân này chỉ mở cửa " + sanDaChon.getGioMoCua() + " – " + sanDaChon.getGioDongCua();
        }
        if (phutKT - phutBD < Constants.THOI_LUONG_TOI_THIEU_PHUT) {
            return "Thời lượng đặt tối thiểu là " + Constants.THOI_LUONG_TOI_THIEU_PHUT
                    + " phút";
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
        if (donSua == null && swLapLai.isChecked() && thuDaChon().isEmpty()) {
            return "Chọn ít nhất 1 thứ trong tuần để lặp lịch";
        }
        long coc = tienCoc();
        if (coc < 0 || coc > sanDaChon.tinhTien(ngayDaChon, gioBatDau, gioKetThuc)) {
            KiemTra.baoLoi(tilDaThu, "Tiền cọc không được lớn hơn tổng tiền");
            return "";
        }
        return null;
    }

    private DonDat donTuForm() {
        DonDat don = new DonDat();
        don.setSanId(sanDaChon.getId());
        don.setTenKhach(KiemTra.chu(tilTenKhach));
        don.setSdtKhach(KiemTra.chu(tilSdtKhach));
        don.setGhiChu(KiemTra.chu(tilGhiChu));
        don.setNgayDat(ngayDaChon);
        don.setGioBatDau(gioBatDau);
        don.setGioKetThuc(gioKetThuc);
        return don;
    }

    private void xacNhanDatSan() {
        String loi = kiemTraHopLe();
        if (loi != null) {
            if (!loi.isEmpty()) thongBaoNhe(loi);
            return;
        }
        btnXacNhanDat.setEnabled(false);

        if (donSua == null && swLapLai.isChecked()) {
            // Lịch cố định: hỏi máy chủ trước xem tạo được bao nhiêu buổi, buổi nào trùng
            DonDat don = donTuForm();
            List<Integer> thu = thuDaChon();
            ChayNen.chay(this, () -> datSanDAO.taoLichCoDinh(don, thu, denNgayLap, swGiuCho.isChecked(), true),
                    kq -> {
                        btnXacNhanDat.setEnabled(true);
                        if (kq.soBuoi == 0) {
                            thongBaoNhe(kq.biTrung.isEmpty() ? "Không có buổi nào trong khoảng ngày đã chọn"
                                    : "Tất cả các buổi đều trùng lịch, hãy chọn giờ khác");
                            return;
                        }
                        hoiXacNhan(kq);
                    }, loiMang -> {
                        btnXacNhanDat.setEnabled(true);
                        thongBao(loiMang);
                    });
            return;
        }

        long boQua = donSua == null ? 0 : donSua.getId();
        ChayNen.chay(this, () -> datSanDAO.kiemTraTrungLich(sanDaChon.getId(), ngayDaChon, gioBatDau, gioKetThuc, boQua),
                trung -> {
                    btnXacNhanDat.setEnabled(true);
                    if (trung) {
                        thongBaoNhe("Khung giờ này vừa có người đặt, vui lòng chọn giờ khác");
                        capNhatLichDaDat();
                        return;
                    }
                    hoiXacNhan(null);
                }, loiMang -> {
                    btnXacNhanDat.setEnabled(true);
                    thongBao(loiMang);
                });
    }

    /** Bảng trượt từ đáy tóm tắt đơn trước khi lưu. lich != null: đang tạo lịch cố định (kết quả xem trước). */
    private void hoiXacNhan(LichCoDinh.KetQua lich) {
        String tenKhach = KiemTra.chu(tilTenKhach);
        String sdt = KiemTra.chu(tilSdtKhach);
        long tongTien = lich != null ? lich.tongTien : sanDaChon.tinhTien(ngayDaChon, gioBatDau, gioKetThuc);

        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_xac_nhan_dat_san, null);

        int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(sanDaChon.getLoaiSan()));
        ImageView iv = v.findViewById(R.id.ivLoaiSan);
        iv.setImageResource(UiUtils.iconLoaiSan(sanDaChon.getLoaiSan()));
        iv.setImageTintList(ColorStateList.valueOf(mau));
        iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        ((TextView) v.findViewById(R.id.tvTenSan)).setText(sanDaChon.getTenSan());
        ((TextView) v.findViewById(R.id.tvLoaiGia)).setText(sanDaChon.getLoaiSan() + " · "
                + FormatUtils.tien(sanDaChon.getGiaThue()) + "/giờ"
                + (sanDaChon.coGioVang() ? " · vàng " + FormatUtils.tien(sanDaChon.getGiaGioVang()) : ""));
        String gio = gioBatDau + " – " + gioKetThuc + " (" + FormatUtils.thoiLuong(FormatUtils.soPhut(gioBatDau, gioKetThuc)) + ")";
        dongThongTin(v.findViewById(R.id.dongKhach), R.drawable.ic_person, "Khách", tenKhach + "\n" + sdt);

        TextView tvTieuDe = v.findViewById(R.id.tvTieuDeSheet);
        MaterialButton btnXacNhan = v.findViewById(R.id.btnXacNhan);
        View dongTT = v.findViewById(R.id.dongThanhToan);
        if (lich != null) {
            tvTieuDe.setText("Xác nhận lịch cố định");
            ((TextView) v.findViewById(R.id.tvPhuDeSheet)).setText("Mỗi buổi là 1 đơn riêng, thu tiền từng buổi");
            dongThongTin(v.findViewById(R.id.dongNgay), R.drawable.ic_repeat, "Lịch",
                    "Mỗi " + LichCoDinh.tenCacThu(thuDaChon()) + "\n" + FormatUtils.ngayDbSangVn(ngayDaChon)
                            + " → " + FormatUtils.ngayDbSangVn(denNgayLap));
            dongThongTin(v.findViewById(R.id.dongGio), R.drawable.ic_clock, "Giờ", gio);
            StringBuilder buoi = new StringBuilder(lich.soBuoi + " buổi");
            if (!lich.biTrung.isEmpty()) {
                buoi.append("\nBỏ qua ").append(lich.biTrung.size()).append(" buổi trùng:");
                for (int i = 0; i < lich.biTrung.size() && i < 4; i++) {
                    buoi.append(i == 0 ? " " : ", ").append(FormatUtils.ngayDbSangVn(lich.biTrung.get(i)).substring(0, 5));
                }
                if (lich.biTrung.size() > 4) buoi.append("…");
            }
            dongThongTin(dongTT, R.drawable.ic_receipt, "Số buổi", buoi.toString());
            ((TextView) v.findViewById(R.id.tvNhanTongTien)).setText("Tổng " + lich.soBuoi + " buổi");
            btnXacNhan.setText("Tạo " + lich.soBuoi + " buổi");
        } else {
            dongThongTin(v.findViewById(R.id.dongNgay), R.drawable.ic_calendar, "Ngày", tvNgay.getText().toString());
            dongThongTin(v.findViewById(R.id.dongGio), R.drawable.ic_clock, "Giờ", gio);
            if (donSua != null) {
                tvTieuDe.setText("Lưu thay đổi đơn #" + donSua.getId());
                ((TextView) v.findViewById(R.id.tvPhuDeSheet)).setText("Tổng tiền được tính lại theo sân và giờ mới");
                long conLai = tongTien - donSua.getDaThu();
                dongThongTin(dongTT, R.drawable.ic_money, "Đã thu",
                        FormatUtils.tien(donSua.getDaThu()) + (conLai > 0 ? "\nCòn lại " + FormatUtils.tien(conLai) : ""));
                btnXacNhan.setText("Lưu thay đổi");
            } else {
                long coc = tienCoc();
                dongThongTin(dongTT, R.drawable.ic_money, "Thanh toán",
                        swGiuCho.isChecked() ? "Giữ chỗ – chờ khách chốt"
                                : coc > 0 ? "Đã cọc " + FormatUtils.tien(coc) + "\nCòn lại " + FormatUtils.tien(tongTien - coc)
                                : "Chưa thu tiền");
            }
        }
        ((TextView) v.findViewById(R.id.tvTongTien)).setText(FormatUtils.tien(tongTien));

        v.findViewById(R.id.btnXemLai).setOnClickListener(x -> sheet.dismiss());
        btnXacNhan.setOnClickListener(x -> {
            sheet.dismiss();
            if (lich != null) luuLichCoDinh();
            else if (donSua != null) luuSuaDon();
            else luuDonDatSan();
        });
        sheet.setContentView(v);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    private static void dongThongTin(View dong, int icon, String nhan, String giaTri) {
        ((ImageView) dong.findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) dong.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) dong.findViewById(R.id.tvGiaTri)).setText(giaTri);
    }

    private void luuDonDatSan() {
        DonDat don = donTuForm();
        boolean giuCho = swGiuCho.isChecked();
        long coc = tienCoc();
        btnXacNhanDat.setEnabled(false);
        ChayNen.chay(this, () -> datSanDAO.taoDon(don, giuCho, coc), moi -> {
            thongBao(giuCho ? "Đã giữ chỗ cho khách" : "Đặt sân thành công!");
            // ===== TÍCH HỢP: sang Phân hệ 3 xem đơn vừa tạo =====
            Intent i = new Intent(this, ChiTietDonActivity.class);
            i.putExtra(Constants.EXTRA_DON_ID, moi.getId());
            startActivity(i);
            finish();
        }, loi -> {
            btnXacNhanDat.setEnabled(true);
            thongBao(loi);
            capNhatLichDaDat();
        });
    }

    private void luuSuaDon() {
        DonDat don = donTuForm();
        long id = donSua.getId();
        btnXacNhanDat.setEnabled(false);
        ChayNen.chay(this, () -> datSanDAO.suaDon(id, don), moi -> {
            thongBao("Đã lưu thay đổi đơn #" + id);
            setResult(RESULT_OK);
            finish();
        }, loi -> {
            btnXacNhanDat.setEnabled(true);
            thongBao(loi);
            capNhatLichDaDat();
        });
    }

    private void luuLichCoDinh() {
        DonDat don = donTuForm();
        List<Integer> thu = thuDaChon();
        String den = denNgayLap;
        boolean giuCho = swGiuCho.isChecked();
        btnXacNhanDat.setEnabled(false);
        ChayNen.chay(this, () -> datSanDAO.taoLichCoDinh(don, thu, den, giuCho, false), kq -> {
            thongBao("Đã tạo lịch cố định " + kq.soBuoi + " buổi"
                    + (kq.biTrung.isEmpty() ? "" : ", bỏ qua " + kq.biTrung.size() + " buổi trùng"));
            finish();
        }, loi -> {
            btnXacNhanDat.setEnabled(true);
            thongBao(loi);
        });
    }
}
