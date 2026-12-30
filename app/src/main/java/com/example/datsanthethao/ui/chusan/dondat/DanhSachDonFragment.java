package com.example.datsanthethao.ui.chusan.dondat;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.ui.chung.adapter.DonDatAdapter;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/**
 * NGƯỜI 3 – TAB ĐƠN ĐẶT (tìm kiếm, lọc theo trạng thái / ngày).
 * Bấm 1 đơn -> ChiTietDonActivity (truyền Constants.EXTRA_DON_ID).
 */
public class DanhSachDonFragment extends BaseFragment {

    private EditText edtTimKiem;
    private ChipGroup nhomTrangThai;
    private Chip chipTatCa, chipHomNay, chipSapToi, chipChonNgay;
    private RecyclerView rvDonDat;
    private TextView tvDemDon;
    private View khungTrong;
    private DonDatDAO donDatDAO;
    /** Đánh số lần tải: gõ tìm kiếm / đổi lọc liên tục thì chỉ hiện kết quả của lần cuối. */
    private int lanTai = 0;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout keoLamMoi;

    private String trangThaiLoc = null; // null = tất cả
    private String ngayLoc = null;      // yyyy-MM-dd, null = tất cả
    private boolean chiSapToi = false;  // true = chỉ đơn từ hôm nay trở đi

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_danh_sach_don, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        donDatDAO = new DonDatDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        tvDemDon = v.findViewById(R.id.tvDemDon);
        nhomTrangThai = v.findViewById(R.id.nhomTrangThai);
        rvDonDat = v.findViewById(R.id.rvDonDat);
        khungTrong = v.findViewById(R.id.khungTrong);
        chipTatCa = v.findViewById(R.id.chipTatCa);
        chipHomNay = v.findViewById(R.id.chipHomNay);
        chipSapToi = v.findViewById(R.id.chipSapToi);
        chipChonNgay = v.findViewById(R.id.chipChonNgay);
        rvDonDat.setLayoutManager(new LinearLayoutManager(requireContext()));
        keoLamMoi = v.findViewById(R.id.lamMoiDon);
        ganKeoLamMoi(keoLamMoi);

        edtTimKiem = OTimKiem.gan(v.findViewById(R.id.oTimKiem), "Tìm tên khách, SĐT, tên sân", this::taiDanhSach);

        caiDatChipTrangThai();
        caiDatLocNgay();
        capNhatGiaoDienLoc();

