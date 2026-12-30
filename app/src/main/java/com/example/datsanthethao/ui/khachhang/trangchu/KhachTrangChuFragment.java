package com.example.datsanthethao.ui.khachhang.trangchu;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.common.ViTri;
import com.example.datsanthethao.data.DanhMucDAO;
import com.example.datsanthethao.data.KhachHangDAO;
import com.example.datsanthethao.model.CoSo;
import com.example.datsanthethao.model.DanhMucSan;
import com.example.datsanthethao.model.San;
import com.example.datsanthethao.model.TaiKhoan;
import com.example.datsanthethao.ui.chung.adapter.SanAdapter;
import com.example.datsanthethao.ui.khachhang.datsan.KhachCoSoActivity;
import com.example.datsanthethao.ui.khachhang.datsan.KhachDatSanActivity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Khách hàng – Trang chủ (bố cục kiểu các app đặt sân phổ biến):
 * header xanh + ô tìm kiếm → hàng môn thể thao → dải cơ sở cuộn ngang → danh sách sân.
 * Bấm cơ sở mở trang cơ sở (đặt nhanh theo giờ trống); bấm sân mở màn chọn giờ chi tiết.
 * Sân / cơ sở của MỌI chủ sân hiện chung; có vị trí của khách thì gần nhất lên đầu, kèm khoảng cách.
 */
public class KhachTrangChuFragment extends BaseFragment {

    private KhachHangDAO dao;
    private DanhMucDAO danhMucDAO;
    private TextView tvLoiChao, tvDemSan, tvTieuDeSan, tvViTri, tvTieuDeCoSo;
    /** Chỉ tự hỏi quyền vị trí 1 lần mỗi lần mở app; sau đó khách tự bấm "Bật vị trí". */
    private static boolean daHoiQuyen;
    private boolean dangLayViTri;

