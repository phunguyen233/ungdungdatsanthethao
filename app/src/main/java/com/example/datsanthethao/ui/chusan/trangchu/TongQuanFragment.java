package com.example.datsanthethao.ui.chusan.trangchu;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.data.SanDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.model.TaiKhoan;
import com.example.datsanthethao.ui.chusan.dondat.ChiTietDonActivity;
import com.example.datsanthethao.ui.chusan.dondat.DatSanActivity;
import com.example.datsanthethao.ui.chusan.dondat.ThongKeActivity;
import com.example.datsanthethao.ui.chusan.san.ChiTietSanActivity;
import com.example.datsanthethao.ui.chusan.san.ThemSuaSanActivity;

import java.util.Calendar;
import java.util.List;

/**
 * TAB TỔNG QUAN (Dashboard): lời chào, doanh thu hôm nay/tháng, 3 số liệu nhanh,
 * thao tác nhanh, lịch hôm nay, danh sách sân cuộn ngang.
 */
public class TongQuanFragment extends BaseFragment {

    private androidx.core.widget.NestedScrollView cuon;
    private View nenThanhTrangThai, vungTren;

    /** Số lịch hôm nay hiển thị tối đa trên Dashboard. */
    private static final int SO_LICH_TOI_DA = 5;

    private TextView tvAvatar, tvLoiChao, tvTenNguoiDung, tvNgayHomNay, tvDoanhThuHomNay,
            tvDoanhThuThang, tvSoSan, tvDonHomNay, tvDonChoXacNhan, tvHuyHieu;
    private LinearLayout dsLichHomNay, dsSanNgang;
    private View khungLichTrong;
    private SanDAO sanDAO;
    private DonDatDAO donDatDAO;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout keoLamMoi;
    /** Đã có số liệu lần nào chưa (chưa thì hiện khung xương). */
    private boolean daCoDuLieu = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tong_quan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        sanDAO = new SanDAO(requireContext());
        donDatDAO = new DonDatDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        cuon = v.findViewById(R.id.cuonTongQuan);
        keoLamMoi = v.findViewById(R.id.lamMoiTongQuan);
        ganKeoLamMoi(keoLamMoi);
        // vòng xoay hiện dưới thanh trạng thái, không bị che
        keoLamMoi.setProgressViewOffset(false, UiUtils.dp(requireContext(), 24), UiUtils.dp(requireContext(), 96));
        nenThanhTrangThai = v.findViewById(R.id.nenThanhTrangThai);
        vungTren = v.findViewById(R.id.vungTren);
        UiUtils.ganNenThanhTrangThai(cuon, nenThanhTrangThai, vungTren, requireActivity());

        tvAvatar = v.findViewById(R.id.tvAvatar);
        tvLoiChao = v.findViewById(R.id.tvLoiChao);
        tvTenNguoiDung = v.findViewById(R.id.tvTenNguoiDung);
        tvNgayHomNay = v.findViewById(R.id.tvNgayHomNay);
        tvDoanhThuHomNay = v.findViewById(R.id.tvDoanhThuHomNay);
        tvDoanhThuThang = v.findViewById(R.id.tvDoanhThuThang);
        tvSoSan = v.findViewById(R.id.tvSoSan);
        tvDonHomNay = v.findViewById(R.id.tvDonHomNay);
        tvDonChoXacNhan = v.findViewById(R.id.tvDonChoXacNhan);
        tvHuyHieu = v.findViewById(R.id.tvHuyHieu);
        dsLichHomNay = v.findViewById(R.id.dsLichHomNay);
        dsSanNgang = v.findViewById(R.id.dsSanNgang);
        khungLichTrong = v.findViewById(R.id.khungLichTrong);

