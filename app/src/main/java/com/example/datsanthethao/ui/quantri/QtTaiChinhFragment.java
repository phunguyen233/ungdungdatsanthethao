package com.example.datsanthethao.ui.quantri;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.HopThoaiLyDo;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.QuanTriDAO;
import com.example.datsanthethao.data.ViDAO.YeuCauRut;
import com.example.datsanthethao.ui.taikhoan.NhanTienActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Super Admin – Tài chính (nền tảng thu hộ). Tiền khách chuyển nằm ở tài khoản Booking Sport; Admin:
 * - Rút tiền: chuyển khoản tay cho chủ sân bằng app ngân hàng rồi nhập mã giao dịch để xác nhận (hoặc từ chối).
 * - Cần hoàn: chuyển trả khách cho đơn bị huỷ / chuyển thừa rồi nhập mã giao dịch.
 * - Đối soát: giao dịch SePay không tự khớp được đơn – gán vào mã BSP… hoặc đánh dấu đã xử lý.
 */
public class QtTaiChinhFragment extends BaseFragment {

    public static final int RUT_CHO = 0, CAN_HOAN = 1, DOI_SOAT = 2;
    private static final int RUT_XONG = 3, DA_HOAN = 4, DA_DOI_SOAT = 5;
    private static final String[] TEN_LOC = {"Rút tiền chờ", "Cần hoàn", "Đối soát", "Rút đã xử lý", "Đã hoàn", "Đã đối soát"};

