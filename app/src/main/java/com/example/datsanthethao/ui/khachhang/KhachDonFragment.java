package com.example.datsanthethao.ui.khachhang;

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
import com.example.datsanthethao.ui.dondat.DonDatAdapter;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/** Khách hàng – Đơn của tôi: lọc theo trạng thái, xem chi tiết, huỷ đơn (trước giờ chơi). */
public class KhachDonFragment extends BaseFragment {

    private KhachHangDAO dao;
    private TextView tvDemDon;
    private ChipGroup nhomTrangThai;
    private RecyclerView rvDon;
    private View khungTrong;
    private SwipeRefreshLayout keoLamMoi;
    private String locTrangThai; // null = tất cả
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
        nhomTrangThai = v.findViewById(R.id.nhomTrangThai);
        rvDon = v.findViewById(R.id.rvDon);
        khungTrong = v.findViewById(R.id.khungTrong);
        rvDon.setLayoutManager(new LinearLayoutManager(requireContext()));
        keoLamMoi = v.findViewById(R.id.lamMoiDon);
        ganKeoLamMoi(keoLamMoi);
        themChip("Tất cả", null);
        for (String ma : Constants.TRANG_THAI_DON) themChip(Constants.tenTrangThaiDon(ma), ma);
    }

    private void themChip(String chu, String ma) {
        Chip c = new Chip(requireContext());
        c.setText(chu);
        c.setCheckable(true);
        c.setCheckedIconVisible(false);
        c.setChecked(ma == null);
        c.setOnClickListener(x -> {
            locTrangThai = ma;
            hienDanhSach();
        });
        nhomTrangThai.addView(c);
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
        int choXacNhan = 0;
        for (DonDat d : tatCa) {
            if (Constants.DON_CHO_XAC_NHAN.equals(d.getTrangThai())) choXacNhan++;
            if (locTrangThai == null || locTrangThai.equals(d.getTrangThai())) ds.add(d);
        }
        tvDemDon.setText(tatCa.size() + " đơn" + (choXacNhan > 0 ? " · " + choXacNhan + " đang chờ chủ sân xác nhận" : ""));
        KhungXuong.ganDuLieu(rvDon, new DonDatAdapter(requireContext(), ds, this::moChiTiet).cheDoKhach());
        OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_receipt,
                tatCa.isEmpty() ? "Bạn chưa đặt sân nào" : "Không có đơn ở trạng thái này",
                tatCa.isEmpty() ? "Vào Trang chủ để tìm sân và đặt lịch" : "Chọn trạng thái khác để xem");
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
                + (d.getDaThu() > 0 ? " · đã trả " + FormatUtils.tien(d.getDaThu()) : ""));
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
        if (huyDuoc) {
            MaterialButton huy = new MaterialButton(requireContext());
            huy.setText("Huỷ đơn");
            huy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(UiUtils.mau(requireContext(), R.color.mau_do)));
            huy.setOnClickListener(x -> {
                sheet.dismiss();
                HopThoaiLyDo.hoi(requireContext(), "Huỷ đơn #" + d.getId(),
                        "Khung giờ sẽ được mở lại cho người khác. Chỉ huỷ được trước giờ chơi.",
                        "Lý do (không bắt buộc)", "Huỷ đơn", false,
                        lyDo -> ChayNen.chay(this, () -> dao.huyDon(d.getId(), lyDo), kq -> {
                            thongBao("Đã huỷ đơn #" + d.getId());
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

    private static void dong(LayoutInflater inf, LinearLayout cha, int icon, String nhan, String giaTri) {
        View d = inf.inflate(R.layout.item_dong_thong_tin, cha, false);
        ((ImageView) d.findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) d.findViewById(R.id.tvNhan)).setText(nhan);
        ((TextView) d.findViewById(R.id.tvGiaTri)).setText(giaTri == null ? "" : giaTri);
        cha.addView(d);
    }
}