        ExtendedFloatingActionButton fab = v.findViewById(R.id.fabDatSan);
        fab.setOnClickListener(x -> startActivity(new Intent(requireContext(), DatSanActivity.class)));
        rvDonDat.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView r, int dx, int dy) {
                if (dy > 6 && fab.isExtended()) fab.shrink();
                else if (dy < -6 && !fab.isExtended()) fab.extend();
            }
        });
    }

    /**
     * Đặt sẵn bộ lọc từ màn khác (Dashboard). Gọi được cả khi tab chưa tạo giao diện.
     * @param trangThai Constants.DON_*, null = tất cả
     * @param chiHomNay true = chỉ đơn hôm nay
     */
    public void datBoLoc(String trangThai, boolean chiHomNay) {
        trangThaiLoc = trangThai;
        ngayLoc = chiHomNay ? FormatUtils.homNay() : null;
        chiSapToi = false;
        if (rvDonDat != null) {
            edtTimKiem.setText("");
            chonChipTrangThai();
            capNhatGiaoDienLoc();
        }
    }

    /** Chip: "Tất cả" + 4 trạng thái đơn. Chip lưu mã trạng thái trong tag. */
    private void caiDatChipTrangThai() {
        themChipTrangThai("Tất cả", null);
        for (String ma : Constants.TRANG_THAI_DON) themChipTrangThai(Constants.tenTrangThaiDon(ma), ma);
        chonChipTrangThai();
    }

    private void themChipTrangThai(String chu, String ma) {
        Chip chip = new Chip(requireContext());
        chip.setText(chu);
        chip.setTag(ma);
        chip.setCheckable(true);
        chip.setOnClickListener(x -> {
            trangThaiLoc = ma;
            taiDanhSach();
        });
        nhomTrangThai.addView(chip);
    }

    private void chonChipTrangThai() {
        for (int i = 0; i < nhomTrangThai.getChildCount(); i++) {
            Chip c = (Chip) nhomTrangThai.getChildAt(i);
            Object ma = c.getTag();
            c.setChecked(ma == null ? trangThaiLoc == null : ma.equals(trangThaiLoc));
        }
    }

    /** 4 chip lọc ngày: "Mọi ngày / Hôm nay / Sắp tới / Chọn ngày". */
    private void caiDatLocNgay() {
        chipTatCa.setOnClickListener(x -> datLocNgay(null, false));
        chipHomNay.setOnClickListener(x -> datLocNgay(FormatUtils.homNay(), false));
        chipSapToi.setOnClickListener(x -> datLocNgay(null, true));
        chipChonNgay.setOnClickListener(x -> {
            Calendar c = ngayLoc != null ? UiUtils.ngayDbSangLich(ngayLoc) : Calendar.getInstance();
            DatePickerDialog d = new DatePickerDialog(requireContext(),
                    (picker, nam, thang, ngay) -> datLocNgay(FormatUtils.taoNgayDb(nam, thang, ngay), false),
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            d.setOnCancelListener(dl -> capNhatGiaoDienLoc()); // huỷ chọn: trả lại trạng thái chip cũ
            d.show();
        });
        chipChonNgay.setOnCloseIconClickListener(x -> datLocNgay(null, false));
    }

    private void datLocNgay(String ngay, boolean sapToi) {
        ngayLoc = ngay;
        chiSapToi = sapToi;
        capNhatGiaoDienLoc();
    }

    /** Đồng bộ chip đang chọn với bộ lọc hiện tại rồi tải lại danh sách. */
    private void capNhatGiaoDienLoc() {
        boolean homNay = FormatUtils.homNay().equals(ngayLoc);
        boolean ngayKhac = ngayLoc != null && !homNay;
        chipTatCa.setChecked(ngayLoc == null && !chiSapToi);
        chipHomNay.setChecked(homNay);
        chipSapToi.setChecked(chiSapToi);
        chipChonNgay.setChecked(ngayKhac);
        chipChonNgay.setText(ngayKhac ? FormatUtils.ngayDbSangVn(ngayLoc) : "Chọn ngày");
        chipChonNgay.setCloseIconVisible(ngayKhac);
        taiDanhSach();
    }

    @Override
    protected void lamMoi() {
        taiDanhSach(); // quay lại từ Chi tiết đơn thì trạng thái mới được cập nhật
    }

    private void taiDanhSach() {
        if (rvDonDat == null) return;
        String tuKhoa = edtTimKiem.getText().toString();
        String trangThai = trangThaiLoc, ngay = ngayLoc;
        int lan = ++lanTai;
        if (rvDonDat.getAdapter() == null) { // lần đầu: hiện khung xương trong lúc chờ máy chủ
            rvDonDat.setAdapter(KhungXuong.adapter(5));
            khungTrong.setVisibility(View.GONE);
        }
        ChayNen.chay(this, () -> new Object[]{donDatDAO.timKiem(tuKhoa, trangThai, ngay), donDatDAO.demDonChoXacNhan()},
                kq -> {
                    if (lan != lanTai) return; // đã có lần tải mới hơn
                    keoLamMoi.setRefreshing(false);
                    @SuppressWarnings("unchecked")
                    List<DonDat> ds = (List<DonDat>) kq[0];
                    hienDanhSach(ds, (int) kq[1], tuKhoa);
                }, loi -> loiTai(keoLamMoi, loi));
    }

    private void hienDanhSach(List<DonDat> ds, int soChoXacNhan, String tuKhoa) {
        if (chiSapToi) {
            String homNay = FormatUtils.homNay();
            List<DonDat> sapToi = new ArrayList<>();
            for (DonDat d : ds) {
                if (d.getNgayDat().compareTo(homNay) >= 0) sapToi.add(d);
            }
            // đơn sắp tới: gần nhất lên đầu
            Collections.sort(sapToi, (a, b) -> {
                int ss = a.getNgayDat().compareTo(b.getNgayDat());
                return ss != 0 ? ss : a.getGioBatDau().compareTo(b.getGioBatDau());
            });
            ds = sapToi;
        }

        KhungXuong.ganDuLieu(rvDonDat, new DonDatAdapter(requireContext(), ds, don -> {
            Intent i = new Intent(requireContext(), ChiTietDonActivity.class);
            i.putExtra(Constants.EXTRA_DON_ID, don.getId());
            startActivity(i);
        }));

        tvDemDon.setText(ds.size() + " đơn · " + soChoXacNhan + " đơn đang chờ xác nhận");
        boolean coLoc = !tuKhoa.trim().isEmpty() || trangThaiLoc != null || ngayLoc != null || chiSapToi;
        OTimKiem.hienTrong(khungTrong, ds.isEmpty(), coLoc ? R.drawable.ic_search : R.drawable.ic_receipt,
                coLoc ? "Không có đơn phù hợp" : "Chưa có đơn đặt nào",
                coLoc ? "Thử bỏ bớt bộ lọc hoặc đổi từ khoá" : "Bấm \"Đặt sân\" để tạo đơn đầu tiên");
    }
}
