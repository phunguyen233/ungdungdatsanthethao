package com.example.datsanthethao.ui.chusan.coso;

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
import com.example.datsanthethao.common.ViTri;
import com.example.datsanthethao.data.CoSoDAO;
import com.example.datsanthethao.model.CoSo;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputLayout;

import androidx.appcompat.app.AlertDialog;

/**
 * Cơ sở của tôi (chủ sân): một chủ sân có bao nhiêu cơ sở cũng được, ở nhiều nơi.
 * Thêm / sửa cơ sở (kèm vị trí để khách tìm "sân gần nhất"), tạm ngừng nhận khách.
 * Cơ sở không cần duyệt riêng: khách thấy sân khi tài khoản chủ sân đã được Super Admin duyệt.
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
                "Bạn có thể thêm nhiều cơ sở ở nhiều nơi. Ghim vị trí để khách ở gần tìm thấy sân của bạn.");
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
                + " · cọc " + c.getPhanTramCoc() + "%"
                + (c.coViTri() ? " · đã ghim vị trí" : "\nChưa ghim vị trí: khách tìm \"gần nhất\" sẽ không thấy khoảng cách")
                + (Constants.CHU_TU_CHOI.equals(c.getTrangThaiChu())
                        ? "\nTài khoản chủ sân bị từ chối: khách không thấy cơ sở này. Sửa thông tin rồi liên hệ quản trị viên."
                        : c.chuChuaDuyet() ? "\nĐang chờ quản trị viên duyệt tài khoản: duyệt xong khách mới thấy cơ sở này." : ""));
        h.itemView.setOnClickListener(v -> moHopThoai(c));
        h.btnChinh.setVisibility(View.VISIBLE);
        h.btnChinh.setText("Sửa");
        h.btnChinh.setOnClickListener(v -> moHopThoai(c));
        // Chưa duyệt / bị khoá: không bật tắt "tạm ngừng" (khách vốn chưa thấy)
        if (c.chuChuaDuyet() || Constants.CO_SO_BI_KHOA.equals(c.getTrangThai())) return;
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

    // ===== Thêm / sửa cơ sở (kèm vị trí trên bản đồ) =====

    /** Vị trí vừa lấy bằng "Tôi đang ở đây" trong hộp thoại đang mở (null = chưa bấm). */
    private double[] viTriMoi;
    private TextView tvViTriDangMo;
    private com.google.android.material.button.MaterialButton btnViTriDangMo;

    private final androidx.activity.result.ActivityResultLauncher<String[]> xinQuyenViTri =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                    kq -> {
                        if (ViTri.coQuyen(this)) layViTriHienTai();
                        else thongBaoNhe("Cần quyền vị trí để ghim cơ sở. App sẽ tự tìm theo địa chỉ khi lưu.");
                    });

    private void layViTriHienTai() {
        if (btnViTriDangMo == null) return;
        btnViTriDangMo.setEnabled(false);
        tvViTriDangMo.setText("Đang lấy vị trí…");
        ViTri.layHienTai(this, vt -> {
            if (btnViTriDangMo == null) return;
            btnViTriDangMo.setEnabled(true);
            if (vt == null) {
                tvViTriDangMo.setText("Không lấy được vị trí. Hãy bật định vị rồi thử lại, hoặc để app tìm theo địa chỉ.");
                return;
            }
            viTriMoi = vt;
            tvViTriDangMo.setText("Đã ghim vị trí hiện tại của bạn (" + toaDo(vt[0], vt[1]) + ")");
        });
    }

    private static String toaDo(double vi, double kinh) {
        return String.format(java.util.Locale.US, "%.5f, %.5f", vi, kinh);
    }

    private void moHopThoai(CoSo c) {
        if (c != null && Constants.CO_SO_BI_KHOA.equals(c.getTrangThai())) {
            thongBaoNhe("Cơ sở đang bị khoá" + (c.getLyDo() == null ? "" : " (" + c.getLyDo() + ")")
                    + ". Liên hệ quản trị Booking Sport.");
            return;
        }
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_co_so, null, false);
        TextInputLayout tilTen = v.findViewById(R.id.tilTenCoSo);
        TextInputLayout tilDiaChi = v.findViewById(R.id.tilDiaChiCoSo);
        TextInputLayout tilSdt = v.findViewById(R.id.tilSdtCoSo);
        TextInputLayout tilMoTa = v.findViewById(R.id.tilMoTaCoSo);
        TextInputLayout tilCoc = v.findViewById(R.id.tilPhanTramCoc);
        tilCoc.getEditText().setText(String.valueOf(c == null ? 30 : c.getPhanTramCoc()));
        KiemTra.xoaLoiKhiGo(tilTen, tilDiaChi, tilSdt, tilCoc);
        viTriMoi = null;
        tvViTriDangMo = v.findViewById(R.id.tvViTri);
        btnViTriDangMo = v.findViewById(R.id.btnLayViTri);
        if (c != null) {
            tilTen.getEditText().setText(c.getTen());
            tilDiaChi.getEditText().setText(c.getDiaChi());
            tilSdt.getEditText().setText(c.getSdt());
            tilMoTa.getEditText().setText(c.getMoTa());
            if (c.coViTri()) {
                tvViTriDangMo.setText("Đã ghim (" + toaDo(c.getViDo(), c.getKinhDo()) + "). Đổi địa chỉ thì app tìm lại theo địa chỉ mới.");
            }
        }
        btnViTriDangMo.setOnClickListener(x -> {
            if (ViTri.coQuyen(this)) layViTriHienTai();
            else xinQuyenViTri.launch(ViTri.QUYEN);
        });
        AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle(c == null ? "Thêm cơ sở" : "Sửa cơ sở")
                .setMessage(c == null ? "Cơ sở mới hoạt động ngay, không cần chờ duyệt." : null)
                .setView(v)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Huỷ", null)
                .create();
        d.setOnDismissListener(x -> {
            tvViTriDangMo = null;
            btnViTriDangMo = null;
        });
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
            int coc;
            try {
                coc = Integer.parseInt(KiemTra.chu(tilCoc));
            } catch (NumberFormatException e) {
                coc = -1;
            }
            if (coc < 0 || coc > 100) {
                KiemTra.baoLoi(tilCoc, "Nhập từ 0 đến 100");
                return;
            }
            CoSo moi = c == null ? new CoSo() : c;
            moi.setPhanTramCoc(coc);
            boolean doiDiaChi = c == null || !diaChi.equals(c.getDiaChi());
            moi.setTen(ten);
            moi.setDiaChi(diaChi);
            moi.setSdt(sdt);
            moi.setMoTa(KiemTra.chu(tilMoTa));
            double[] ghim = viTriMoi;
            b.setEnabled(false);
            ChayNen.chay(this, () -> {
                // Ưu tiên vị trí vừa ghim; không thì (cơ sở mới / đổi địa chỉ / chưa có vị trí) tìm theo địa chỉ
                double[] vt = ghim;
                if (vt == null && (doiDiaChi || !moi.coViTri())) vt = ViTri.timToaDo(this, diaChi);
                if (vt != null) moi.datViTri(vt[0], vt[1]);
                CoSo kq = c == null ? dao.them(moi) : dao.sua(moi);
                return kq;
            }, kq -> {
                d.dismiss();
                thongBao((c == null ? "Đã thêm cơ sở" : "Đã lưu cơ sở")
                        + (kq.coViTri() ? "" : ". Chưa xác định được vị trí: mở lại và bấm \"Tôi đang ở đây\" khi đang ở cơ sở."));
                tai();
            }, loi -> {
                b.setEnabled(true);
                thongBao(loi);
            });
        }));
        d.show();
    }
}
