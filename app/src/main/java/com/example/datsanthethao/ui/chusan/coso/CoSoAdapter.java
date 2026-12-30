package com.example.datsanthethao.ui.chusan.coso;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.model.CoSo;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.List;

/** Danh sách thẻ dùng chung: Cơ sở của tôi (chủ sân); màn Chủ sân của Super Admin dùng lại VH. Phần nút do màn gọi tự gắn. */
public class CoSoAdapter extends RecyclerView.Adapter<CoSoAdapter.VH> {

    public interface GanThem {
        void gan(VH h, CoSo c);
    }

    private final List<CoSo> ds;
    private final GanThem ganThem;

    public CoSoAdapter(List<CoSo> ds, GanThem ganThem) {
        this.ds = ds;
        this.ganThem = ganThem;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_co_so, p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        CoSo c = ds.get(i);
        h.tvTen.setText(c.getTen());
        h.tvDiaChi.setText(c.getDiaChi().isEmpty() ? "Chưa có địa chỉ" : c.getDiaChi());
        String tt = c.getTrangThai();
        String lyDo = null;
        if (c.chuChuaDuyet()) {
            // Tài khoản chủ sân chưa được Super Admin duyệt: mọi cơ sở "Chờ duyệt" / "Bị từ chối"
            String ttChu = c.getTrangThaiChu();
            UiUtils.toNhan(h.tvTrangThai, Constants.tenTrangThaiChu(ttChu), UiUtils.mauTrangThaiChu(ttChu));
            UiUtils.toIcon(h.ivIcon, UiUtils.mauTrangThaiChu(ttChu));
            if (Constants.CHU_TU_CHOI.equals(ttChu)) lyDo = c.getLyDoChu();
        } else {
            boolean tamNgung = !Constants.CO_SO_BI_KHOA.equals(tt) && c.isTamNgung();
            UiUtils.toNhan(h.tvTrangThai, tamNgung ? "Tạm ngừng" : Constants.tenTrangThaiCoSo(tt),
                    tamNgung ? R.color.chu_phu : UiUtils.mauTrangThaiCoSo(tt));
            UiUtils.toIcon(h.ivIcon, tamNgung ? R.color.chu_phu : UiUtils.mauTrangThaiCoSo(tt));
            if (Constants.CO_SO_BI_KHOA.equals(tt)) lyDo = c.getLyDo();
        }
        boolean coLyDo = lyDo != null && !lyDo.isEmpty();
        h.tvLyDo.setVisibility(coLyDo ? View.VISIBLE : View.GONE);
        if (coLyDo) h.tvLyDo.setText("Lý do: " + lyDo);
        h.swTamNgung.setOnCheckedChangeListener(null);
        h.swTamNgung.setVisibility(View.GONE);
        h.btnPhu.setVisibility(View.GONE);
        h.btnChinh.setVisibility(View.GONE);
        h.itemView.setOnClickListener(null);
        ganThem.gan(h, c);
    }

    @Override
    public int getItemCount() {
        return ds.size();
    }

    public static class VH extends RecyclerView.ViewHolder {
        public final ImageView ivIcon;
        public final TextView tvTen, tvDiaChi, tvTrangThai, tvPhu, tvLyDo;
        public final MaterialSwitch swTamNgung;
        public final MaterialButton btnPhu, btnChinh;

        public VH(View v) {
            super(v);
            ivIcon = v.findViewById(R.id.ivIcon);
            tvTen = v.findViewById(R.id.tvTen);
            tvDiaChi = v.findViewById(R.id.tvDiaChi);
            tvTrangThai = v.findViewById(R.id.tvTrangThai);
            tvPhu = v.findViewById(R.id.tvPhu);
            tvLyDo = v.findViewById(R.id.tvLyDo);
            swTamNgung = v.findViewById(R.id.swTamNgung);
            btnPhu = v.findViewById(R.id.btnPhu);
            btnChinh = v.findViewById(R.id.btnChinh);
        }
    }
}
