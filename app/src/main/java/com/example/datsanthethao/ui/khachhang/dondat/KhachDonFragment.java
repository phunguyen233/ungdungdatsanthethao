package com.example.datsanthethao.ui.khachhang.dondat;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.HopThoaiLyDo;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.KhachHangDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.ui.chung.adapter.DonDatAdapter;
import com.example.datsanthethao.ui.khachhang.thanhtoan.ThanhToanActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** Khách hàng – Đơn của tôi: lọc theo trạng thái, xem chi tiết, huỷ đơn (trước giờ chơi). */
public class KhachDonFragment extends BaseFragment {

    private KhachHangDAO dao;
    private TextView tvDemDon;
    private com.google.android.material.button.MaterialButtonToggleGroup nhomTab;
    private RecyclerView rvDon;
    private View khungTrong;
    private SwipeRefreshLayout keoLamMoi;
    private boolean xemSapToi = true;
    private List<DonDat> tatCa = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_kh_don, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        dao = new KhachHangDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        tvDemDon = v.findViewById(R.id.tvDemDon);
        nhomTab = v.findViewById(R.id.nhomTab);
        nhomTab.check(R.id.btnSapToi);
        nhomTab.addOnButtonCheckedListener((g, id, chon) -> {
            if (!chon) return;
            xemSapToi = id == R.id.btnSapToi;
            hienDanhSach();
        });
        rvDon = v.findViewById(R.id.rvDon);
        khungTrong = v.findViewById(R.id.khungTrong);
        rvDon.setLayoutManager(new LinearLayoutManager(requireContext()));
        keoLamMoi = v.findViewById(R.id.lamMoiDon);
        ganKeoLamMoi(keoLamMoi);
    }

    /** Đơn còn hiệu lực và chưa chơi xong. */
    private static boolean sapToi(DonDat d) {
        boolean conHieuLuc = Constants.DON_CHO_XAC_NHAN.equals(d.getTrangThai()) || Constants.DON_DA_XAC_NHAN.equals(d.getTrangThai());
        if (!conHieuLuc) return false;
        String homNay = FormatUtils.homNay();
        int cmp = d.getNgayDat().compareTo(homNay);
        if (cmp != 0) return cmp > 0;
        java.util.Calendar c = java.util.Calendar.getInstance();
        return FormatUtils.gioSangPhut(d.getGioKetThuc()) > c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE);
    }

    /** Mỗi lần mở lại tab (vd vừa đặt sân xong) thì về "Sắp tới". */
    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden && nhomTab != null) nhomTab.check(R.id.btnSapToi);
        super.onHiddenChanged(hidden);
    }

    @Override
    protected void lamMoi() {
        if (rvDon.getAdapter() == null) {
            rvDon.setAdapter(KhungXuong.adapter(4));
            khungTrong.setVisibility(View.GONE);
        }
        ChayNen.chay(this, dao::donCuaToi, ds -> {
            keoLamMoi.setRefreshing(false);
            tatCa = ds;
            hienDanhSach();
        }, loi -> loiTai(keoLamMoi, loi));
    }

    private void hienDanhSach() {
        List<DonDat> ds = new ArrayList<>();
        int soSapToi = 0, choXacNhan = 0;
        for (DonDat d : tatCa) {
            boolean st = sapToi(d);
            if (st) soSapToi++;
            if (st && Constants.DON_CHO_XAC_NHAN.equals(d.getTrangThai())) choXacNhan++;
            if (st == xemSapToi) ds.add(d);
        }
        // Sắp tới: gần nhất lên đầu; đã qua: mới nhất lên đầu
        java.util.Comparator<DonDat> theoGio = (a, b) -> (a.getNgayDat() + a.getGioBatDau()).compareTo(b.getNgayDat() + b.getGioBatDau());
        ds.sort(xemSapToi ? theoGio : theoGio.reversed());
        tvDemDon.setText(soSapToi == 0 ? "Chưa có lịch chơi sắp tới"
                : soSapToi + " lịch sắp tới" + (choXacNhan > 0 ? " · " + choXacNhan + " đang chờ xác nhận" : ""));
        KhungXuong.ganDuLieu(rvDon, new Adapter(ds));
        OTimKiem.hienTrong(khungTrong, ds.isEmpty(), xemSapToi ? R.drawable.ic_calendar : R.drawable.ic_receipt,
                xemSapToi ? "Chưa có lịch sắp tới" : "Chưa có đơn nào",
                xemSapToi ? "Vào Trang chủ chọn cơ sở và đặt giờ trống nhé" : "Đơn đã chơi xong hoặc đã huỷ sẽ hiện ở đây");
    }

    /** Thẻ đơn: ô ngày to (xanh nếu sắp tới) + giờ, sân, cơ sở, tiền, trạng thái. */
    private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<DonDat> ds;

        Adapter(List<DonDat> ds) {
            this.ds = ds;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new RecyclerView.ViewHolder(LayoutInflater.from(p.getContext()).inflate(R.layout.item_don_kh, p, false)) { };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int i) {
            DonDat d = ds.get(i);
            View v = h.itemView;
            java.util.Calendar c = UiUtils.ngayDbSangLich(d.getNgayDat());
            boolean st = sapToi(d);
            int nen = UiUtils.mau(requireContext(), st ? R.color.xanh_chinh : R.color.xam_nhat);
            int chu = UiUtils.mau(requireContext(), st ? R.color.white : R.color.chu_phu);
            v.findViewById(R.id.oNgay).setBackgroundTintList(android.content.res.ColorStateList.valueOf(nen));
            TextView tvThu = v.findViewById(R.id.tvThu), tvSo = v.findViewById(R.id.tvSoNgay), tvThang = v.findViewById(R.id.tvThang);
            tvThu.setText(d.getNgayDat().equals(FormatUtils.homNay()) ? "Hôm nay" : UiUtils.thuNgan(c));
            tvSo.setText(String.valueOf(c.get(java.util.Calendar.DAY_OF_MONTH)));
            tvThang.setText("Th" + (c.get(java.util.Calendar.MONTH) + 1));
            for (TextView t : new TextView[]{tvThu, tvSo, tvThang}) t.setTextColor(chu);
            ((TextView) v.findViewById(R.id.tvGio)).setText(d.getGioBatDau() + " – " + d.getGioKetThuc());
            TextView tvSan = v.findViewById(R.id.tvSan);
            tvSan.setText(d.getTenSan() + " · " + d.getLoaiSan());
            tvSan.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0);
            ((TextView) v.findViewById(R.id.tvCoSo)).setText(d.getTenCoSo());
            TextView tvTien = v.findViewById(R.id.tvTien);
            boolean conHieuLuc = Constants.DON_CHO_XAC_NHAN.equals(d.getTrangThai()) || Constants.DON_DA_XAC_NHAN.equals(d.getTrangThai());
            if (conHieuLuc && d.chuaCoc() && d.thanhToanDangCho() != null) {
                tvTien.setText("Chờ cọc " + FormatUtils.tien(d.getTienCoc() - d.getDaThu()) + " · bấm để chuyển khoản");
                tvTien.setTextColor(UiUtils.mau(requireContext(), R.color.cam));
            } else if (d.daHuyHoacTuChoi()) {
                tvTien.setText(d.getTienHoan() > 0 ? (d.isDaHoan() ? "Đã hoàn " : "Đã hoàn về ví ") + FormatUtils.tien(d.getTienHoan())
                        : d.tienQuaApp() > 0 ? "Không hoàn cọc " + FormatUtils.tien(d.tienQuaApp()) : FormatUtils.tien(d.getTongTien()));
                tvTien.setTextColor(UiUtils.mau(requireContext(), R.color.chu_phu));
            } else {
                tvTien.setText(d.getDaThu() > 0 && d.getDaThu() < d.getTongTien()
                        ? "Đã trả " + FormatUtils.tien(d.getDaThu()) + " / " + FormatUtils.tien(d.getTongTien())
                        : FormatUtils.tien(d.getTongTien()) + (d.getDaThu() >= d.getTongTien() && d.getTongTien() > 0 ? " · đã trả đủ" : ""));
                tvTien.setTextColor(UiUtils.mau(requireContext(), R.color.xanh_chinh));
            }
            DonDatAdapter.ganNhanTrangThai(v.findViewById(R.id.tvTrangThai), d.getTrangThai());
            boolean huy = Constants.DON_DA_HUY.equals(d.getTrangThai()) || Constants.DON_TU_CHOI.equals(d.getTrangThai());
            v.setAlpha(huy ? 0.6f : 1f);
            v.setOnClickListener(x -> moChiTiet(d));
        }

        @Override
        public int getItemCount() {
            return ds.size();
        }
    }

    /** Bảng trượt chi tiết đơn + nút huỷ / gọi cơ sở. */
    private void moChiTiet(DonDat d) {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        LinearLayout v = new LinearLayout(requireContext());
        v.setOrientation(LinearLayout.VERTICAL);
        int le = UiUtils.dp(requireContext(), 20);
        v.setPadding(le, le, le, le);
        LayoutInflater inf = getLayoutInflater();

        TextView tieuDe = new TextView(requireContext());
        tieuDe.setText("Đơn #" + d.getId());
        tieuDe.setTextSize(20);
        tieuDe.setTextColor(UiUtils.mau(requireContext(), R.color.chu_chinh));
        tieuDe.setTypeface(tieuDe.getTypeface(), android.graphics.Typeface.BOLD);
        v.addView(tieuDe);
        TextView nhan = new TextView(requireContext());
        DonDatAdapter.ganNhanTrangThai(nhan, d.getTrangThai());
        LinearLayout.LayoutParams lpNhan = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lpNhan.setMargins(0, UiUtils.dp(requireContext(), 6), 0, UiUtils.dp(requireContext(), 6));
        int pd = UiUtils.dp(requireContext(), 10);
        nhan.setPadding(pd, pd / 3, pd, pd / 3);
        v.addView(nhan, lpNhan);

        dong(inf, v, R.drawable.ic_san, "Sân", d.getTenSan() + " · " + d.getLoaiSan());
        dong(inf, v, R.drawable.ic_home, "Cơ sở", d.getTenCoSo()
                + (d.getDiaChiCoSo() == null || d.getDiaChiCoSo().isEmpty() ? "" : "\n" + d.getDiaChiCoSo()));
        dong(inf, v, R.drawable.ic_calendar, "Thời gian", DonDatAdapter.nhanNgay(d.getNgayDat())
                + "\n" + d.getGioBatDau() + " – " + d.getGioKetThuc());
        dong(inf, v, R.drawable.ic_money, "Tổng tiền", FormatUtils.tien(d.getTongTien())
                + (d.daHuyHoacTuChoi() ? (d.tienQuaApp() > 0 ? " · không hoàn " + FormatUtils.tien(d.tienQuaApp()) : "")
                : d.getDaThu() > 0 ? " · đã trả " + FormatUtils.tien(d.getDaThu()) : ""));
        if (d.getTienCoc() > 0 || !d.getThanhToan().isEmpty()) {
            StringBuilder tt = new StringBuilder();
            if (d.getTienCoc() > 0) tt.append("Cọc ").append(FormatUtils.tien(d.getTienCoc()));
            if (d.conPhaiTra() > 0 && d.getDaThu() > 0 && !d.daHuyHoacTuChoi()) {
                tt.append(tt.length() > 0 ? " · " : "").append("còn ").append(FormatUtils.tien(d.conPhaiTra()));
            }
            for (com.example.datsanthethao.model.ThanhToan t : d.getThanhToan()) {
                tt.append('\n').append(t.tenLoai()).append(' ').append(FormatUtils.tien(t.getSoTien()))
                        .append(" (").append(t.getMa()).append("): ").append(t.tenTrangThai().toLowerCase());
            }
            dong(inf, v, R.drawable.ic_receipt, "Thanh toán", tt.toString().trim());
        }
        if (d.getTienHoan() > 0) {
            dong(inf, v, R.drawable.ic_info, "Hoàn tiền", FormatUtils.tien(d.getTienHoan())
                    + (d.isDaHoan() ? " · Booking Sport đã chuyển khoản" : " · đã vào Ví của tôi"));
        }
        if (d.getGhiChu() != null && !d.getGhiChu().trim().isEmpty()) dong(inf, v, R.drawable.ic_notes, "Ghi chú", d.getGhiChu());
        if (d.getLyDo() != null && !d.getLyDo().isEmpty()) {
            dong(inf, v, R.drawable.ic_info, Constants.DON_TU_CHOI.equals(d.getTrangThai()) ? "Lý do từ chối" : "Lý do huỷ", d.getLyDo());
        }

        LinearLayout hang = new LinearLayout(requireContext());
        hang.setOrientation(LinearLayout.HORIZONTAL);
        hang.setPadding(0, UiUtils.dp(requireContext(), 12), 0, 0);
        boolean coSdt = d.getSdtCoSo() != null && !d.getSdtCoSo().isEmpty();
        if (coSdt) {
            MaterialButton goi = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            goi.setText("Gọi cơ sở");
            goi.setOnClickListener(x -> {
                try {
                    startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + d.getSdtCoSo())));
                } catch (ActivityNotFoundException e) {
                    thongBao("Máy không hỗ trợ gọi điện");
                }
            });
            hang.addView(goi, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        boolean huyDuoc = Constants.DON_CHO_XAC_NHAN.equals(d.getTrangThai()) || Constants.DON_DA_XAC_NHAN.equals(d.getTrangThai());
        // Nút chuyển khoản: tiếp tục khoản đang chờ / đặt cọc / trả phần còn lại
        if (huyDuoc && d.coNhanChuyenKhoan() && d.conPhaiTra() > 0) {
            com.example.datsanthethao.model.ThanhToan cho = d.thanhToanDangCho();
            String loai = d.chuaCoc() ? com.example.datsanthethao.model.ThanhToan.LOAI_COC
                    : com.example.datsanthethao.model.ThanhToan.LOAI_CON_LAI;
            long soTien = cho != null ? cho.conPhaiChuyen() : d.chuaCoc() ? d.getTienCoc() - d.getDaThu() : d.conPhaiTra();
            MaterialButton tra = new MaterialButton(requireContext());
            tra.setText((cho != null ? "Tiếp tục thanh toán" : d.chuaCoc() ? "Đặt cọc" : "Chuyển khoản phần còn lại")
                    + " · " + FormatUtils.tien(soTien));
            tra.setOnClickListener(x -> {
                sheet.dismiss();
                if (cho != null) {
                    moThanhToan(d.getId(), cho.getId());
                    return;
                }
                ChayNen.chay(this, () -> dao.taoThanhToan(d.getId(), loai), moi -> {
                    com.example.datsanthethao.model.ThanhToan t = moi.thanhToanDangCho();
                    moThanhToan(moi.getId(), t == null ? 0 : t.getId());
                }, this::thongBao);
            });
            LinearLayout.LayoutParams lpTra = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lpTra.topMargin = UiUtils.dp(requireContext(), 12);
            v.addView(tra, lpTra);
        }
        if (huyDuoc) {
            MaterialButton huy = new MaterialButton(requireContext());
            huy.setText("Huỷ đơn");
            huy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(UiUtils.mau(requireContext(), R.color.mau_do)));
            huy.setOnClickListener(x -> {
                sheet.dismiss();
                HopThoaiLyDo.hoi(requireContext(), "Huỷ đơn #" + d.getId(),
                        "Khung giờ sẽ được mở lại cho người khác. Chỉ huỷ được trước giờ chơi." + canhBaoHoan(d),
                        "Lý do (không bắt buộc)", "Huỷ đơn", false,
                        lyDo -> ChayNen.chay(this, () -> dao.huyDon(d.getId(), lyDo), kq -> {
                            thongBao("Đã huỷ đơn #" + d.getId() + (kq.getTienHoan() > d.getTienHoan()
                                    ? ". Đã hoàn " + FormatUtils.tien(kq.getTienHoan() - d.getTienHoan()) + " về Ví của tôi" : ""));
                            lamMoi();
                        }, this::thongBao));
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (coSdt) lp.setMarginStart(UiUtils.dp(requireContext(), 10));
            hang.addView(huy, lp);
        }
        if (hang.getChildCount() > 0) v.addView(hang);
        sheet.setContentView(v);
        sheet.show();
    }

    private void moThanhToan(long donId, long thanhToanId) {
        Intent i = new Intent(requireContext(), ThanhToanActivity.class);
        i.putExtra(ThanhToanActivity.EXTRA_DON_ID, donId);
        i.putExtra(ThanhToanActivity.EXTRA_THANH_TOAN_ID, thanhToanId);
        startActivity(i);
    }

    /** Quy định hoàn tiền khi khách huỷ: trước giờ chơi từ 24 giờ hoàn hết, sát giờ hơn mất phần cọc. */
    private static String canhBaoHoan(DonDat d) {
        if (d.getDaThu() <= 0) return "";
        java.util.Calendar bd = UiUtils.ngayDbSangLich(d.getNgayDat());
        String[] g = d.getGioBatDau().split(":");
        bd.set(java.util.Calendar.HOUR_OF_DAY, Integer.parseInt(g[0]));
        bd.set(java.util.Calendar.MINUTE, Integer.parseInt(g[1]));
        boolean som = bd.getTimeInMillis() - System.currentTimeMillis() >= 24 * 3600_000L;
        long hoan = som ? d.getDaThu() : Math.max(0, d.getDaThu() - d.getTienCoc());
        return "\n\nBạn đã trả " + FormatUtils.tien(d.getDaThu()) + ". "
                + (som ? "Huỷ trước giờ chơi từ 24 giờ: được hoàn " + FormatUtils.tien(hoan) + " về Ví của tôi."
                : "Huỷ sát giờ (dưới 24 giờ): mất cọc" + (hoan > 0 ? ", được hoàn " + FormatUtils.tien(hoan) + " về Ví của tôi." : "."));
    }

    private static void dong(LayoutInflater inf, LinearLayout cha, int icon, String nhan, String giaTri) {
        View d = inf.inflate(R.layout.item_dong_thong_tin, cha, false);
        ((ImageView) d.findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) d.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) d.findViewById(R.id.tvGiaTri)).setText(giaTri == null ? "" : giaTri);
        cha.addView(d);
    }
}