        tvNgayHomNay.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_calendar_nho_trang, 0, 0, 0);
        tvDoanhThuThang.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_trending_up_nho_trang, 0, 0, 0);

        // Màu icon các ô
        UiUtils.toIcon(v.findViewById(R.id.ivSoSan), R.color.xanh_chinh);
        UiUtils.toIcon(v.findViewById(R.id.ivDonHomNay), R.color.xanh_duong);
        UiUtils.toIcon(v.findViewById(R.id.ivChoXacNhan), R.color.cam);
        UiUtils.toIcon(v.findViewById(R.id.ivNutDatSan), R.color.xanh_chinh);
        UiUtils.toIcon(v.findViewById(R.id.ivNutLichTong), R.color.xanh_duong);
        UiUtils.toIcon(v.findViewById(R.id.ivNutKhachHang), R.color.cam);
        UiUtils.toIcon(v.findViewById(R.id.ivNutThongKe), R.color.tim);

        MainActivity main = (MainActivity) requireActivity();

        // ===== TÍCH HỢP: nối sang các phân hệ =====
        v.findViewById(R.id.btnDatSan).setOnClickListener(x -> moManHinh(DatSanActivity.class));      // Phân hệ 2
        v.findViewById(R.id.bannerDatSan).setOnClickListener(x -> moManHinh(DatSanActivity.class));   // Phân hệ 2
        v.findViewById(R.id.btnLichTong).setOnClickListener(x ->
                moManHinh(com.example.datsanthethao.ui.chusan.lichtong.LichTongActivity.class));
        v.findViewById(R.id.btnThemSanDauTien).setOnClickListener(x -> moManHinh(ThemSuaSanActivity.class));
        v.findViewById(R.id.btnKhachHang).setOnClickListener(x ->
                moManHinh(com.example.datsanthethao.ui.chusan.khachquen.KhachQuenActivity.class));
        v.findViewById(R.id.btnThongKe).setOnClickListener(x -> moManHinh(ThongKeActivity.class));    // Phân hệ 3

        v.findViewById(R.id.oSoSan).setOnClickListener(x -> main.chonTab(R.id.nav_san));
        v.findViewById(R.id.oDonHomNay).setOnClickListener(x -> main.moDonDat(null, true));
        v.findViewById(R.id.oChoXacNhan).setOnClickListener(x -> main.moDonDat(Constants.DON_CHO_XAC_NHAN, false));
        v.findViewById(R.id.btnThongBao).setOnClickListener(x -> main.moDonDat(Constants.DON_CHO_XAC_NHAN, false));
        v.findViewById(R.id.tvXemLich).setOnClickListener(x -> main.moDonDat(null, true));
        v.findViewById(R.id.tvXemSan).setOnClickListener(x -> main.chonTab(R.id.nav_san));
        tvAvatar.setOnClickListener(x -> main.chonTab(R.id.nav_tai_khoan));
    }

    private void moManHinh(Class<?> cls) {
        startActivity(new Intent(requireContext(), cls));
    }

    @Override
    protected void lamMoi() {
        cuon.post(() -> UiUtils.capNhatNenThanhTrangThai(cuon, nenThanhTrangThai, vungTren, requireActivity()));
        TaiKhoan tk = PhienDangNhap.layTaiKhoan(requireContext());
        String ten = tk != null ? tk.getHoTen() : "";
        tvAvatar.setText(UiUtils.chuCaiDau(ten));
        tvLoiChao.setText(UiUtils.loiChao() + " 👋");
        tvTenNguoiDung.setText(ten);
        tvNgayHomNay.setText(UiUtils.homNayDayDu());

        String homNay = FormatUtils.homNay();
        Calendar c = Calendar.getInstance();
        String dauThang = FormatUtils.taoNgayDb(c.get(Calendar.YEAR), c.get(Calendar.MONTH), 1);

        if (!daCoDuLieu) hienKhungXuong();

        // Lấy hết số liệu ở luồng nền (gọi máy chủ), xong mới vẽ lên màn hình
        com.example.datsanthethao.data.DanhMucDAO dmDAO = new com.example.datsanthethao.data.DanhMucDAO(requireContext());
        ChayNen.chay(this, () -> {
            try {
                dmDAO.layTatCa(); // nhớ danh mục sân để tô icon/màu đúng ở mọi màn hình
            } catch (Exception ignored) {
                // không tải được danh mục: vẫn hiện tổng quan, icon/màu đoán theo tên loại sân
            }
            DuLieu d = new DuLieu();
            d.doanhThuHomNay = donDatDAO.thongKe(homNay, homNay).doanhThu;
            d.doanhThuThang = donDatDAO.thongKe(dauThang, homNay).doanhThu;
            d.dsSan = sanDAO.layTatCa();
            d.donHomNay = donDatDAO.demDonTrongNgay(homNay);
            d.choXacNhan = donDatDAO.demDonChoXacNhan();
            d.lichHomNay = donDatDAO.timKiem(null, null, homNay);
            try {
                d.dsCoSo = new com.example.datsanthethao.data.CoSoDAO(requireContext()).layCuaToi();
                d.toi = new com.example.datsanthethao.data.TaiKhoanDAO(requireContext()).layToi();
            } catch (Exception ignored) {
                d.dsCoSo = new java.util.ArrayList<>(); // máy chủ cũ chưa có /co-so
            }
            return d;
        }, this::hienDuLieu, loi -> loiTai(keoLamMoi, loi));
    }

    /** Lần tải đầu: số liệu thành khối nhấp nháy, lịch hôm nay hiện 2 thẻ xám. */
    private void hienKhungXuong() {
        KhungXuong.choChu(tvDoanhThuHomNay, true);
        KhungXuong.choChu(tvDoanhThuThang, true);
        KhungXuong.choChu(tvSoSan, false);
        KhungXuong.choChu(tvDonHomNay, false);
        KhungXuong.choChu(tvDonChoXacNhan, false);
        dsLichHomNay.removeAllViews();
        KhungXuong.themThe(dsLichHomNay, 2);
        khungLichTrong.setVisibility(View.GONE);
    }

    /** Số liệu Dashboard lấy từ máy chủ. */
    private static class DuLieu {
        long doanhThuHomNay, doanhThuThang;
        int donHomNay, choXacNhan;
        List<San> dsSan;
        List<DonDat> lichHomNay;
        List<com.example.datsanthethao.model.CoSo> dsCoSo;
        com.example.datsanthethao.model.TaiKhoan toi;
    }

    /**
     * Báo khi khách chưa thấy sân: tài khoản chủ sân chờ duyệt / bị từ chối, chưa có cơ sở, cơ sở bị khoá.
     */
    private void hienBaoCoSo(com.example.datsanthethao.model.TaiKhoan toi, List<com.example.datsanthethao.model.CoSo> ds) {
        TextView tv = requireView().findViewById(R.id.tvBaoCoSo);
        StringBuilder sb = new StringBuilder();
        boolean nghiemTrong = false;
        String tt = toi == null ? null : toi.getTrangThaiChu();
        if (Constants.CHU_CHO_DUYET.equals(tt)) {
            sb.append("Tài khoản chủ sân đang chờ quản trị Booking Sport duyệt. Bạn vẫn thêm cơ sở, sân và ghi lịch "
                    + "bình thường; khách sẽ thấy sân ngay khi được duyệt.");
        } else if (Constants.CHU_TU_CHOI.equals(tt)) {
            nghiemTrong = true;
            sb.append("Tài khoản chủ sân bị từ chối")
                    .append(toi.getLyDoChu() == null ? "" : ": " + toi.getLyDoChu())
                    .append(". Liên hệ quản trị Booking Sport.");
        }
        if (ds.isEmpty()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append("Bạn chưa có cơ sở nào: thêm cơ sở (kèm vị trí) để khách tìm thấy sân của bạn.");
        }
        for (com.example.datsanthethao.model.CoSo c : ds) {
            if (!Constants.CO_SO_BI_KHOA.equals(c.getTrangThai())) continue;
            nghiemTrong = true;
            if (sb.length() > 0) sb.append('\n');
            sb.append(c.getTen()).append(": bị khoá");
            if (c.getLyDo() != null && !c.getLyDo().isEmpty()) sb.append(" (").append(c.getLyDo()).append(')');
        }
        tv.setVisibility(sb.length() == 0 ? View.GONE : View.VISIBLE);
        if (sb.length() == 0) return;
        tv.setText(sb.append("\nBấm để xem cơ sở của tôi").toString());
        tv.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                UiUtils.mau(requireContext(), nghiemTrong ? R.color.do_nhat : R.color.xanh_nhat)));
        tv.setOnClickListener(x -> moManHinh(com.example.datsanthethao.ui.chusan.coso.CoSoActivity.class));
    }

    private void hienDuLieu(DuLieu d) {
        daCoDuLieu = true;
        keoLamMoi.setRefreshing(false);
        for (TextView tv : new TextView[]{tvDoanhThuHomNay, tvDoanhThuThang, tvSoSan, tvDonHomNay, tvDonChoXacNhan}) {
            KhungXuong.tat(tv);
        }
        tvDoanhThuHomNay.setText(FormatUtils.tien(d.doanhThuHomNay));
        tvDoanhThuThang.setText("Tháng này: " + FormatUtils.tien(d.doanhThuThang));

        int soSanHoatDong = 0;
        for (San s : d.dsSan) {
            if (Constants.SAN_HOAT_DONG.equals(s.getTrangThai())) soSanHoatDong++;
        }
        tvSoSan.setText(String.valueOf(soSanHoatDong));
        tvDonHomNay.setText(String.valueOf(d.donHomNay));
        tvDonChoXacNhan.setText(String.valueOf(d.choXacNhan));
        tvHuyHieu.setVisibility(d.choXacNhan > 0 ? View.VISIBLE : View.GONE);
        tvHuyHieu.setText(d.choXacNhan > 9 ? "9+" : String.valueOf(d.choXacNhan));

        hienLichHomNay(d.lichHomNay);
        hienDanhSachSan(d.dsSan);
        hienBaoCoSo(d.toi, d.dsCoSo);
    }

    /** Các đơn chưa huỷ của hôm nay, sắp theo giờ bắt đầu. */
    private void hienLichHomNay(List<DonDat> dsDon) {
        dsLichHomNay.removeAllViews();
        LayoutInflater inf = getLayoutInflater();
        int dem = 0;
        for (DonDat d : dsDon) {
            if (Constants.DON_DA_HUY.equals(d.getTrangThai()) || Constants.DON_TU_CHOI.equals(d.getTrangThai())) continue;
            if (dem++ >= SO_LICH_TOI_DA) break;

            View item = inf.inflate(R.layout.item_lich_hom_nay, dsLichHomNay, false);
            ((TextView) item.findViewById(R.id.tvGioBatDau)).setText(d.getGioBatDau());
            ((TextView) item.findViewById(R.id.tvGioKetThuc)).setText(d.getGioKetThuc());
            ((TextView) item.findViewById(R.id.tvTenSan)).setText(d.getTenSan());
            ((TextView) item.findViewById(R.id.tvKhachHang)).setText(d.getTenKhach() + " · " + d.getSdtKhach());
            int mau = UiUtils.mauTrangThaiDon(d.getTrangThai());
            UiUtils.toNhan(item.findViewById(R.id.tvTrangThai), Constants.tenTrangThaiDon(d.getTrangThai()), mau);
            item.findViewById(R.id.vachMau).setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(UiUtils.mau(requireContext(), mau)));
            item.setOnClickListener(x -> {
                Intent i = new Intent(requireContext(), ChiTietDonActivity.class);
                i.putExtra(Constants.EXTRA_DON_ID, d.getId());
                startActivity(i);
            });
            dsLichHomNay.addView(item);
        }
        khungLichTrong.setVisibility(dem == 0 ? View.VISIBLE : View.GONE);
    }

    private void hienDanhSachSan(List<San> dsSan) {
        dsSanNgang.removeAllViews();
        requireView().findViewById(R.id.khungSanTrong).setVisibility(dsSan.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inf = getLayoutInflater();
        for (San s : dsSan) {
            View item = inf.inflate(R.layout.item_san_ngang, dsSanNgang, false);
            int mau = UiUtils.mau(requireContext(), UiUtils.mauLoaiSan(s.getLoaiSan()));
            item.findViewById(R.id.khungIcon).setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(UiUtils.mauNhat(mau)));
            ImageView iv = item.findViewById(R.id.ivLoai);
            iv.setImageResource(UiUtils.iconLoaiSan(s.getLoaiSan()));
            iv.setImageTintList(android.content.res.ColorStateList.valueOf(mau));
            UiUtils.toNhan(item.findViewById(R.id.tvTrangThai), Constants.tenTrangThaiSan(s.getTrangThai()),
                    UiUtils.mauTrangThaiSan(s.getTrangThai()));
            ((TextView) item.findViewById(R.id.tvTenSan)).setText(s.getTenSan());
            ((TextView) item.findViewById(R.id.tvLoaiSan)).setText(s.getLoaiSan());
            ((TextView) item.findViewById(R.id.tvGiaThue)).setText(FormatUtils.tien(s.getGiaThue()) + "/giờ");
            item.setOnClickListener(x -> {
                Intent i = new Intent(requireContext(), ChiTietSanActivity.class);
                i.putExtra(Constants.EXTRA_SAN_ID, s.getId());
                startActivity(i);
            });
            dsSanNgang.addView(item);
        }
    }
}
