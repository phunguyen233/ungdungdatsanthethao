package com.example.datsanthethao.ui.quantri.danhmuc;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.KhungXuong;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.OTimKiem;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DanhMucDAO;
import com.example.datsanthethao.model.DanhMucSan;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.function.Consumer;

/**
 * DANH MỤC SÂN – chủ sân tự quản lý các loại sân (thay cho danh sách viết cứng):
 * thêm, đổi tên/biểu tượng/màu, xoá danh mục không còn sân nào.
 */
public class DanhMucSanActivity extends BaseActivity {

    private RecyclerView rv;
    private SwipeRefreshLayout lamMoi;
    private View khungTrong;
    private DanhMucDAO dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_danh_muc_san);
        datTieuDe("Danh mục sân", true);
        dao = new DanhMucDAO(this);

        rv = findViewById(R.id.rvDanhMuc);
        lamMoi = findViewById(R.id.lamMoiDanhMuc);
        khungTrong = findViewById(R.id.khungTrong);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(KhungXuong.adapter(5));
        lamMoi.setColorSchemeColors(UiUtils.mau(this, R.color.xanh_chinh));
        lamMoi.setOnRefreshListener(this::tai);
        findViewById(R.id.fabThemDanhMuc).setOnClickListener(v -> moHopThoai(this, null, d -> tai()));
        tai();
    }

    private void tai() {
        ChayNen.chay(this, dao::layTatCa, ds -> {
            lamMoi.setRefreshing(false);
            OTimKiem.hienTrong(khungTrong, ds.isEmpty(), R.drawable.ic_san,
                    "Chưa có danh mục nào", "Bấm \"Thêm danh mục\" để tạo loại sân đầu tiên");
            KhungXuong.ganDuLieu(rv, new Adapter(ds));
        }, loi -> {
            lamMoi.setRefreshing(false);
            thongBao(loi);
        });
    }

    private void sua(DanhMucSan d) {
        moHopThoai(this, d, x -> tai());
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private final List<DanhMucSan> ds;

        Adapter(List<DanhMucSan> ds) {
            this.ds = ds;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_danh_muc, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int i) {
            DanhMucSan d = ds.get(i);
            h.tvTen.setText(d.getTen());
            h.tvSoSan.setText(d.getSoSan() == 0 ? "Chưa có sân" : d.getSoSan() + " sân");
            h.ivIcon.setImageResource(UiUtils.iconTheoBieuTuong(d.getBieuTuong()));
            UiUtils.toIcon(h.ivIcon, UiUtils.mauTheoMa(d.getMau()));
            h.itemView.setOnClickListener(v -> sua(d));
        }

        @Override
        public int getItemCount() {
            return ds.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ImageView ivIcon;
            final TextView tvTen, tvSoSan;

            VH(View v) {
                super(v);
                ivIcon = v.findViewById(R.id.ivIcon);
                tvTen = v.findViewById(R.id.tvTen);
                tvSoSan = v.findViewById(R.id.tvSoSan);
            }
        }
    }

    // ===================== Hộp thoại thêm / sửa (dùng chung với form sân) =====================

    /**
     * Mở hộp thoại thêm (dm == null) hoặc sửa danh mục.
     * @param daLuu gọi sau khi lưu xong với danh mục mới/đã sửa; sau khi xoá thì gọi với null.
     */
    public static void moHopThoai(BaseActivity a, @Nullable DanhMucSan dm, Consumer<DanhMucSan> daLuu) {
        View v = LayoutInflater.from(a).inflate(R.layout.dialog_danh_muc, null, false);
        TextInputLayout tilTen = v.findViewById(R.id.tilTenDanhMuc);
        ChipGroup cgBieuTuong = v.findViewById(R.id.cgBieuTuong);
        LinearLayout khungMau = v.findViewById(R.id.khungMau);
        ImageView ivXemTruoc = v.findViewById(R.id.ivXemTruoc);
        KiemTra.xoaLoiKhiGo(tilTen);

        final String[] chon = {dm == null ? "khac" : dm.getBieuTuong(), dm == null ? "xanh_chinh" : dm.getMau()};
        Runnable xemTruoc = () -> {
            ivXemTruoc.setImageResource(UiUtils.iconTheoBieuTuong(chon[0]));
            UiUtils.toIcon(ivXemTruoc, UiUtils.mauTheoMa(chon[1]));
        };

        // Biểu tượng
        for (int i = 0; i < UiUtils.BIEU_TUONG.length; i++) {
            String ma = UiUtils.BIEU_TUONG[i];
            Chip chip = new Chip(a);
            chip.setId(View.generateViewId());
            chip.setText(UiUtils.TEN_BIEU_TUONG[i]);
            chip.setChipIconResource(UiUtils.iconTheoBieuTuong(ma));
            chip.setChipIconVisible(true);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setChecked(ma.equals(chon[0]));
            chip.setOnCheckedChangeListener((c, co) -> {
                if (co) {
                    chon[0] = ma;
                    xemTruoc.run();
                }
            });
            cgBieuTuong.addView(chip);
        }

        // Màu: các chấm tròn, chấm đang chọn có dấu tích
        float dp = a.getResources().getDisplayMetrics().density;
        ImageView[] cham = new ImageView[UiUtils.MAU_DANH_MUC.length];
        Runnable veMau = () -> {
            for (int i = 0; i < cham.length; i++) {
                cham[i].setImageResource(UiUtils.MAU_DANH_MUC[i].equals(chon[1]) ? R.drawable.ic_check : 0);
            }
        };
        for (int i = 0; i < cham.length; i++) {
            String ma = UiUtils.MAU_DANH_MUC[i];
            ImageView iv = new ImageView(a);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (34 * dp), (int) (34 * dp));
            lp.setMarginEnd((int) (8 * dp));
            iv.setLayoutParams(lp);
            iv.setPadding((int) (7 * dp), (int) (7 * dp), (int) (7 * dp), (int) (7 * dp));
            iv.setBackgroundResource(R.drawable.bg_tron);
            iv.setBackgroundTintList(ColorStateList.valueOf(UiUtils.mau(a, UiUtils.mauTheoMa(ma))));
            iv.setImageTintList(ColorStateList.valueOf(UiUtils.mau(a, R.color.white)));
            iv.setContentDescription("Màu " + (i + 1));
            iv.setOnClickListener(x -> {
                chon[1] = ma;
                veMau.run();
                xemTruoc.run();
            });
            cham[i] = iv;
            khungMau.addView(iv);
        }
        veMau.run();
        xemTruoc.run();
        if (dm != null) tilTen.getEditText().setText(dm.getTen());

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(a)
                .setTitle(dm == null ? "Thêm danh mục" : "Sửa danh mục")
                .setView(v)
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Lưu", null);
        if (dm != null) b.setNeutralButton("Xoá", null);
        AlertDialog dialog = b.create();
        DanhMucDAO dao = new DanhMucDAO(a);

        dialog.setOnShowListener(x -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(nut -> {
                String ten = KiemTra.chu(tilTen).replaceAll("\\s+", " ");
                if (ten.isEmpty()) {
                    KiemTra.baoLoi(tilTen, "Nhập tên danh mục");
                    return;
                }
                DanhMucSan moi = dm == null ? new DanhMucSan() : dm;
                moi.setTen(ten);
                moi.setBieuTuong(chon[0]);
                moi.setMau(chon[1]);
                nut.setEnabled(false);
                ChayNen.chay(a, () -> {
                    DanhMucSan kq = dm == null ? dao.them(moi) : dao.sua(moi);
                    dao.layTatCa(); // cập nhật bộ nhớ tạm icon/màu
                    return kq;
                }, kq -> {
                    dialog.dismiss();
                    a.thongBaoNhe(dm == null ? "Đã thêm danh mục" : "Đã lưu danh mục");
                    daLuu.accept(kq);
                }, loi -> {
                    nut.setEnabled(true);
                    if (loi.startsWith("Đã có danh mục")) KiemTra.baoLoi(tilTen, loi);
                    else a.thongBao(loi);
                });
            });
            if (dm == null) return;
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(UiUtils.mau(a, R.color.mau_do));
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(nut -> {
                if (dm.getSoSan() > 0) {
                    a.thongBao("Danh mục \"" + dm.getTen() + "\" đang có " + dm.getSoSan()
                            + " sân. Hãy chuyển các sân sang danh mục khác trước khi xoá.");
                    return;
                }
                new MaterialAlertDialogBuilder(a)
                        .setTitle("Xoá danh mục?")
                        .setMessage("Xoá danh mục \"" + dm.getTen() + "\"? Không ảnh hưởng tới đơn đặt cũ.")
                        .setNegativeButton("Không", null)
                        .setPositiveButton("Xoá", (d2, w) -> ChayNen.chay(a, () -> {
                            dao.xoa(dm.getId());
                            dao.layTatCa();
                            return true;
                        }, ok -> {
                            dialog.dismiss();
                            a.thongBaoNhe("Đã xoá danh mục");
                            daLuu.accept(null);
                        }, a::thongBao))
                        .show();
            });
        });
        dialog.show();
    }
}
