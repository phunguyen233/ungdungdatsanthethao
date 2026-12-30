package com.example.datsanthethao.common;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.example.datsanthethao.R;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Chọn khung giờ 2 bước: chơi bao lâu -> chạm 1 giờ bắt đầu.
 * Chỉ hiện các giờ bắt đầu còn trống đủ thời lượng, mỗi lần 1 buổi (Sáng / Chiều / Tối). Dùng chung cho khách và chủ sân.
 */
public class ChonKhungGio extends LinearLayout {

    private static final int SO_COT = 4;
    /** Thời lượng hay dùng; dài hơn thì chọn ở ô "Khác". */
    private static final int[] HAY_DUNG = {60, 90, 120};
    private static final String[] BUOI = {"Sáng", "Chiều", "Tối"};

    private final LinearLayout hangThoiLuong, hangBuoi, dsGio;
    private final TextView tvKetQua;
    private Runnable khiDoi = () -> { };

    private San san;
    private String ngay;
    private List<int[]> lichBan; // {phút bắt đầu, phút kết thúc} đã có người đặt; null = chưa tải xong
    private int thoiLuong = Constants.THOI_LUONG_TOI_THIEU_PHUT;
    private int buoi = 0;        // buổi đang xem
    private int batDau = -1;     // giữ lại khi đổi ngày / sân, bỏ nếu giờ đó không còn trống