    private QuanTriDAO dao;
    private SwipeRefreshLayout keo;
    private RecyclerView rv;
    private View khungTrong;
    private TextView tvDem;
    private ChipGroup nhomLoc;
    private View theTaiKhoan;
    private TextView tvTkTieuDe, tvTkPhu;
    private android.widget.ImageView ivTk;
    private int loc = RUT_CHO;
    private int lanTai;
    private final int[] dem = new int[3];

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_qt_danh_sach, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        dao = new QuanTriDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        ((TextView) v.findViewById(R.id.tvTieuDe)).setText("Tài chính");
        tvDem = v.findViewById(R.id.tvDem);
        keo = v.findViewById(R.id.lamMoi);
        ganKeoLamMoi(keo);
        rv = v.findViewById(R.id.rvDanhSach);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        khungTrong = v.findViewById(R.id.khungTrong);
        nhomLoc = v.findViewById(R.id.nhomLoc);
        v.findViewById(R.id.oTimKiem).setVisibility(View.GONE);
        theTaiKhoan = v.findViewById(R.id.theTren);
        tvTkTieuDe = v.findViewById(R.id.tvTheTrenTieuDe);
        tvTkPhu = v.findViewById(R.id.tvTheTrenPhu);
        ivTk = v.findViewById(R.id.ivTheTren);
        UiUtils.toIcon(ivTk, R.color.xanh_chinh);
        tvTkTieuDe.setText("Tài khoản nhận tiền & SePay");
        theTaiKhoan.setOnClickListener(x -> startActivity(new Intent(requireContext(), NhanTienActivity.class)
                .putExtra(NhanTienActivity.EXTRA_HE_THONG, true)));
        veChip();
    }

    /** Gọi trước khi mở tab (từ Tổng quan). */
    public void datLoc(int l) {
        loc = l;
        if (nhomLoc != null) {
            veChip();
            lamMoi();
        }
    }

    private void veChip() {
        nhomLoc.removeAllViews();
        for (int i = 0; i < TEN_LOC.length; i++) {
            int ma = i;
            Chip c = new Chip(requireContext());
            c.setText(TEN_LOC[i] + (i < dem.length && dem[i] > 0 ? " (" + dem[i] + ")" : ""));
            c.setCheckable(true);
            c.setCheckedIconVisible(false);
            c.setChecked(i == loc);
            c.setOnClickListener(x -> {
                loc = ma;
                lamMoi();
            });
            nhomLoc.addView(c);
        }
    }

    @Override
    protected void lamMoi() {
        if (rv == null) return;
        int l = loc, lan = ++lanTai;
        if (rv.getAdapter() == null) rv.setAdapter(KhungXuong.adapter(4));
        ChayNen.chay(this, () -> {
            JSONObject d = dao.demTaiChinh();
            List<Object> ds = new ArrayList<>();
            if (l == RUT_CHO || l == RUT_XONG) ds.addAll(dao.dsRut(l == RUT_XONG));
            else if (l == CAN_HOAN || l == DA_HOAN) ds.addAll(dao.dsHoan(l == DA_HOAN));
            else ds.addAll(dao.dsDoiSoat(l == DA_DOI_SOAT));
            return new Object[]{d, ds};
        }, kq -> {
            if (lan != lanTai) return;
            keo.setRefreshing(false);
            JSONObject d = (JSONObject) kq[0];
            @SuppressWarnings("unchecked") List<Object> ds = (List<Object>) kq[1];
            dem[RUT_CHO] = d.optInt("soRutCho");
            dem[CAN_HOAN] = d.optInt("soCanHoan");
            dem[DOI_SOAT] = d.optInt("soDoiSoat");
            veChip();
            hienTaiKhoan(d);
            tvDem.setText(moTa(l, ds.size(), d));
            KhungXuong.ganDuLieu(rv, new Adapter(l, ds));
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_money, "Không có mục nào", "Kéo xuống để tải lại");
        }, loi -> loiTai(keo, loi));
    }

    /** Thẻ đầu trang: ngân hàng nhận tiền của hệ thống + SePay đã kết nối chưa. */
    private void hienTaiKhoan(JSONObject d) {
        theTaiKhoan.setVisibility(View.VISIBLE);
        boolean coTk = d.optBoolean("daKhaiTaiKhoan"), coKhoa = d.optBoolean("coKhoaSepay");
        tvTkTieuDe.setText(coTk ? d.optString("nganHang") + " · " + d.optString("soTaiKhoan") : "Chưa khai tài khoản nhận tiền");
        int mau = coTk && coKhoa ? R.color.xanh_chinh : R.color.mau_do;
        tvTkPhu.setText(coTk && coKhoa ? "● SePay đã kết nối · tài khoản nhận tiền của hệ thống"
                : !coTk ? "● Khách chưa trả online được – bấm để cài" : "● Chưa có khoá SePay – bấm để tạo");
        tvTkPhu.setTextColor(UiUtils.mau(requireContext(), coTk && coKhoa ? R.color.chu_phu : R.color.mau_do));
        UiUtils.toIcon(ivTk, mau);
    }

    private static String moTa(int l, int n, JSONObject d) {
        if (l == RUT_CHO) return n + " yêu cầu chờ chuyển · " + FormatUtils.tien(d.optLong("tienRutCho"));
        if (l == CAN_HOAN) return n + " đơn cần hoàn tiền cho khách";
        if (l == DOI_SOAT) return n + " giao dịch SePay chưa khớp đơn";
        return n + " mục gần nhất";
    }

    private class Adapter extends RecyclerView.Adapter<TheQt> {
        private final int loai;
        private final List<Object> ds;

        Adapter(int loai, List<Object> ds) {
            this.loai = loai;
            this.ds = ds;
        }

        @NonNull
        @Override
        public TheQt onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return TheQt.tao(p);
        }

        @Override
        public void onBindViewHolder(@NonNull TheQt h, int i) {
            h.datLai();
            Object o = ds.get(i);
            if (o instanceof YeuCauRut) ganRut(h, (YeuCauRut) o);
            else if (loai == CAN_HOAN || loai == DA_HOAN) ganHoan(h, (JSONObject) o);
            else ganDoiSoat(h, (JSONObject) o);
        }

        @Override
        public int getItemCount() {
            return ds.size();
        }
    }

    // ===== Rút tiền =====

    private void ganRut(TheQt h, YeuCauRut r) {
        boolean xong = YeuCauRut.HOAN_THANH.equals(r.trangThai);
        int mau = r.dangCho() ? R.color.cam : xong ? R.color.xanh_chinh : R.color.chu_phu;
        h.anhChu(r.tenChuSan);
        h.tieuDe(r.tenChuSan, r.ma + " · " + r.sdtChuSan);
        h.trangThai(r.dangCho() ? "Chờ chuyển" : r.tenTrangThai(), mau);
        h.soTien(FormatUtils.tien(r.soTien), r.dangCho() ? R.color.chu_chinh : xong ? R.color.xanh_chinh : R.color.chu_phu);
        h.thongTin("Ngân hàng", r.nganHang);
        h.thongTinChep("Số tài khoản", r.soTaiKhoan, () -> chep("số tài khoản", r.soTaiKhoan));
        h.thongTin("Chủ tài khoản", r.chuTaiKhoan);
        h.thongTinChep("Nội dung chuyển", r.ma, () -> chep("nội dung chuyển khoản", r.ma));
        if (r.maGiaoDich != null) h.thongTin("Mã giao dịch", r.maGiaoDich);
        if (r.lyDo != null) h.lyDo("Lý do: " + r.lyDo);
        h.chan("Gửi " + TheQt.thoiGian(r.taoLuc).toLowerCase()
                + (r.xuLyLuc != null ? " · xử lý " + TheQt.thoiGian(r.xuLyLuc).toLowerCase() : ""));
        if (!r.dangCho()) return;
        h.nutPhu("Từ chối", R.color.mau_do, () -> HopThoaiLyDo.hoi(requireContext(), "Từ chối " + r.ma,
                "Tiền trở lại số dư khả dụng của chủ sân. Chủ sân thấy lý do.", "Lý do (vd sai tên chủ tài khoản)",
                "Từ chối", true, lyDo -> chay(() -> dao.xuLyRut(r.id, false, lyDo), "Đã từ chối " + r.ma)));
        h.nutChinh("Đã chuyển khoản", R.color.xanh_chinh, () -> HopThoaiLyDo.nhap(requireContext(),
                "Xác nhận đã chuyển " + FormatUtils.tien(r.soTien),
                "Chỉ xác nhận khi giao dịch tới " + r.chuTaiKhoan + " đã THÀNH CÔNG trong app ngân hàng.",
                "Mã giao dịch ngân hàng", "Xác nhận", ma -> chay(() -> dao.xuLyRut(r.id, true, ma), "Đã xác nhận " + r.ma)));
    }

    // ===== Hoàn tiền cho khách =====

    private void ganHoan(TheQt h, JSONObject o) {
        boolean daHoan = o.optBoolean("daHoan");
        long donId = o.optLong("donId");
        long soTien = o.optLong("soTienHoan");
        String sdt = o.optString("sdtKhach");
        h.anhChu(o.optString("tenKhach"));
        h.tieuDe(o.optString("tenKhach"), "Đơn #" + donId + " · " + sdt);
        h.trangThai(daHoan ? "Đã hoàn" : "Cần hoàn", daHoan ? R.color.xanh_chinh : R.color.tim);
        h.soTien(FormatUtils.tien(soTien), daHoan ? R.color.xanh_chinh : R.color.chu_chinh);
        h.thongTin("Sân", o.optString("tenSan") + (o.isNull("tenCoSo") ? "" : " · " + o.optString("tenCoSo")));
        h.thongTin("Giờ chơi", FormatUtils.ngayDbSangVn(o.optString("ngayDat")) + " · "
                + o.optString("gioBatDau") + "–" + o.optString("gioKetThuc"));
        if (!o.isNull("maThanhToan")) h.thongTin("Khách chuyển với mã", o.optString("maThanhToan"));
        if (daHoan && !o.isNull("maGiaoDich")) h.thongTin("Mã giao dịch hoàn", o.optString("maGiaoDich"));
        if (!o.isNull("lyDo")) h.lyDo("Lý do huỷ: " + o.optString("lyDo"));
        h.nutPhu("Gọi khách", R.color.xanh_duong,
                () -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + sdt))));
        if (daHoan) return;
        h.nutChinh("Đã hoàn tiền", R.color.xanh_chinh, () -> HopThoaiLyDo.nhap(requireContext(),
                "Xác nhận đã hoàn " + FormatUtils.tien(soTien),
                "Hỏi khách số tài khoản nhận (hoặc chuyển trả theo giao dịch gốc), chuyển xong mới xác nhận.",
                "Mã giao dịch ngân hàng", "Xác nhận", ma -> chay(() -> dao.xacNhanHoan(donId, soTien, ma), "Đã ghi nhận hoàn tiền")));
    }

    // ===== Đối soát SePay =====

    private void ganDoiSoat(TheQt h, JSONObject o) {
        boolean daXuLy = o.optBoolean("daXuLy");
        long id = o.optLong("sepayId");
        String ketQua = o.optString("ketQua");
        h.anhIcon(R.drawable.ic_receipt, daXuLy ? R.color.xanh_chinh : R.color.mau_do);
        h.tieuDe("SePay #" + id, TheQt.thoiGian(o.optString("nhanLuc")));
        h.trangThai(daXuLy ? "Đã xử lý" : "sai_tai_khoan".equals(ketQua) ? "Sai tài khoản" : "Không có mã",
                daXuLy ? R.color.xanh_chinh : R.color.mau_do);
        h.soTien("+" + FormatUtils.tien(o.optLong("soTien")), R.color.xanh_chinh);
        h.thongTin("Nội dung", o.isNull("noiDung") ? "(trống)" : o.optString("noiDung"));
        if (!o.isNull("maThanhToan")) h.thongTin("Đã gán vào", o.optString("maThanhToan"));
        if (!o.isNull("ghiChu")) h.thongTin("Ghi chú", o.optString("ghiChu"));
        if (daXuLy) return;
        h.nutPhu("Đã xử lý", R.color.chu_chinh, () -> HopThoaiLyDo.nhap(requireContext(), "Đánh dấu đã xử lý",
                "Dùng khi giao dịch không thuộc đơn nào (vd đã chuyển trả người gửi).", "Ghi chú", "Lưu",
                ghiChu -> chay(() -> dao.xuLyDoiSoat(id, null, ghiChu), "Đã đánh dấu xử lý")));
        h.nutChinh("Gán vào mã BSP", R.color.xanh_chinh, () -> HopThoaiLyDo.nhap(requireContext(),
                "Gán " + FormatUtils.tien(o.optLong("soTien")) + " vào đơn",
                "Nhập mã thanh toán khách lẽ ra phải ghi (vd BSP123). Tiền được ghi vào đơn như SePay tự khớp.",
                "Mã thanh toán", "Gán", ma -> chay(() -> dao.xuLyDoiSoat(id, ma, null), "Đã gán vào " + ma)));
    }

    // ===== Tiện ích =====

    private interface Viec {
        void chay() throws Exception;
    }

    private void chay(Viec viec, String thongBaoXong) {
        ChayNen.chay(this, () -> {
            viec.chay();
            return true;
        }, ok -> {
            thongBao(thongBaoXong);
            lamMoi();
        }, this::thongBao);
    }

    private void chep(String nhan, String giaTri) {
        ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(nhan, giaTri));
        thongBao("Đã sao chép " + nhan);
    }
}
