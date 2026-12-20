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
import com.example.datsanthethao.ui.coso.CoSoAdapter;
import com.example.datsanthethao.ui.taikhoan.NhanTienActivity;
import com.google.android.material.button.MaterialButton;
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

    private static final int RUT_CHO = 0, CAN_HOAN = 1, DOI_SOAT = 2, RUT_XONG = 3, DA_HOAN = 4, DA_DOI_SOAT = 5;
    private static final String[] TEN_LOC = {"Rút tiền chờ", "Cần hoàn", "Đối soát", "Rút đã xử lý", "Đã hoàn", "Đã đối soát"};

    private QuanTriDAO dao;
    private SwipeRefreshLayout keo;
    private RecyclerView rv;
    private View khungTrong;
    private TextView tvDem;
    private ChipGroup nhomLoc;
    private MaterialButton btnTaiKhoan;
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
        btnTaiKhoan = v.findViewById(R.id.btnTren);
        btnTaiKhoan.setVisibility(View.VISIBLE);
        btnTaiKhoan.setText("Tài khoản nhận tiền & SePay");
        btnTaiKhoan.setOnClickListener(x -> startActivity(new Intent(requireContext(), NhanTienActivity.class)
                .putExtra(NhanTienActivity.EXTRA_HE_THONG, true)));
        veChip();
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
            boolean sanSang = d.optBoolean("daKhaiTaiKhoan") && d.optBoolean("coKhoaSepay");
            btnTaiKhoan.setText(sanSang ? "Tài khoản nhận tiền & SePay"
                    : "⚠ Chưa " + (d.optBoolean("daKhaiTaiKhoan") ? "có khoá SePay" : "khai tài khoản nhận tiền") + " – bấm để cài");
            tvDem.setText(moTa(l, ds.size(), d));
            KhungXuong.ganDuLieu(rv, new Adapter(l, ds));
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_money, "Không có mục nào", "Kéo xuống để tải lại");
        }, loi -> loiTai(keo, loi));
    }

    private static String moTa(int l, int n, JSONObject d) {
        if (l == RUT_CHO) return n + " yêu cầu chờ chuyển · " + FormatUtils.tien(d.optLong("tienRutCho"));
        if (l == CAN_HOAN) return n + " đơn cần hoàn tiền cho khách";
        if (l == DOI_SOAT) return n + " giao dịch SePay chưa khớp đơn";
        return n + " mục gần nhất";
    }

    private class Adapter extends RecyclerView.Adapter<CoSoAdapter.VH> {
        private final int loai;
        private final List<Object> ds;

        Adapter(int loai, List<Object> ds) {
            this.loai = loai;
            this.ds = ds;
        }

        @NonNull
        @Override
        public CoSoAdapter.VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new CoSoAdapter.VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_co_so, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull CoSoAdapter.VH h, int i) {
            h.swTamNgung.setVisibility(View.GONE);
            h.btnChinh.setVisibility(View.GONE);
            h.btnPhu.setVisibility(View.GONE);
            h.tvLyDo.setVisibility(View.GONE);
            h.itemView.setOnClickListener(null);
            h.ivIcon.setImageResource(R.drawable.ic_money);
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

    private void ganRut(CoSoAdapter.VH h, YeuCauRut r) {
        int mau = r.dangCho() ? R.color.cam : YeuCauRut.HOAN_THANH.equals(r.trangThai) ? R.color.xanh_chinh : R.color.chu_phu;
        h.tvTen.setText(r.ma + " · " + FormatUtils.tien(r.soTien));
        h.tvDiaChi.setText(r.tenChuSan + " · " + r.sdtChuSan);
        UiUtils.toNhan(h.tvTrangThai, r.dangCho() ? "Chờ chuyển" : r.tenTrangThai(), mau);
        UiUtils.toIcon(h.ivIcon, mau);
        StringBuilder sb = new StringBuilder("Chuyển tới: ").append(r.nganHang).append(" · ").append(r.soTaiKhoan)
                .append("\nChủ tài khoản: ").append(r.chuTaiKhoan)
                .append("\nNội dung: ").append(r.ma).append(" · gửi lúc ").append(r.taoLuc);
        if (r.maGiaoDich != null) sb.append("\nMã giao dịch: ").append(r.maGiaoDich).append(" · ").append(r.xuLyLuc);
        h.tvPhu.setText(sb);
        if (r.lyDo != null) {
            h.tvLyDo.setVisibility(View.VISIBLE);
            h.tvLyDo.setText("Lý do: " + r.lyDo);
        }
        if (!r.dangCho()) return;
        h.itemView.setOnClickListener(x -> chep("số tài khoản", r.soTaiKhoan));
        nut(h.btnChinh, "Đã chuyển khoản", R.color.xanh_chinh, () -> HopThoaiLyDo.nhap(requireContext(),
                "Xác nhận đã chuyển " + FormatUtils.tien(r.soTien),
                "Chỉ xác nhận khi giao dịch tới " + r.chuTaiKhoan + " đã THÀNH CÔNG trong app ngân hàng.",
                "Mã giao dịch ngân hàng", "Xác nhận", ma -> chay(() -> dao.xuLyRut(r.id, true, ma), "Đã xác nhận " + r.ma)));
        nut(h.btnPhu, "Từ chối", R.color.mau_do, () -> HopThoaiLyDo.hoi(requireContext(), "Từ chối " + r.ma,
                "Tiền trở lại số dư khả dụng của chủ sân. Chủ sân thấy lý do.", "Lý do (vd sai tên chủ tài khoản)",
                "Từ chối", true, lyDo -> chay(() -> dao.xuLyRut(r.id, false, lyDo), "Đã từ chối " + r.ma)));
    }

    // ===== Hoàn tiền cho khách =====

    private void ganHoan(CoSoAdapter.VH h, JSONObject o) {
        boolean daHoan = o.optBoolean("daHoan");
        long donId = o.optLong("donId");
        long soTien = o.optLong("soTienHoan");
        String sdt = o.optString("sdtKhach");
        int mau = daHoan ? R.color.xanh_chinh : R.color.cam;
        h.tvTen.setText("Hoàn " + FormatUtils.tien(soTien) + " · đơn #" + donId);
        h.tvDiaChi.setText(o.optString("tenKhach") + " · " + sdt);
        UiUtils.toNhan(h.tvTrangThai, daHoan ? "Đã hoàn" : "Cần hoàn", mau);
        UiUtils.toIcon(h.ivIcon, mau);
        StringBuilder sb = new StringBuilder(o.optString("tenSan"));
        if (!o.isNull("tenCoSo")) sb.append(" · ").append(o.optString("tenCoSo"));
        sb.append("\n").append(FormatUtils.ngayDbSangVn(o.optString("ngayDat"))).append(" ")
                .append(o.optString("gioBatDau")).append("–").append(o.optString("gioKetThuc"));
        if (!o.isNull("maThanhToan")) sb.append("\nKhách đã chuyển với mã: ").append(o.optString("maThanhToan"));
        if (!o.isNull("lyDo")) sb.append("\nLý do huỷ: ").append(o.optString("lyDo"));
        if (daHoan && !o.isNull("maGiaoDich")) sb.append("\nMã giao dịch hoàn: ").append(o.optString("maGiaoDich"));
        h.tvPhu.setText(sb);
        nut(h.btnPhu, "Gọi khách", R.color.xanh_duong,
                () -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + sdt))));
        if (daHoan) return;
        nut(h.btnChinh, "Đã hoàn tiền", R.color.xanh_chinh, () -> HopThoaiLyDo.nhap(requireContext(),
                "Xác nhận đã hoàn " + FormatUtils.tien(soTien),
                "Hỏi khách số tài khoản nhận (hoặc chuyển trả theo giao dịch gốc), chuyển xong mới xác nhận.",
                "Mã giao dịch ngân hàng", "Xác nhận", ma -> chay(() -> dao.xacNhanHoan(donId, ma), "Đã ghi nhận hoàn tiền")));
    }

    // ===== Đối soát SePay =====

    private void ganDoiSoat(CoSoAdapter.VH h, JSONObject o) {
        boolean daXuLy = o.optBoolean("daXuLy");
        long id = o.optLong("sepayId");
        int mau = daXuLy ? R.color.xanh_chinh : R.color.mau_do;
        h.tvTen.setText("+" + FormatUtils.tien(o.optLong("soTien")) + " · SePay #" + id);
        h.tvDiaChi.setText(o.optString("nhanLuc"));
        String ketQua = o.optString("ketQua");
        UiUtils.toNhan(h.tvTrangThai, daXuLy ? "Đã xử lý" : "sai_tai_khoan".equals(ketQua) ? "Sai tài khoản" : "Không có mã",
                mau);
        UiUtils.toIcon(h.ivIcon, mau);
        StringBuilder sb = new StringBuilder("Nội dung: ").append(o.isNull("noiDung") ? "(trống)" : o.optString("noiDung"));
        if (!o.isNull("maThanhToan")) sb.append("\nĐã gán vào: ").append(o.optString("maThanhToan"));
        if (!o.isNull("ghiChu")) sb.append("\nGhi chú: ").append(o.optString("ghiChu"));
        h.tvPhu.setText(sb);
        if (daXuLy) return;
        nut(h.btnChinh, "Gán vào mã BSP", R.color.xanh_chinh, () -> HopThoaiLyDo.nhap(requireContext(),
                "Gán " + FormatUtils.tien(o.optLong("soTien")) + " vào đơn",
                "Nhập mã thanh toán khách lẽ ra phải ghi (vd BSP123). Tiền được ghi vào đơn như SePay tự khớp.",
                "Mã thanh toán", "Gán", ma -> chay(() -> dao.xuLyDoiSoat(id, ma, null), "Đã gán vào " + ma)));
        nut(h.btnPhu, "Đã xử lý", R.color.chu_phu, () -> HopThoaiLyDo.nhap(requireContext(), "Đánh dấu đã xử lý",
                "Dùng khi giao dịch không thuộc đơn nào (vd đã chuyển trả người gửi).", "Ghi chú", "Lưu",
                ghiChu -> chay(() -> dao.xuLyDoiSoat(id, null, ghiChu), "Đã đánh dấu xử lý")));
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

    private void nut(MaterialButton b, String chu, int mau, Runnable khiBam) {
        b.setVisibility(View.VISIBLE);
        b.setText(chu);
        b.setTextColor(UiUtils.mau(requireContext(), mau));
        b.setOnClickListener(x -> khiBam.run());
    }

    private void chep(String nhan, String giaTri) {
        ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(nhan, giaTri));
        thongBao("Đã sao chép " + nhan);
    }
}
