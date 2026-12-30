package com.example.datsanthethao.ui.khachhang.datsan;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.KhachHangDAO;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.ui.khachhang.thanhtoan.ThanhToanActivity;
import com.example.datsanthethao.ui.khachhang.trangchu.KhachMainActivity;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.Calendar;
import java.util.function.Consumer;

/** Phần dùng chung của luồng đặt sân phía khách: dải chọn ngày, bảng xác nhận, gửi yêu cầu. */
public final class DatSanKhach {

    static final int SO_NGAY_HIEN = 14;

    private DatSanKhach() {
    }

    /** Dải ngày: 14 ngày tới + ô "Khác" mở lịch. */
    public static void veDaiNgay(BaseActivity a, LinearLayout ds, String ngayChon, Consumer<String> khiChon) {
        ds.removeAllViews();
        LayoutInflater inf = a.getLayoutInflater();
        Calendar c = Calendar.getInstance();
        boolean trongDai = false;
        for (int i = 0; i < SO_NGAY_HIEN; i++) {
            String ngayDb = FormatUtils.taoNgayDb(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            View o = inf.inflate(R.layout.item_ngay, ds, false);
            ((TextView) o.findViewById(R.id.tvThu)).setText(i == 0 ? "Hôm nay" : UiUtils.thuNgan(c));
            ((TextView) o.findViewById(R.id.tvSoNgay)).setText(String.valueOf(c.get(Calendar.DAY_OF_MONTH)));
            ((TextView) o.findViewById(R.id.tvThang)).setText("Th" + (c.get(Calendar.MONTH) + 1));
            boolean chon = ngayDb.equals(ngayChon);
            trongDai |= chon;
            danhDau(a, o, chon);
            o.setOnClickListener(v -> khiChon.accept(ngayDb));
            ds.addView(o);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        View khac = inf.inflate(R.layout.item_ngay, ds, false);
        ((TextView) khac.findViewById(R.id.tvThu)).setText("Khác");
        Calendar n = UiUtils.ngayDbSangLich(ngayChon);
        ((TextView) khac.findViewById(R.id.tvSoNgay)).setText(trongDai ? "📅" : String.valueOf(n.get(Calendar.DAY_OF_MONTH)));
        ((TextView) khac.findViewById(R.id.tvThang)).setText(trongDai ? "Lịch" : "Th" + (n.get(Calendar.MONTH) + 1));
        danhDau(a, khac, !trongDai);
        khac.setOnClickListener(v -> {
            Calendar cal = UiUtils.ngayDbSangLich(ngayChon);
            DatePickerDialog d = new DatePickerDialog(a, (view, y, m, day) -> khiChon.accept(FormatUtils.taoNgayDb(y, m, day)),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            d.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            d.show();
        });
        ds.addView(khac);
    }

    private static void danhDau(BaseActivity a, View o, boolean chon) {
        o.setSelected(chon);
        int chu = UiUtils.mau(a, chon ? R.color.white : R.color.chu_chinh);
        int phu = chon ? 0xCCFFFFFF : UiUtils.mau(a, R.color.chu_phu);
        ((TextView) o.findViewById(R.id.tvSoNgay)).setTextColor(chu);
        ((TextView) o.findViewById(R.id.tvThu)).setTextColor(phu);
        ((TextView) o.findViewById(R.id.tvThang)).setTextColor(phu);
    }

    /** Thời gian giữ chỗ chờ cọc (giống máy chủ). */
    public static final int GIU_CHO_PHUT = 15;

    public static String nhanNgay(String ngay) {
        return UiUtils.thu(UiUtils.ngayDbSangLich(ngay)) + ", " + FormatUtils.ngayDbSangVn(ngay);
    }

    /** Bảng trượt tóm tắt → gửi yêu cầu đặt sân → mở "Đơn của tôi". khiLoi: tải lại lịch sau lỗi (trùng giờ…). */
    public static void hoiXacNhan(BaseActivity a, San san, String ngay, String bd, String kt, String ghiChu,
                           Runnable khiLoi) {
        BottomSheetDialog sheet = new BottomSheetDialog(a);
        View v = a.getLayoutInflater().inflate(R.layout.sheet_xac_nhan_dat_san, null);
        int mau = UiUtils.mau(a, UiUtils.mauLoaiSan(san.getLoaiSan()));
        ImageView iv = v.findViewById(R.id.ivLoaiSan);
        iv.setImageResource(UiUtils.iconLoaiSan(san.getLoaiSan()));
        iv.setImageTintList(ColorStateList.valueOf(mau));
        iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        long tong = san.tinhTien(ngay, bd, kt);
        long coc = san.tinhCoc(tong);
        boolean chuyenKhoan = san.isNhanChuyenKhoan() && coc > 0;
        ((TextView) v.findViewById(R.id.tvTieuDeSheet)).setText(chuyenKhoan ? "Đặt sân & thanh toán" : "Gửi yêu cầu đặt sân");
        ((TextView) v.findViewById(R.id.tvPhuDeSheet)).setText(chuyenKhoan
                ? "Chuyển khoản trong " + GIU_CHO_PHUT + " phút để giữ sân. Tiền về là sân được xác nhận ngay."
                : "Chủ sân sẽ xác nhận đơn của bạn. Thanh toán tại sân.");
        ((TextView) v.findViewById(R.id.tvTenSan)).setText(san.getTenSan());
        ((TextView) v.findViewById(R.id.tvLoaiGia)).setText(san.getLoaiSan() + " · " + san.getTenCoSo());
        dong(v.findViewById(R.id.dongNgay), R.drawable.ic_calendar, "Ngày", nhanNgay(ngay));
        dong(v.findViewById(R.id.dongGio), R.drawable.ic_clock, "Giờ",
                bd + " – " + kt + " (" + FormatUtils.thoiLuong(FormatUtils.soPhut(bd, kt)) + ")");
        String dc = co(san.getDiaChi()) ? san.getDiaChi() : co(san.getDiaChiCoSo()) ? san.getDiaChiCoSo() : "—";
        dong(v.findViewById(R.id.dongKhach), R.drawable.ic_location, "Địa chỉ", dc);
        dong(v.findViewById(R.id.dongThanhToan), R.drawable.ic_notes, "Ghi chú", co(ghiChu) ? ghiChu : "Không có");
        ((TextView) v.findViewById(R.id.tvTongTien)).setText(FormatUtils.tien(tong));
        MaterialButton ok = v.findViewById(R.id.btnXacNhan);
        ok.setText(chuyenKhoan ? "Đặt & chuyển khoản" : "Gửi yêu cầu");
        // Cọc (mặc định) hay trả đủ; cơ sở đặt cọc 100% thì chỉ có trả đủ
        boolean[] traHet = {chuyenKhoan && coc >= tong};
        if (chuyenKhoan) {
            v.findViewById(R.id.khungChonTra).setVisibility(View.VISIBLE);
            MaterialButtonToggleGroup nhom = v.findViewById(R.id.nhomTra);
            MaterialButton btnCoc = v.findViewById(R.id.btnTraCoc);
            MaterialButton btnHet = v.findViewById(R.id.btnTraHet);
            TextView ghiChu_ = v.findViewById(R.id.tvGhiChuTra);
            // MaterialButtonToggleGroup ép nút con về 1 dòng: bật lại 2 dòng để thấy số tiền
            for (MaterialButton b : new MaterialButton[]{btnCoc, btnHet}) {
                b.setSingleLine(false);
                b.setMaxLines(2);
                b.setEllipsize(null);
            }
            btnCoc.setText("Cọc " + san.getPhanTramCoc() + "%\n" + FormatUtils.tien(coc));
            btnHet.setText("Trả đủ\n" + FormatUtils.tien(tong));
            if (coc >= tong) btnCoc.setVisibility(View.GONE);
            Runnable ve = () -> ghiChu_.setText(traHet[0]
                    ? "Chuyển " + FormatUtils.tien(tong) + " ngay, tới sân chỉ việc chơi."
                    : "Chuyển cọc " + FormatUtils.tien(coc) + " ngay; còn " + FormatUtils.tien(tong - coc)
                    + " trả tại sân hoặc chuyển khoản sau. Huỷ trước giờ chơi từ 24 giờ được hoàn cọc về ví.");
            nhom.check(traHet[0] ? R.id.btnTraHet : R.id.btnTraCoc);
            ve.run();
            nhom.addOnButtonCheckedListener((g, id, chon) -> {
                if (!chon) return;
                traHet[0] = id == R.id.btnTraHet;
                ve.run();
            });
        }
        v.findViewById(R.id.btnXemLai).setOnClickListener(x -> sheet.dismiss());
        ok.setOnClickListener(x -> {
            sheet.dismiss();
            KhachHangDAO dao = new KhachHangDAO(a);
            ChayNen.chay(a, () -> dao.datSan(san.getId(), ngay, bd, kt, ghiChu, traHet[0]), don -> {
                // Có khoản cần chuyển: mở ngay màn QR thanh toán
                if (don.thanhToanDangCho() != null) {
                    Intent tt = new Intent(a, ThanhToanActivity.class);
                    tt.putExtra(ThanhToanActivity.EXTRA_DON_ID, don.getId());
                    a.startActivity(tt);
                    a.finish();
                    return;
                }
                a.thongBao("Đã gửi yêu cầu đặt sân #" + don.getId() + ". Chờ chủ sân xác nhận.");
                Intent i = new Intent(a, KhachMainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                i.putExtra(Constants.EXTRA_TAB, R.id.nav_kh_don);
                a.startActivity(i);
                a.finish();
            }, loi -> {
                a.thongBao(loi);
                if (khiLoi != null) khiLoi.run();
            });
        });
        sheet.setContentView(v);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    private static void dong(View dong, int icon, String nhan, String giaTri) {
        ((ImageView) dong.findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) dong.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) dong.findViewById(R.id.tvGiaTri)).setText(giaTri);
    }

    public static boolean co(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