    public ChonKhungGio(Context c, @Nullable AttributeSet a) {
        super(c, a);
        setOrientation(VERTICAL);
        addView(nhan("Chơi bao lâu?"));
        hangThoiLuong = new LinearLayout(c);
        addView(hangThoiLuong);
        addView(nhan("Bắt đầu lúc mấy giờ?"));
        hangBuoi = new LinearLayout(c);
        addView(hangBuoi);
        dsGio = new LinearLayout(c);
        dsGio.setOrientation(VERTICAL);
        addView(dsGio);
        tvKetQua = new TextView(c);
        tvKetQua.setBackgroundResource(R.drawable.bg_bo_goc_12);
        tvKetQua.setBackgroundTintList(android.content.res.ColorStateList.valueOf(UiUtils.mau(c, R.color.xam_nhat)));
        tvKetQua.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_clock, 0, 0, 0);
        tvKetQua.setCompoundDrawablePadding(dp(8));
        tvKetQua.setGravity(Gravity.CENTER_VERTICAL);
        tvKetQua.setPadding(dp(12), dp(12), dp(12), dp(12));
        tvKetQua.setTextColor(UiUtils.mau(c, R.color.chu_chinh));
        LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        addView(tvKetQua, lp);
    }

    // ===== Dùng từ màn hình =====

    /** Gọi mỗi khi khung giờ đang chọn thay đổi. */
    public void datKhiDoi(Runnable r) {
        khiDoi = r;
    }

    /** Bắt đầu tải lịch của sân + ngày: tạm chưa chọn được giờ. */
    public void dangTai(San s, String ngayDb) {
        san = s;
        ngay = ngayDb;
        lichBan = null;
        int ca = caNgay();
        if (ca >= Constants.THOI_LUONG_TOI_THIEU_PHUT && thoiLuong > ca) thoiLuong = Constants.THOI_LUONG_TOI_THIEU_PHUT;
        ve();
        thongTin("Đang tải giờ trống…", null);
    }

    /** Không tải được lịch: chạm để thử lại. */
    public void loiTai(Runnable thuLai) {
        thongTin("Chưa tải được giờ trống. Chạm để thử lại.", v -> thuLai.run());
    }

    /** Lịch đã đặt của sân + ngày; boQuaDonId: đơn đang sửa không tự chặn chính nó. */
    public void datLich(List<DonDat> lich, long boQuaDonId) {
        lichBan = new ArrayList<>();
        for (DonDat d : lich) {
            if (boQuaDonId > 0 && d.getId() == boQuaDonId) continue;
            lichBan.add(new int[]{FormatUtils.gioSangPhut(d.getGioBatDau()), FormatUtils.gioSangPhut(d.getGioKetThuc())});
        }
        ve();
    }

    /** Chọn sẵn khung giờ (sửa đơn, Lịch tổng). gioKt null = giữ thời lượng hiện tại. */
    public void chonSan(String gioBd, @Nullable String gioKt) {
        batDau = FormatUtils.gioSangPhut(gioBd);
        buoi = buoiCua(batDau);
        if (gioKt != null) {
            int tl = FormatUtils.gioSangPhut(gioKt) - batDau;
            if (tl >= Constants.THOI_LUONG_TOI_THIEU_PHUT) thoiLuong = tl;
        }
    }

    public void boChon() {
        batDau = -1;
        ve();
    }

    /** "HH:mm" hoặc null khi chưa chọn được. */
    @Nullable
    public String gioBatDau() {
        return daChon() ? FormatUtils.phutSangGio(batDau) : null;
    }

    @Nullable
    public String gioKetThuc() {
        return daChon() ? FormatUtils.phutSangGio(batDau + thoiLuong) : null;
    }

    // ===== Tính giờ trống =====

    /**
     * Các giờ bắt đầu (phút từ 0h, cách nhau 30 phút) mà cả khoảng [bd, bd + thoiLuong) nằm trong giờ mở cửa,
     * sau thời điểm hiện tại và không chồng khoảng nào trong lichBan.
     */
    public static List<Integer> gioTrong(int mo, int dong, int thoiLuong, int phutHienTai, List<int[]> lichBan) {
        List<Integer> kq = new ArrayList<>();
        for (int bd = mo; bd + thoiLuong <= dong; bd += Constants.BUOC_PHUT) {
            if (bd <= phutHienTai) continue;
            boolean trong = true;
            for (int[] b : lichBan) {
                if (bd < b[1] && bd + thoiLuong > b[0]) {
                    trong = false;
                    break;
                }
            }
            if (trong) kq.add(bd);
        }
        return kq;
    }

    private int caNgay() {
        return FormatUtils.gioSangPhut(san.getGioDongCua()) - FormatUtils.gioSangPhut(san.getGioMoCua());
    }

    private int phutHienTai() {
        if (!FormatUtils.homNay().equals(ngay)) return -1;
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }

    private boolean daChon() {
        return lichBan != null && batDau >= 0;
    }

    // ===== Vẽ =====

    private void ve() {
        if (san == null) return;
        veThoiLuong();
        hangBuoi.removeAllViews();
        dsGio.removeAllViews();
        if (lichBan == null) {
            khiDoi.run();
            return;
        }
        List<Integer> ds = gioTrong(FormatUtils.gioSangPhut(san.getGioMoCua()), FormatUtils.gioSangPhut(san.getGioDongCua()),
                thoiLuong, phutHienTai(), lichBan);
        if (!ds.contains(batDau)) batDau = -1;
        if (ds.isEmpty()) {
            thongTin("Không còn giờ trống đủ " + FormatUtils.thoiLuong(thoiLuong) + ". Thử chơi ngắn hơn hoặc chọn ngày khác.", null);
            khiDoi.run();
            return;
        }
        List<List<Integer>> theoBuoi = new ArrayList<>();
        for (int i = 0; i < BUOI.length; i++) theoBuoi.add(new ArrayList<>());
        for (int bd : ds) theoBuoi.get(buoiCua(bd)).add(bd);
        if (theoBuoi.get(buoi).isEmpty()) buoi = buoiCua(batDau >= 0 ? batDau : ds.get(0)); // buổi đang xem hết giờ
        for (int i = 0; i < BUOI.length; i++) {
            final int b = i;
            TextView o = o(BUOI[i], i == buoi, v -> {
                buoi = b;
                ve();
            });
            if (theoBuoi.get(i).isEmpty()) {
                o.setEnabled(false);
                o.setTextColor(UiUtils.mau(getContext(), R.color.chu_mo));
                o.setContentDescription(BUOI[i] + ", hết giờ trống");
            }
            hangBuoi.addView(o, lpO());
        }
        String chuThich = veGio(theoBuoi.get(buoi)) ? "\nChấm cam = giờ vàng" : "";
        thongTin((batDau < 0 ? "Chạm giờ bạn muốn bắt đầu"
                : gioBatDau() + " – " + gioKetThuc() + " · " + FormatUtils.thoiLuong(thoiLuong)) + chuThich, null);
        khiDoi.run();
    }

    private static int buoiCua(int phut) {
        return phut < 12 * 60 ? 0 : phut < 18 * 60 ? 1 : 2;
    }

    private void veThoiLuong() {
        hangThoiLuong.removeAllViews();
        boolean hayDung = false;
        for (int tl : HAY_DUNG) {
            boolean chon = tl == thoiLuong;
            hayDung |= chon;
            hangThoiLuong.addView(o(ngan(tl), chon, v -> doiThoiLuong(tl)), lpO());
        }
        TextView khac = o(hayDung ? "Khác" : ngan(thoiLuong), !hayDung, v -> hoiThoiLuongKhac());
        khac.setContentDescription("Thời lượng khác");
        hangThoiLuong.addView(khac, lpO());
    }

    private void doiThoiLuong(int tl) {
        thoiLuong = tl;
        if (lichBan == null) veThoiLuong();
        else ve();
    }

    private void hoiThoiLuongKhac() {
        List<Integer> ds = new ArrayList<>();
        for (int tl = HAY_DUNG[HAY_DUNG.length - 1] + Constants.BUOC_PHUT; tl <= caNgay(); tl += Constants.BUOC_PHUT) ds.add(tl);
        if (ds.isEmpty()) return;
        String[] chu = new String[ds.size()];
        for (int i = 0; i < chu.length; i++) chu[i] = FormatUtils.thoiLuong(ds.get(i));
        new MaterialAlertDialogBuilder(getContext())
                .setTitle("Chơi bao lâu?")
                .setSingleChoiceItems(chu, ds.indexOf(thoiLuong), (d, i) -> {
                    d.dismiss();
                    doiThoiLuong(ds.get(i));
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    /** Vẽ các giờ bắt đầu của buổi đang xem. @return có giờ vàng */
    private boolean veGio(List<Integer> ds) {
        boolean coVang = false;
        LinearLayout hang = null;
        int dem = 0;
        for (int bd : ds) {
            if (dem % SO_COT == 0) {
                hang = new LinearLayout(getContext());
                dsGio.addView(hang);
            }
            String gio = FormatUtils.phutSangGio(bd);
            TextView o = o(gio, bd == batDau, v -> {
                batDau = bd;
                ve();
            });
            boolean vang = san.phutGioVang(ngay, gio, FormatUtils.phutSangGio(bd + Constants.BUOC_PHUT)) > 0;
            coVang |= vang;
            o.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, vang ? R.drawable.cham_gio_vang : 0);
            if (vang) o.setPadding(0, 0, 0, dp(5)); // chấm không dính viền ô
            o.setContentDescription("Bắt đầu " + gio + (vang ? ", giờ vàng" : ""));
            hang.addView(o, lpO());
            dem++;
        }
        for (; dem % SO_COT != 0; dem++) hang.addView(new View(getContext()), lpO()); // giữ các cột bằng nhau
        return coVang;
    }

    private void thongTin(String chu, @Nullable OnClickListener khiCham) {
        tvKetQua.setText(chu);
        tvKetQua.setOnClickListener(khiCham);
        tvKetQua.setClickable(khiCham != null);
    }

    private TextView nhan(String chu) {
        TextView tv = new TextView(getContext());
        tv.setText(chu);
        tv.setTextSize(14);
        tv.setTypeface(ResourcesCompat.getFont(getContext(), R.font.be_vietnam_pro_bold));
        tv.setTextColor(UiUtils.mau(getContext(), R.color.chu_chinh));
        tv.setPadding(dp(3), dp(6), 0, dp(4));
        return tv;
    }

    private TextView o(String chu, boolean chon, OnClickListener khiCham) {
        TextView o = new TextView(getContext());
        o.setText(chu);
        o.setGravity(Gravity.CENTER);
        o.setTextSize(14);
        o.setMaxLines(1);
        o.setBackgroundResource(R.drawable.bg_slot);
        o.setSelected(chon);
        o.setTextColor(UiUtils.mau(getContext(), chon ? R.color.white : R.color.chu_chinh));
        o.setTypeface(ResourcesCompat.getFont(getContext(), chon ? R.font.be_vietnam_pro_bold : R.font.be_vietnam_pro_regular));
        o.setOnClickListener(khiCham);
        return o;
    }

    private LayoutParams lpO() {
        LayoutParams lp = new LayoutParams(0, dp(44), 1);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        return lp;
    }

    /** 90 -> "1 giờ 30" (gọn cho vừa ô). */
    private static String ngan(int phut) {
        return phut / 60 + " giờ" + (phut % 60 == 0 ? "" : " " + phut % 60);
    }

    private int dp(int x) {
        return UiUtils.dp(getContext(), x);
    }
}
