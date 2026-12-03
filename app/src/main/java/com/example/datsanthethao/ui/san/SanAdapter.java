package com.example.datsanthethao.ui.san;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.model.San;

import java.util.List;

public class SanAdapter extends RecyclerView.Adapter<SanAdapter.SanViewHolder> {

    public interface OnSanClickListener {
        void onSanClick(San san);
    }

    private final Context context;
    private final List<San> dsSan;
    private final OnSanClickListener listener;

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
        holder.tvDiaChi.setText(san.getDiaChi() != null ? san.getDiaChi() : "");
        holder.tvGiaThue.setText(FormatUtils.tien(san.getGiaThue()) + "/giờ");

        holder.tvTrangThai.setText(Constants.tenTrangThaiSan(san.getTrangThai()));
        int mauRes = Constants.SAN_HOAT_DONG.equals(san.getTrangThai())
                ? R.color.xanh_chinh
                : R.color.cam;
        holder.tvTrangThai.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(context, mauRes)));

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

    static class SanViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenSan, tvLoaiSan, tvDiaChi, tvGiaThue, tvTrangThai;

        SanViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenSan = itemView.findViewById(R.id.tvTenSan);
            tvLoaiSan = itemView.findViewById(R.id.tvLoaiSan);
            tvDiaChi = itemView.findViewById(R.id.tvDiaChi);
            tvGiaThue = itemView.findViewById(R.id.tvGiaThue);
            tvTrangThai = itemView.findViewById(R.id.tvTrangThai);
        }
    }
}