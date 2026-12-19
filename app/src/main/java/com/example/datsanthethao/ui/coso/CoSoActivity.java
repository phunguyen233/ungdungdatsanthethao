package com.example.datsanthethao.ui.coso;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.CoSoDAO;
import com.example.datsanthethao.model.CoSo;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputLayout;

import androidx.appcompat.app.AlertDialog;

/**
 * Cơ sở của tôi (chủ sân): xem trạng thái duyệt + lý do, thêm / sửa cơ sở, tạm ngừng nhận khách.
 * Cơ sở mới hoặc bị từ chối rồi sửa lại sẽ chờ Super Admin duyệt.
 */
public class CoSoActivity extends BaseActivity {

    private RecyclerView rv;
    private SwipeRefreshLayout lamMoi;
    private View khungTrong;
    private CoSoDAO dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_danh_muc_san); // dùng lại khung danh sách + nút thêm
        datTieuDe("Cơ sở của tôi", true);
        dao = new CoSoDAO(this);
        ((TextView) findViewById(R.id.tvMoTaDanhMuc)).setText(
                "Khách chỉ thấy sân của cơ sở đã được quản trị Booking Sport duyệt và không tạm ngừng.");
        ExtendedFloatingActionButton fab = findViewById(R.id.fabThemDanhMuc);
        fab.setText("Thêm cơ sở");
        fab.setOnClickListener(v -> moHopThoai(null));

        rv = findViewById(R.id.rvDanhMuc);
        lamMoi = findViewById(R.id.lamMoiDanhMuc);
        khungTrong = findViewById(R.id.khungTrong);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(KhungXuong.adapter(3));
        lamMoi.setColorSchemeColors(UiUtils.mau(this, R.color.xanh_chinh));
        lamMoi.setOnRefreshListener(this::tai);
        tai();
    }

    private void tai() {
        ChayNen.chay(this, dao::layCuaToi, ds -> {
            lamMoi.setRefreshing(false);
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_san,
                    "Chưa có cơ sở nào", "Bấm \"Thêm cơ sở\" để đưa cơ sở của bạn lên Booking Sport");
            KhungXuong.ganDuLieu(rv, new CoSoAdapter(ds, this::ganNut));
        }, loi -> {
            lamMoi.setRefreshing(false);
            thongBao(loi);
        });
    }

    private void ganNut(CoSoAdapter.VH h, CoSo c) {
        h.tvPhu.setText(c.getSoSan() + " sân" + (c.getSdt().isEmpty() ? "" : " · " + c.getSdt())
                + (Constants.CO_SO_CHO_DUYET.equals(c.getTrangThai()) ? "\nĐang chờ quản trị duyệt" : ""));
        h.itemView.setOnClickListener(v -> moHopThoai(c));
        if (Constants.CO_SO_DA_DUYET.equals(c.getTrangThai())) {
            h.swTamNgung.setVisibility(View.VISIBLE);
            h.swTamNgung.setChecked(c.isTamNgung());
            h.swTamNgung.setOnCheckedChangeListener((b, chon) -> ChayNen.chay(this, () -> dao.tamNgung(c.getId(), chon),
                    moi -> {
                        thongBaoNhe(chon ? "Đã tạm ngừng: khách không thấy sân của cơ sở này" : "Cơ sở đã mở lại cho khách");
                        tai();
                    }, loi -> {
                        thongBao(loi);
                        tai();
                    }));
        }
        if (!Constants.CO_SO_BI_KHOA.equals(c.getTrangThai())) {
            h.btnChinh.setVisibility(View.VISIBLE);
            h.btnChinh.setText(Constants.CO_SO_TU_CHOI.equals(c.getTrangThai()) ? "Sửa & gửi duyệt lại" : "Sửa");
            h.btnChinh.setOnClickListener(v -> moHopThoai(c));
        }
    }

    private void moHopThoai(CoSo c) {
        if (c != null && Constants.CO_SO_BI_KHOA.equals(c.getTrangThai())) {
            thongBaoNhe("Cơ sở đang bị khoá. Liên hệ quản trị Booking Sport.");
            return;
        }
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_co_so, null, false);
        TextInputLayout tilTen = v.findViewById(R.id.tilTenCoSo);
        TextInputLayout tilDiaChi = v.findViewById(R.id.tilDiaChiCoSo);
        TextInputLayout tilSdt = v.findViewById(R.id.tilSdtCoSo);
        TextInputLayout tilMoTa = v.findViewById(R.id.tilMoTaCoSo);
        KiemTra.xoaLoiKhiGo(tilTen, tilDiaChi, tilSdt);
        if (c != null) {
            tilTen.getEditText().setText(c.getTen());
            tilDiaChi.getEditText().setText(c.getDiaChi());
            tilSdt.getEditText().setText(c.getSdt());
            tilMoTa.getEditText().setText(c.getMoTa());
        }
        AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle(c == null ? "Thêm cơ sở" : "Sửa cơ sở")
                .setMessage(c == null ? "Cơ sở mới cần quản trị duyệt trước khi khách thấy." :
                        Constants.CO_SO_TU_CHOI.equals(c.getTrangThai()) ? "Lưu xong cơ sở sẽ được gửi duyệt lại." : null)
                .setView(v)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Huỷ", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String ten = KiemTra.chu(tilTen);
            String diaChi = KiemTra.chu(tilDiaChi);
            String sdt = KiemTra.chu(tilSdt);
            if (ten.isEmpty()) {
                KiemTra.baoLoi(tilTen, "Nhập tên cơ sở");
                return;
            }
            if (diaChi.isEmpty()) {
                KiemTra.baoLoi(tilDiaChi, "Nhập địa chỉ");
                return;
            }
            if (!sdt.isEmpty() && !KiemTra.laSdt(sdt)) {
                KiemTra.baoLoi(tilSdt, "Số điện thoại gồm 10 số, bắt đầu bằng 0");
                return;
            }
            CoSo moi = c == null ? new CoSo() : c;
            moi.setTen(ten);
            moi.setDiaChi(diaChi);
            moi.setSdt(sdt);
            moi.setMoTa(KiemTra.chu(tilMoTa));
            b.setEnabled(false);
            ChayNen.chay(this, () -> c == null ? dao.them(moi) : dao.sua(moi), kq -> {
                d.dismiss();
                thongBao(c == null ? "Đã gửi cơ sở mới chờ duyệt" : "Đã lưu cơ sở");
                tai();
            }, loi -> {
                b.setEnabled(true);
                thongBao(loi);
            });
        }));
        d.show();
    }
}
