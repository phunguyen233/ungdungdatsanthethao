package com.example.datsanthethao.ui.chusan.khachquen;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.data.KhachDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.model.Khach;
import com.example.datsanthethao.ui.chung.adapter.DonDatAdapter;
import com.example.datsanthethao.ui.chusan.dondat.ChiTietDonActivity;
import com.example.datsanthethao.ui.chusan.dondat.DatSanActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * KHÁCH HÀNG – danh sách khách quen gom từ các đơn (theo SĐT): số lần đặt, tổng chi, còn nợ.
 * Chạm 1 khách: gọi điện, tạo lịch đặt (điền sẵn tên + SĐT), xem lịch sử đặt.
 */
public class KhachQuenActivity extends BaseActivity {

    private RecyclerView rvKhach;
    private SwipeRefreshLayout lamMoi;
    private TextView tvDemKhach;
    private View khungTrong;
    private EditText edtTim;
    private KhachDAO khachDAO;
    private DonDatDAO donDatDAO;
    private int lanTai = 0;
    private final Handler hoan = new Handler(Looper.getMainLooper());
    private final Runnable taiLai = this::tai;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_khach_hang);
        datTieuDe("Khách hàng", true);
        khachDAO = new KhachDAO(this);
        donDatDAO = new DonDatDAO(this);

        rvKhach = findViewById(R.id.rvKhach);
        lamMoi = findViewById(R.id.lamMoiKhach);
        tvDemKhach = findViewById(R.id.tvDemKhach);
        khungTrong = findViewById(R.id.khungTrong);
        rvKhach.setLayoutManager(new LinearLayoutManager(this));
        rvKhach.setAdapter(KhungXuong.adapter(6));
        lamMoi.setColorSchemeColors(UiUtils.mau(this, R.color.xanh_chinh));
        lamMoi.setOnRefreshListener(this::tai);
        // Gõ tìm kiếm: chờ 300ms sau lần gõ cuối mới gọi máy chủ
        edtTim = OTimKiem.gan(findViewById(R.id.oTimKiem), "Tìm tên hoặc SĐT khách", () -> {
            hoan.removeCallbacks(taiLai);
            hoan.postDelayed(taiLai, 300);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        tai();
    }

    private void tai() {
        String tuKhoa = edtTim.getText().toString();
        int lan = ++lanTai;
        ChayNen.chay(this, () -> khachDAO.timKiem(tuKhoa), ds -> {
            if (lan != lanTai) return;
            lamMoi.setRefreshing(false);
            tvDemKhach.setText(ds.size() + " khách" + (tuKhoa.trim().isEmpty() ? " đã từng đặt sân" : " khớp tìm kiếm"));
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_nhom,
                    tuKhoa.trim().isEmpty() ? "Chưa có khách nào" : "Không tìm thấy khách",
                    tuKhoa.trim().isEmpty() ? "Khách sẽ tự có ở đây sau lần đặt sân đầu tiên" : "Thử tìm bằng tên hoặc số khác");
            KhungXuong.ganDuLieu(rvKhach, new KhachAdapter(ds));
        }, loi -> {
            lamMoi.setRefreshing(false);
            thongBao(loi);
        });
    }

    private class KhachAdapter extends RecyclerView.Adapter<KhachAdapter.VH> {
        private final List<Khach> ds;

        KhachAdapter(List<Khach> ds) {
            this.ds = ds;
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvAvatar, tvTen, tvSdt, tvLanCuoi, tvSoDon, tvTongChi, tvConNo;

            VH(View v) {
                super(v);
                tvAvatar = v.findViewById(R.id.tvAvatar);
                tvTen = v.findViewById(R.id.tvTen);
                tvSdt = v.findViewById(R.id.tvSdt);
                tvLanCuoi = v.findViewById(R.id.tvLanCuoi);
                tvSoDon = v.findViewById(R.id.tvSoDon);
                tvTongChi = v.findViewById(R.id.tvTongChi);
                tvConNo = v.findViewById(R.id.tvConNo);
            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_khach, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int i) {
            Khach k = ds.get(i);
            h.tvAvatar.setText(UiUtils.chuCaiDau(k.tenKhach));
            h.tvTen.setText(k.tenKhach);
            h.tvSdt.setText(k.sdt);
            h.tvLanCuoi.setText("Lần gần nhất: " + DonDatAdapter.nhanNgay(k.lanCuoi));
            h.tvSoDon.setText(k.soDon + " lần đặt");
            h.tvTongChi.setText(FormatUtils.tien(k.tongChi));
            h.tvConNo.setVisibility(k.conNo > 0 ? View.VISIBLE : View.GONE);
            h.tvConNo.setText("Còn nợ " + FormatUtils.tien(k.conNo));
            h.itemView.setOnClickListener(v -> moKhach(k));
        }

        @Override
        public int getItemCount() {
            return ds.size();
        }
    }

    private void moKhach(Khach k) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_khach, null);
        ((TextView) v.findViewById(R.id.tvTen)).setText(k.tenKhach);
        ((TextView) v.findViewById(R.id.tvTomTat)).setText(k.sdt + " · " + k.soDon + " lần đặt"
                + (k.soDonHuy > 0 ? " (huỷ " + k.soDonHuy + ")" : "") + " · đã chi " + FormatUtils.tien(k.tongChi)
                + (k.conNo > 0 ? "\nCòn nợ " + FormatUtils.tien(k.conNo) : ""));
        v.findViewById(R.id.btnGoi).setOnClickListener(x -> {
            try {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + k.sdt)));
            } catch (ActivityNotFoundException e) {
                thongBao("Máy không hỗ trợ gọi điện");
            }
        });
        v.findViewById(R.id.btnTaoLich).setOnClickListener(x -> {
            sheet.dismiss();
            Intent i = new Intent(this, DatSanActivity.class);
            i.putExtra(Constants.EXTRA_TEN_KHACH, k.tenKhach);
            i.putExtra(Constants.EXTRA_SDT_KHACH, k.sdt);
            startActivity(i);
        });

        LinearLayout dsDon = v.findViewById(R.id.dsDon);
        TextView tvDangTai = v.findViewById(R.id.tvDangTai);
        ChayNen.chay(this, () -> donDatDAO.layTheoSdt(k.sdt), dons -> {
            tvDangTai.setVisibility(View.GONE);
            List<DonDat> hien = new ArrayList<>(dons.subList(0, Math.min(20, dons.size())));
            for (DonDat d : hien) dsDon.addView(dongDon(dsDon, d, sheet));
        }, loi -> tvDangTai.setText(loi));

        sheet.setContentView(v);
        sheet.show();
    }

    /** 1 dòng đơn trong lịch sử của khách: ngày giờ · sân · trạng thái · tiền. */
    private View dongDon(ViewGroup cha, DonDat d, BottomSheetDialog sheet) {
        View dong = getLayoutInflater().inflate(R.layout.item_dong_thong_tin, cha, false);
        ((android.widget.ImageView) dong.findViewById(R.id.ivIcon)).setImageResource(UiUtils.iconLoaiSan(d.getLoaiSan()));
        ((TextView) dong.findViewById(R.id.tvNhan)).setText(DonDatAdapter.nhanNgay(d.getNgayDat()) + "\n"
                + d.getGioBatDau() + "–" + d.getGioKetThuc() + " · " + d.getTenSan());
        TextView gt = dong.findViewById(R.id.tvGiaTri);
        gt.setText(Constants.tenTrangThaiDon(d.getTrangThai()) + "\n" + FormatUtils.tien(d.getTongTien()));
        gt.setTextColor(UiUtils.mau(this, UiUtils.mauTrangThaiDon(d.getTrangThai())));
        dong.setBackgroundResource(android.R.drawable.list_selector_background);
        dong.setOnClickListener(x -> {
            sheet.dismiss();
            Intent i = new Intent(this, ChiTietDonActivity.class);
            i.putExtra(Constants.EXTRA_DON_ID, d.getId());
            startActivity(i);
        });
        return dong;
    }
}
