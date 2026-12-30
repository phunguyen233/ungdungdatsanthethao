package com.example.datsanthethao.ui.khachhang.datsan;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.Insets;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.KhachHangDAO;
import com.example.datsanthethao.model.CoSo;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Khách hàng – trang 1 cơ sở, đặt nhanh: chọn ngày → mỗi sân hiện các giờ bắt đầu còn trống (đủ ít nhất 60 phút)
 * → bấm giờ → chọn thời lượng (kèm giá) → xác nhận. Muốn chọn khung giờ tuỳ ý thì bấm "Chi tiết" (màn lưới giờ).
 */
public class KhachCoSoActivity extends BaseActivity {

    public static final String EXTRA_CO_SO_ID = "extra_co_so_id";
    private static final int[] THOI_LUONG = {60, 90, 120, 180};

    private KhachHangDAO dao;
    private long coSoId;
    private CoSo coSo;
    private List<San> dsSan = new ArrayList<>();
    private String ngay = FormatUtils.homNay();
    private LinearLayout dsNgay, dsSanGio;
    private TextView tvNgay;
    private View vungTren;
    private int dauTren = -1, lanTai;

    @Override
    protected boolean coThanhTieuDe() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kh_co_so);
        iconThanhTrangThaiToi(false);
        dao = new KhachHangDAO(this);
        coSoId = getIntent().getLongExtra(EXTRA_CO_SO_ID, -1);
        vungTren = findViewById(R.id.vungTren);
        dsNgay = findViewById(R.id.dsNgay);
        dsSanGio = findViewById(R.id.dsSanGio);
        tvNgay = findViewById(R.id.tvNgay);
        findViewById(R.id.btnQuayLai).setOnClickListener(v -> finish());
        UiUtils.ganNenThanhTrangThai(findViewById(R.id.cuon), findViewById(R.id.nenThanhTrangThai), vungTren, this);
        KhungXuong.themThe(dsSanGio, 2);
        veNgay();
        ChayNen.chay(this, () -> {
            CoSo cs = null;
            for (CoSo c : dao.layCoSo()) if (c.getId() == coSoId) cs = c;
            return new Object[]{cs, cs == null ? null : dao.timSan(null, 0, coSoId, 0, 0)};
        }, kq -> {
            if (kq[0] == null) {
                thongBao("Cơ sở này hiện không nhận đặt");
                finish();
                return;
            }
            coSo = (CoSo) kq[0];
            @SuppressWarnings("unchecked")
            List<San> ds = (List<San>) kq[1];
            dsSan = ds;
            veThongTin();
            taiGioTrong();
        }, loi -> {
            thongBao(loi);
            finish();
        });
    }

    @Override
    protected void apDungInset(View goc, Insets he) {
        goc.setPadding(he.left, 0, he.right, he.bottom);
        if (dauTren < 0) dauTren = vungTren.getPaddingTop();
        vungTren.setPadding(vungTren.getPaddingLeft(), dauTren + he.top, vungTren.getPaddingRight(), vungTren.getPaddingBottom());
    }

    private void veThongTin() {
        ((TextView) findViewById(R.id.tvTen)).setText(coSo.getTen());
        ((TextView) findViewById(R.id.tvDiaChi)).setText(coSo.getDiaChi().isEmpty() ? "Chưa có địa chỉ" : coSo.getDiaChi());
        Set<String> loai = new LinkedHashSet<>();
        for (San s : dsSan) loai.add(s.getLoaiSan());
        ((TextView) findViewById(R.id.tvTomTat)).setText(dsSan.size() + " sân · " + String.join(", ", loai)
                + (coSo.getGiaTu() > 0 ? " · từ " + FormatUtils.tien(coSo.getGiaTu()) + "/giờ" : ""));
        if (!loai.isEmpty()) {
            String chinh = loai.iterator().next();
            ((ImageView) findViewById(R.id.ivBia)).setImageResource(UiUtils.iconLoaiSan(chinh));
        }
        TextView tvMoTa = findViewById(R.id.tvMoTa);
        tvMoTa.setVisibility(DatSanKhach.co(coSo.getMoTa()) ? View.VISIBLE : View.GONE);
        tvMoTa.setText(coSo.getMoTa());

        MaterialButton btnGoi = findViewById(R.id.btnGoi);
        btnGoi.setEnabled(DatSanKhach.co(coSo.getSdt()));
        btnGoi.setOnClickListener(v -> mo(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + coSo.getSdt()))));
        MaterialButton btnChiDuong = findViewById(R.id.btnChiDuong);
        btnChiDuong.setEnabled(DatSanKhach.co(coSo.getDiaChi()));
        btnChiDuong.setOnClickListener(v -> mo(new Intent(Intent.ACTION_VIEW,
                Uri.parse("geo:0,0?q=" + Uri.encode(coSo.getTen() + ", " + coSo.getDiaChi())))));
    }

    private void mo(Intent i) {
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            thongBaoNhe("Máy chưa có ứng dụng phù hợp");
        }
    }

    private void veNgay() {
        DatSanKhach.veDaiNgay(this, dsNgay, ngay, n -> {
            ngay = n;
            veNgay();
            taiGioTrong();
        });
        tvNgay.setText(DatSanKhach.nhanNgay(ngay));
    }

    // ===== Giờ trống từng sân =====

    private void taiGioTrong() {
        if (dsSan.isEmpty()) {
            dsSanGio.removeAllViews();
            TextView tv = new TextView(this);
            tv.setText("Cơ sở chưa có sân nhận đặt");
            dsSanGio.addView(tv);
            return;
        }
        String n = ngay;
        int lan = ++lanTai;
        List<San> ds = new ArrayList<>(dsSan);
        ChayNen.chay(this, () -> {
            List<List<DonDat>> lich = new ArrayList<>();
            for (San s : ds) lich.add(dao.layLichDaDat(s.getId(), n));
            return lich;
        }, lich -> {
            if (lan != lanTai) return;
            dsSanGio.removeAllViews();
            for (int i = 0; i < ds.size(); i++) veSan(ds.get(i), lich.get(i));
        }, this::thongBao);
    }

    private int phutHienTai() {
        if (!ngay.equals(FormatUtils.homNay())) return -1;
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }

    private static boolean trong(List<DonDat> lich, int bd, int kt) {
        for (DonDat d : lich) {
            if (bd < FormatUtils.gioSangPhut(d.getGioKetThuc()) && kt > FormatUtils.gioSangPhut(d.getGioBatDau())) return false;
        }
        return true;
    }

    private void veSan(San s, List<DonDat> lich) {
        View v = LayoutInflater.from(this).inflate(R.layout.item_san_gio_trong, dsSanGio, false);
        int mau = UiUtils.mau(this, UiUtils.mauLoaiSan(s.getLoaiSan()));
        ImageView iv = v.findViewById(R.id.ivLoai);
        iv.setImageResource(UiUtils.iconLoaiSan(s.getLoaiSan()));
        iv.setImageTintList(ColorStateList.valueOf(mau));
        iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        ((TextView) v.findViewById(R.id.tvTenSan)).setText(s.getTenSan());
        ((TextView) v.findViewById(R.id.tvLoaiGia)).setText(s.getLoaiSan() + " · " + FormatUtils.tien(s.getGiaThue()) + "/giờ"
                + (s.coGioVang() ? " · giờ vàng " + FormatUtils.tien(s.getGiaGioVang()) : ""));
        v.findViewById(R.id.tvXemLuoi).setOnClickListener(x -> {
            Intent i = new Intent(this, KhachDatSanActivity.class);
            i.putExtra(Constants.EXTRA_SAN_ID, s.getId());
            startActivity(i);
        });

        ChipGroup nhom = v.findViewById(R.id.nhomGio);
        int mo = FormatUtils.gioSangPhut(s.getGioMoCua());
        int dong = FormatUtils.gioSangPhut(s.getGioDongCua());
        int bayGio = phutHienTai();
        int dem = 0;
        for (int bd = mo; bd + Constants.THOI_LUONG_TOI_THIEU_PHUT <= dong; bd += Constants.BUOC_PHUT) {
            if (bd <= bayGio || !trong(lich, bd, bd + Constants.THOI_LUONG_TOI_THIEU_PHUT)) continue;
            final int batDau = bd;
            Chip c = new Chip(this);
            c.setText(FormatUtils.phutSangGio(bd));
            c.setEnsureMinTouchTargetSize(false);
            boolean vang = s.phutGioVang(ngay, FormatUtils.phutSangGio(bd),
                    FormatUtils.phutSangGio(bd + Constants.THOI_LUONG_TOI_THIEU_PHUT)) > 0;
            c.setChipBackgroundColor(ColorStateList.valueOf(UiUtils.mauNhat(UiUtils.mau(this, vang ? R.color.cam : R.color.xanh_chinh))));
            c.setTextColor(UiUtils.mau(this, vang ? R.color.cam : R.color.xanh_dam));
            c.setChipStrokeWidth(0);
            c.setOnClickListener(x -> chonThoiLuong(s, lich, batDau, dong));
            nhom.addView(c);
            dem++;
        }
        ((TextView) v.findViewById(R.id.tvTrangThaiGio)).setText(dem == 0 ? "Hết giờ trống trong ngày này. Thử ngày khác nhé."
                : dem + " giờ còn trống · vuốt ngang để xem thêm" + (s.coGioVang() ? " · cam = giờ vàng" : ""));
        dsSanGio.addView(v);
    }

    /** Bước 2: chọn chơi bao lâu, hiện giá từng lựa chọn. */
    private void chonThoiLuong(San s, List<DonDat> lich, int bd, int dong) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        int le = UiUtils.dp(this, 20);
        v.setPadding(le, le, le, le);
        TextView tieuDe = new TextView(this);
        tieuDe.setText(s.getTenSan() + " · từ " + FormatUtils.phutSangGio(bd));
        tieuDe.setTextSize(18);
        tieuDe.setTypeface(null, android.graphics.Typeface.BOLD);
        tieuDe.setTextColor(UiUtils.mau(this, R.color.chu_chinh));
        v.addView(tieuDe);
        TextView phu = new TextView(this);
        phu.setText(DatSanKhach.nhanNgay(ngay) + " · Bạn muốn chơi bao lâu?");
        phu.setTextColor(UiUtils.mau(this, R.color.chu_phu));
        phu.setPadding(0, UiUtils.dp(this, 2), 0, UiUtils.dp(this, 12));
        v.addView(phu);
        for (int tl : THOI_LUONG) {
            int kt = bd + tl;
            if (kt > dong || !trong(lich, bd, kt)) continue;
            String gioBd = FormatUtils.phutSangGio(bd), gioKt = FormatUtils.phutSangGio(kt);
            MaterialButton b = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setAllCaps(false);
            b.setText(FormatUtils.thoiLuong(tl) + "  ·  " + gioBd + " – " + gioKt + "  ·  " + FormatUtils.tien(s.tinhTien(ngay, gioBd, gioKt)));
            b.setOnClickListener(x -> {
                sheet.dismiss();
                DatSanKhach.hoiXacNhan(this, s, ngay, gioBd, gioKt, "", this::taiGioTrong);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = UiUtils.dp(this, 6);
            v.addView(b, lp);
        }
        sheet.setContentView(v);
        sheet.show();
    }
}
