package com.example.datsanthethao.ui.chung.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.model.San;

import java.util.List;

public class SanAdapter extends RecyclerView.Adapter<SanAdapter.SanViewHolder> {

    public interface OnSanClickListener {
        void onSanClick(San san);
    }

    private final Context context;
    private final List<San> dsSan;
    private final OnSanClickListener listener;

    /** Khách tìm sân: hiện tên cơ sở + địa chỉ, ẩn nhãn trạng thái (khách chỉ thấy sân đang mở). */
    private boolean cheDoKhach;

    public SanAdapter cheDoKhach() {
        cheDoKhach = true;
        return this;
    }

    public SanAdapter(Context context, List<San> dsSan, OnSanClickListener listener) {
        this.context = context;
        this.dsSan = dsSan;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_san, parent, false);
        return new SanViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SanViewHolder holder, int position) {
        San san = dsSan.get(position);

        holder.tvTenSan.setText(san.getTenSan());
        holder.tvLoaiSan.setText(san.getLoaiSan());
        String diaChi = san.getDiaChi();
        if (cheDoKhach) {
            String dc = diaChi != null && !diaChi.isEmpty() ? diaChi : san.getDiaChiCoSo();
            holder.tvLoaiSan.setText(san.getLoaiSan() + " · " + san.getTenCoSo());
            String chu = dc != null && !dc.isEmpty() ? dc : "Chưa có địa chỉ";
            Double kc = san.getKhoangCach();
            holder.tvDiaChi.setText(kc == null ? chu : com.example.datsanthethao.common.ViTri.dinhDang(kc) + " · " + chu);
        } else {
            holder.tvDiaChi.setText(diaChi != null && !diaChi.isEmpty() ? diaChi : "Chưa có địa chỉ");
        }
        holder.tvGiaThue.setText(FormatUtils.tien(san.getGiaThue()) + "/giờ");

        holder.tvTrangThai.setVisibility(cheDoKhach ? View.GONE : View.VISIBLE);
        UiUtils.toNhan(holder.tvTrangThai, Constants.tenTrangThaiSan(san.getTrangThai()),
                UiUtils.mauTrangThaiSan(san.getTrangThai()));

        // Ô icon theo loại sân
        int mau = UiUtils.mau(context, UiUtils.mauLoaiSan(san.getLoaiSan()));
        holder.khungIcon.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mauNhat(mau)));
        holder.ivLoai.setImageResource(UiUtils.iconLoaiSan(san.getLoaiSan()));
        holder.ivLoai.setImageTintList(ColorStateList.valueOf(mau));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSanClick(san);
            }
        });
    }

    @Override
    public int getItemCount() {
        return dsSan != null ? dsSan.size() : 0;
    }

    public static class SanViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenSan, tvLoaiSan, tvDiaChi, tvGiaThue, tvTrangThai;
        View khungIcon;
        ImageView ivLoai;

        SanViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenSan = itemView.findViewById(R.id.tvTenSan);
            tvLoaiSan = itemView.findViewById(R.id.tvLoaiSan);
            tvDiaChi = itemView.findViewById(R.id.tvDiaChi);
            tvGiaThue = itemView.findViewById(R.id.tvGiaThue);
            tvTrangThai = itemView.findViewById(R.id.tvTrangThai);
            khungIcon = itemView.findViewById(R.id.khungIcon);
            ivLoai = itemView.findViewById(R.id.ivLoai);
        }
    }
}