    private final androidx.activity.result.ActivityResultLauncher<String[]> xinQuyen =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                    kq -> {
                        if (ViTri.coQuyen(requireContext())) capNhatViTri();
                        else veViTri();
                    });
    private EditText edtTimKiem;
    private LinearLayout dsMon, dsCoSo, dsSan;
    private View khungCoSo, khungTrong, nenThanhTrangThai, vungTren;
    private NestedScrollView cuon;
    private SwipeRefreshLayout keoLamMoi;
    private long monDangChon; // 0 = tất cả
    private int lanTai;
    private List<DanhMucSan> dsDanhMuc = new ArrayList<>();
    private List<CoSo> dsCoSoDuLieu = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_kh_trang_chu, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        dao = new KhachHangDAO(requireContext());
        danhMucDAO = new DanhMucDAO(requireContext());
        vungTren = v.findViewById(R.id.vungTren);
        UiUtils.chenInsetTren(vungTren);
        cuon = v.findViewById(R.id.cuon);
        nenThanhTrangThai = v.findViewById(R.id.nenThanhTrangThai);
        UiUtils.ganNenThanhTrangThai(cuon, nenThanhTrangThai, vungTren, requireActivity());
        tvLoiChao = v.findViewById(R.id.tvLoiChao);
        tvDemSan = v.findViewById(R.id.tvDemSan);
        tvTieuDeSan = v.findViewById(R.id.tvTieuDeSan);
        dsMon = v.findViewById(R.id.dsMon);
        dsCoSo = v.findViewById(R.id.dsCoSo);
        dsSan = v.findViewById(R.id.dsSan);
        khungCoSo = v.findViewById(R.id.khungCoSo);
        khungTrong = v.findViewById(R.id.khungTrong);
        keoLamMoi = v.findViewById(R.id.lamMoiSan);
        ganKeoLamMoi(keoLamMoi);
        edtTimKiem = OTimKiem.gan(v.findViewById(R.id.oTimKiem), "Tìm sân, cơ sở, khu vực…", this::taiSan);
        tvViTri = v.findViewById(R.id.tvViTri);
        tvTieuDeCoSo = v.findViewById(R.id.tvTieuDeCoSo);
        tvViTri.setOnClickListener(x -> {
            if (ViTri.coQuyen(requireContext())) capNhatViTri();
            else xinQuyen.launch(ViTri.QUYEN);
        });
        veViTri();
        if (ViTri.coQuyen(requireContext())) {
            if (ViTri.daBiet() == null) capNhatViTri();
        } else if (!daHoiQuyen) {
            daHoiQuyen = true;
            xinQuyen.launch(ViTri.QUYEN);
        }
    }

    // ===== Vị trí của khách =====

    private void capNhatViTri() {
        if (dangLayViTri) return;
        dangLayViTri = true;
        tvViTri.setText("Đang xác định vị trí…");
        ViTri.layHienTai(requireContext(), vt -> {
            dangLayViTri = false;
            if (!isAdded() || getView() == null) return;
            if (vt == null) thongBao("Không lấy được vị trí. Hãy bật định vị (GPS) rồi bấm lại.");
            veViTri();
            lamMoi();
        });
    }

    private void veViTri() {
        if (tvViTri == null || dangLayViTri) return;
        boolean co = ViTri.daBiet() != null;
        tvViTri.setText(co ? "Đang xếp sân gần bạn nhất trước · bấm để cập nhật"
                : ViTri.coQuyen(requireContext()) ? "Chưa xác định được vị trí · bấm để thử lại"
                : "Bật vị trí để xem sân gần bạn");
        if (tvTieuDeCoSo != null) tvTieuDeCoSo.setText(co ? "Cơ sở gần bạn" : "Cơ sở trên Booking Sport");
    }

    @Override
    protected void lamMoi() {
        cuon.post(() -> UiUtils.capNhatNenThanhTrangThai(cuon, nenThanhTrangThai, vungTren, requireActivity()));
        TaiKhoan tk = PhienDangNhap.layTaiKhoan(requireContext());
        tvLoiChao.setText(UiUtils.loiChao() + (tk == null ? "" : ", " + tk.getHoTen()) + " 👋");
        double[] vt = ViTri.daBiet();
        veViTri();
        ChayNen.chay(this, () -> new Object[]{danhMucDAO.layTatCa(), dao.layCoSo(vt)}, kq -> {
            @SuppressWarnings("unchecked")
            List<DanhMucSan> dm = (List<DanhMucSan>) kq[0];
            @SuppressWarnings("unchecked")
            List<CoSo> cs = (List<CoSo>) kq[1];
            dsDanhMuc = dm;
            dsCoSoDuLieu = cs;
            veMon();
            taiSan();
        }, loi -> loiTai(keoLamMoi, loi));
    }

    // ===== Môn thể thao: ô tròn icon + tên =====
    private void veMon() {
        boolean con = monDangChon == 0;
        for (DanhMucSan d : dsDanhMuc) con |= d.getId() == monDangChon;
        if (!con) monDangChon = 0;
        dsMon.removeAllViews();
        themMon(0, "Tất cả", R.drawable.ic_san, R.color.xanh_chinh);
        for (DanhMucSan d : dsDanhMuc) {
            themMon(d.getId(), d.getTen(), UiUtils.iconTheoBieuTuong(d.getBieuTuong()), UiUtils.mauTheoMa(d.getMau()));
        }
    }

    private void themMon(long id, String ten, int icon, int mauRes) {
        View o = getLayoutInflater().inflate(R.layout.item_mon_the_thao, dsMon, false);
        ImageView iv = o.findViewById(R.id.ivMon);
        TextView tv = o.findViewById(R.id.tvMon);
        int mau = UiUtils.mau(requireContext(), mauRes);
        boolean chon = id == monDangChon;
        iv.setImageResource(icon);
        // Đang chọn: nền màu đậm + icon trắng; còn lại: nền nhạt + icon màu
        iv.setBackgroundTintList(ColorStateList.valueOf(chon ? mau : UiUtils.mauNhat(mau)));
        iv.setImageTintList(ColorStateList.valueOf(chon ? UiUtils.mau(requireContext(), R.color.white) : mau));
        tv.setText(ten);
        tv.setTextColor(UiUtils.mau(requireContext(), chon ? R.color.chu_chinh : R.color.chu_phu));
        tv.setTypeface(null, chon ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        o.setOnClickListener(x -> {
            monDangChon = id;
            veMon();
            taiSan();
        });
        dsMon.addView(o);
    }

    // ===== Tải sân theo từ khoá + môn, rồi vẽ dải cơ sở và danh sách sân =====
    private void taiSan() {
        if (dsSan == null) return;
        String tuKhoa = edtTimKiem.getText().toString().trim();
        long mon = monDangChon;
        int lan = ++lanTai;
        if (dsSan.getChildCount() == 0) KhungXuong.themThe(dsSan, 3);
        double[] vt = ViTri.daBiet();
        ChayNen.chay(this, () -> dao.timSan(tuKhoa, mon, 0, 0, 0, vt), ds -> {
            if (lan != lanTai) return;
            keoLamMoi.setRefreshing(false);
            boolean coLoc = !tuKhoa.isEmpty() || mon > 0;
            tvDemSan.setText(ds.size() + " sân · " + dsCoSoDuLieu.size() + " cơ sở đang nhận đặt");
            veCoSo(ds, coLoc);
            veSan(ds, coLoc, tuKhoa);
        }, loi -> loiTai(keoLamMoi, loi));
    }

    /** Thẻ cơ sở: chỉ các cơ sở có sân khớp bộ lọc; ảnh bìa màu theo môn chính. */
    private void veCoSo(List<San> dsSanLoc, boolean coLoc) {
        dsCoSo.removeAllViews();
        LayoutInflater inf = getLayoutInflater();
        for (CoSo c : dsCoSoDuLieu) {
            List<San> cua = new ArrayList<>();
            for (San s : dsSanLoc) if (s.getCoSoId() == c.getId()) cua.add(s);
            if (cua.isEmpty()) continue;
            long giaTu = Long.MAX_VALUE;
            Set<String> loai = new LinkedHashSet<>();
            for (San s : cua) {
                giaTu = Math.min(giaTu, s.getGiaThue());
                loai.add(s.getLoaiSan());
            }
            String loaiChinh = loai.iterator().next();
            View the = inf.inflate(R.layout.item_the_co_so, dsCoSo, false);
            int mau = UiUtils.mau(requireContext(), UiUtils.mauLoaiSan(loaiChinh));
            the.findViewById(R.id.khungBia).setBackgroundTintList(ColorStateList.valueOf(mau));
            ((ImageView) the.findViewById(R.id.ivBia)).setImageResource(UiUtils.iconLoaiSan(loaiChinh));
            ((TextView) the.findViewById(R.id.tvSoSan)).setText(cua.size() + " sân");
            LinearLayout icons = the.findViewById(R.id.dsIconMon);
            for (String l : loai) {
                ImageView iv = new ImageView(requireContext());
                iv.setImageResource(UiUtils.iconLoaiSan(l));
                iv.setBackgroundResource(R.drawable.bg_tron);
                iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mau(requireContext(), R.color.white)));
                iv.setImageTintList(ColorStateList.valueOf(UiUtils.mau(requireContext(), UiUtils.mauLoaiSan(l))));
                int p = UiUtils.dp(requireContext(), 5);
                iv.setPadding(p, p, p, p);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(UiUtils.dp(requireContext(), 28), UiUtils.dp(requireContext(), 28));
                lp.setMarginEnd(UiUtils.dp(requireContext(), 6));
                icons.addView(iv, lp);
            }
            ((TextView) the.findViewById(R.id.tvTen)).setText(c.getTen());
            String dc = c.getDiaChi().isEmpty() ? "Chưa có địa chỉ" : c.getDiaChi();
            ((TextView) the.findViewById(R.id.tvDiaChi)).setText(
                    c.getKhoangCach() == null ? dc : ViTri.dinhDang(c.getKhoangCach()) + " · " + dc);
            ((TextView) the.findViewById(R.id.tvGiaTu)).setText("Từ " + FormatUtils.tien(giaTu) + "/giờ");
            the.setOnClickListener(x -> moCoSo(c.getId()));
            dsCoSo.addView(the);
        }
        khungCoSo.setVisibility(dsCoSo.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    private void veSan(List<San> ds, boolean coLoc, String tuKhoa) {
        dsSan.removeAllViews();
        tvTieuDeSan.setText(coLoc ? "Kết quả (" + ds.size() + " sân)" : "Sân đang nhận đặt");
        // Dùng lại SanAdapter (chế độ khách) để vẽ thẻ sân vào LinearLayout trong NestedScrollView
        SanAdapter ad = new SanAdapter(requireContext(), ds, this::moSan).cheDoKhach();
        for (int i = 0; i < ds.size(); i++) {
            RecyclerView.ViewHolder h = ad.createViewHolder(dsSan, 0);
            ad.bindViewHolder((SanAdapter.SanViewHolder) h, i);
            dsSan.addView(h.itemView);
        }
        OTimKiem.hienTrong(khungTrong, ds.isEmpty(), coLoc ? R.drawable.ic_search : R.drawable.ic_san,
                coLoc ? "Không có sân phù hợp" : "Chưa có sân nào nhận đặt",
                coLoc ? (tuKhoa.isEmpty() ? "Chọn môn khác hoặc \"Tất cả\"" : "Thử từ khoá khác") : "Quay lại sau nhé");
    }

    private void moSan(San s) {
        Intent i = new Intent(requireContext(), KhachDatSanActivity.class);
        i.putExtra(Constants.EXTRA_SAN_ID, s.getId());
        startActivity(i);
    }

    private void moCoSo(long coSoId) {
        Intent i = new Intent(requireContext(), KhachCoSoActivity.class);
        i.putExtra(KhachCoSoActivity.EXTRA_CO_SO_ID, coSoId);
        startActivity(i);
    }
}
