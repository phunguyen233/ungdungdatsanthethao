package com.example.datsanthethao.ui.quantri;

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
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.QuanTriDAO;
import com.example.datsanthethao.model.TaiKhoan;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Super Admin – danh sách khách hàng / chủ sân, khoá và mở khoá tài khoản. */
public class QtTaiKhoanFragment extends BaseFragment {

    private QuanTriDAO dao;
    private SwipeRefreshLayout keo;
    private RecyclerView rv;
    private View khungTrong;
    private TextView tvDem;
    private ChipGroup nhomLoc;
    private EditText edtTim;
    private String loc; // null = tất cả
    private int lanTai;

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
        ((TextView) v.findViewById(R.id.tvTieuDe)).setText("Người dùng");
        tvDem = v.findViewById(R.id.tvDem);
        keo = v.findViewById(R.id.lamMoi);
        ganKeoLamMoi(keo);
        rv = v.findViewById(R.id.rvDanhSach);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        khungTrong = v.findViewById(R.id.khungTrong);
        nhomLoc = v.findViewById(R.id.nhomLoc);
        edtTim = OTimKiem.gan(v.findViewById(R.id.oTimKiem), "Tên, số điện thoại hoặc email", this::lamMoi);
        chip("Tất cả", null);
        chip("Khách hàng", Constants.VAI_TRO_KHACH);
        chip("Chủ sân", Constants.VAI_TRO_QUAN_LY);
    }

    private void chip(String chu, String ma) {
        Chip c = new Chip(requireContext());
        c.setText(chu);
        c.setCheckable(true);
        c.setCheckedIconVisible(false);
        c.setChecked(ma == null);
        c.setOnClickListener(x -> {
            loc = ma;
            lamMoi();
        });
        nhomLoc.addView(c);
    }

    @Override
    protected void lamMoi() {
        if (rv == null) return;
        String vt = loc, tu = edtTim.getText().toString();
        int lan = ++lanTai;
        if (rv.getAdapter() == null) rv.setAdapter(KhungXuong.adapter(5));
        ChayNen.chay(this, () -> dao.dsTaiKhoan(vt, tu), ds -> {
            if (lan != lanTai) return;
            keo.setRefreshing(false);
            int khoa = 0;
            for (TaiKhoan t : ds) if (t.isBiKhoa()) khoa++;
            tvDem.setText(ds.size() + " tài khoản" + (khoa > 0 ? " · " + khoa + " bị khoá" : ""));
            KhungXuong.ganDuLieu(rv, new Adapter(ds));
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_nhom, "Không có tài khoản phù hợp", "Thử từ khoá khác");
        }, loi -> loiTai(keo, loi));
    }

    private void doiKhoa(TaiKhoan t) {
        boolean khoa = !t.isBiKhoa();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle((khoa ? "Khoá " : "Mở khoá ") + t.getHoTen() + "?")
                .setMessage(khoa ? "Tài khoản sẽ bị đăng xuất và không đăng nhập được. "
                        + (Constants.VAI_TRO_KHACH.equals(t.getVaiTro()) ? "" : "Sân của chủ sân này sẽ ẩn với khách.")
                        : "Tài khoản sẽ đăng nhập và dùng lại bình thường.")
                .setPositiveButton(khoa ? "Khoá" : "Mở khoá", (d, w) -> ChayNen.chay(this,
                        () -> dao.khoaTaiKhoan(t.getId(), khoa), kq -> {
                            thongBao(khoa ? "Đã khoá " + t.getHoTen() : "Đã mở khoá " + t.getHoTen());
                            lamMoi();
                        }, this::thongBao))
                .setNegativeButton("Huỷ", null)
                .show();
    }

    /** Dùng lại item_co_so: tên, liên hệ, nhãn vai trò / bị khoá, nút khoá. */
    private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<TaiKhoan> ds;

        Adapter(List<TaiKhoan> ds) {
            this.ds = ds;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new RecyclerView.ViewHolder(LayoutInflater.from(p.getContext()).inflate(R.layout.item_co_so, p, false)) { };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int i) {
            TaiKhoan t = ds.get(i);
            View v = h.itemView;
            boolean khach = Constants.VAI_TRO_KHACH.equals(t.getVaiTro());
            android.widget.ImageView iv = v.findViewById(R.id.ivIcon);
            iv.setImageResource(khach ? R.drawable.ic_person : R.drawable.ic_shield);
            UiUtils.toIcon(iv, t.isBiKhoa() ? R.color.mau_do : khach ? R.color.xanh_duong : R.color.tim);
            ((TextView) v.findViewById(R.id.tvTen)).setText(t.getHoTen());
            ((TextView) v.findViewById(R.id.tvDiaChi)).setText(t.getSdt() + (t.getEmail() == null ? "" : " · " + t.getEmail()));
            UiUtils.toNhan(v.findViewById(R.id.tvTrangThai), t.isBiKhoa() ? "Bị khoá" : Constants.tenVaiTro(t.getVaiTro()),
                    t.isBiKhoa() ? R.color.mau_do : khach ? R.color.xanh_duong : R.color.tim);
            ((TextView) v.findViewById(R.id.tvPhu)).setText(khach ? t.getSoDonDat() + " đơn đã đặt qua app"
                    : t.getSoCoSo() + " cơ sở");
            v.findViewById(R.id.tvLyDo).setVisibility(View.GONE);
            com.google.android.material.button.MaterialButton b = v.findViewById(R.id.btnChinh);
            b.setVisibility(View.VISIBLE);
            b.setText(t.isBiKhoa() ? "Mở khoá" : "Khoá tài khoản");
            b.setTextColor(UiUtils.mau(requireContext(), t.isBiKhoa() ? R.color.xanh_chinh : R.color.mau_do));
            b.setOnClickListener(x -> doiKhoa(t));
        }

        @Override
        public int getItemCount() {
            return ds.size();
        }
    }
}
