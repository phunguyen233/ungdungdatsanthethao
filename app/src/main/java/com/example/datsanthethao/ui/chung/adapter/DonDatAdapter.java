package com.example.datsanthethao.ui.chung.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.model.DonDat;

import java.util.List;

/**
 * NGƯỜI 3 – Adapter hiển thị danh sách đơn đặt (layout item_don_dat.xml).
 */
public class DonDatAdapter extends RecyclerView.Adapter<DonDatAdapter.DonViewHolder> {

    public interface OnDonClickListener {
        void onDonClick(DonDat don);
    }

    private final Context context;
    private final List<DonDat> dsDon;
    private final OnDonClickListener listener;

    /** Khách xem đơn của mình: dòng phụ là cơ sở thay vì tên khách. */
    private boolean cheDoKhach;

    public DonDatAdapter cheDoKhach() {
        cheDoKhach = true;
        return this;
    }

    public DonDatAdapter(Context context, List<DonDat> dsDon, OnDonClickListener listener) {
        this.context = context;
        this.dsDon = dsDon;
        this.listener = listener;
    }

    /** Màu nhãn của từng trạng thái đơn – dùng chung cho Danh sách đơn và Chi tiết đơn. */
    @ColorRes
    public static int mauTrangThai(String trangThai) {
        return UiUtils.mauTrangThaiDon(trangThai);
    }

    /** Ghi chữ + tô màu nhãn trạng thái. */
    public static void ganNhanTrangThai(TextView tv, String trangThai) {
        UiUtils.toNhan(tv, Constants.tenTrangThaiDon(trangThai), mauTrangThai(trangThai));
    }

    @NonNull
    @Override
    public DonViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_don_dat, parent, false);
        return new DonViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DonViewHolder holder, int position) {
        DonDat don = dsDon.get(position);

        holder.tvMaDon.setText("Mã đơn #" + don.getId() + " · " + don.getLoaiSan());
        holder.tvTenSan.setText(don.getTenSan());
        holder.tvThoiGian.setText(nhanNgay(don.getNgayDat()) + " · "
                + don.getGioBatDau() + " – " + don.getGioKetThuc());
        if (cheDoKhach) {
            holder.tvKhachHang.setText(don.getTenCoSo() == null ? "" : don.getTenCoSo());
        } else {
            holder.tvKhachHang.setText(don.getTenKhach() + " · " + don.getSdtKhach()
                    + (don.datQuaApp() ? " · đặt qua app" : ""));
        }
        holder.tvTongTien.setText(FormatUtils.tien(don.getTongTien()));
        ganNhanTrangThai(holder.tvTrangThai, don.getTrangThai());

        int mau = UiUtils.mau(context, UiUtils.mauLoaiSan(don.getLoaiSan()));
        holder.khungIcon.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        holder.ivLoai.setImageResource(UiUtils.iconLoaiSan(don.getLoaiSan()));
        holder.ivLoai.setImageTintList(ColorStateList.valueOf(mau));

        // Đơn đã huỷ: làm mờ để dễ phân biệt
        holder.itemView.setAlpha(Constants.DON_DA_HUY.equals(don.getTrangThai())
                || Constants.DON_TU_CHOI.equals(don.getTrangThai()) ? 0.6f : 1f);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDonClick(don);
            }
        });
    }

    /** "Hôm nay" / "Ngày mai" / "Hôm qua" / "Thứ hai, 14/12/2026" */
    public static String nhanNgay(String ngayDb) {
        if (ngayDb.equals(FormatUtils.homNay())) return "Hôm nay, " + FormatUtils.ngayDbSangVn(ngayDb);
        if (ngayDb.equals(FormatUtils.ngayCachHomNay(1))) return "Ngày mai, " + FormatUtils.ngayDbSangVn(ngayDb);
        if (ngayDb.equals(FormatUtils.ngayCachHomNay(-1))) return "Hôm qua, " + FormatUtils.ngayDbSangVn(ngayDb);
        return UiUtils.thu(UiUtils.ngayDbSangLich(ngayDb)) + ", " + FormatUtils.ngayDbSangVn(ngayDb);
    }

    @Override
    public int getItemCount() {
        return dsDon != null ? dsDon.size() : 0;
    }

    static class DonViewHolder extends RecyclerView.ViewHolder {
        TextView tvMaDon, tvTrangThai, tvTenSan, tvThoiGian, tvKhachHang, tvTongTien;
        View khungIcon;
        ImageView ivLoai;

        DonViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMaDon = itemView.findViewById(R.id.tvMaDon);
            tvTrangThai = itemView.findViewById(R.id.tvTrangThai);
            tvTenSan = itemView.findViewById(R.id.tvTenSan);
            tvThoiGian = itemView.findViewById(R.id.tvThoiGian);
            tvKhachHang = itemView.findViewById(R.id.tvKhachHang);
            tvTongTien = itemView.findViewById(R.id.tvTongTien);
            khungIcon = itemView.findViewById(R.id.khungIcon);
            ivLoai = itemView.findViewById(R.id.ivLoai);
        }
    }
}
