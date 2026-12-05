package com.example.datsanthethao.ui.dondat;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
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

    public DonDatAdapter(Context context, List<DonDat> dsDon, OnDonClickListener listener) {
        this.context = context;
        this.dsDon = dsDon;
        this.listener = listener;
    }

    /** Màu nhãn của từng trạng thái đơn – dùng chung cho Danh sách đơn và Chi tiết đơn. */
    @ColorRes
    public static int mauTrangThai(String trangThai) {
        if (Constants.DON_CHO_XAC_NHAN.equals(trangThai)) return R.color.cam;
        if (Constants.DON_DA_XAC_NHAN.equals(trangThai)) return R.color.xanh_duong;
        if (Constants.DON_DA_HUY.equals(trangThai)) return R.color.mau_do;
        return R.color.xanh_chinh; // hoàn thành
    }

    /** Ghi chữ + tô màu nhãn trạng thái. */
    public static void ganNhanTrangThai(TextView tv, String trangThai) {
        tv.setText(Constants.tenTrangThaiDon(trangThai));
        tv.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(tv.getContext(), mauTrangThai(trangThai))));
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

        holder.tvMaDon.setText("#" + don.getId());
        holder.tvTenSan.setText(don.getTenSan());
        holder.tvThoiGian.setText(FormatUtils.ngayDbSangVn(don.getNgayDat())
                + " · " + don.getGioBatDau() + "–" + don.getGioKetThuc());
        holder.tvKhachHang.setText(don.getTenKhach() + " · " + don.getSdtKhach());
        holder.tvTongTien.setText(FormatUtils.tien(don.getTongTien()));
        ganNhanTrangThai(holder.tvTrangThai, don.getTrangThai());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDonClick(don);
            }
        });
    }

    @Override
    public int getItemCount() {
        return dsDon != null ? dsDon.size() : 0;
    }

    static class DonViewHolder extends RecyclerView.ViewHolder {
        TextView tvMaDon, tvTrangThai, tvTenSan, tvThoiGian, tvKhachHang, tvTongTien;

        DonViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMaDon = itemView.findViewById(R.id.tvMaDon);
            tvTrangThai = itemView.findViewById(R.id.tvTrangThai);
            tvTenSan = itemView.findViewById(R.id.tvTenSan);
            tvThoiGian = itemView.findViewById(R.id.tvThoiGian);
            tvKhachHang = itemView.findViewById(R.id.tvKhachHang);
            tvTongTien = itemView.findViewById(R.id.tvTongTien);
        }
    }
}
