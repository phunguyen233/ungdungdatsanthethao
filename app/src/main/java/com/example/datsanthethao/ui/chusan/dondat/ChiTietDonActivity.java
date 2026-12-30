package com.example.datsanthethao.ui.chusan.dondat;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;


import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.DonDatDAO;
import com.example.datsanthethao.model.DonDat;
import com.example.datsanthethao.ui.chung.adapter.DonDatAdapter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * NGƯỜI 3 – CHI TIẾT ĐƠN ĐẶT + CẬP NHẬT TRẠNG THÁI + HUỶ ĐƠN.
 * Mở từ: Danh sách đơn / Dashboard và sau khi đặt sân thành công (Người 2).
 */
public class ChiTietDonActivity extends BaseActivity {

    private TextView tvMaDon, tvTrangThai, tvMoTaTrangThai, tvTenSan, tvThoiGian, tvKhachHang, tvSdtKhach,
            tvAvatarKhach, tvGhiChu, tvDonGia, tvThoiLuong, tvTongTien, tvNgayTao, tvDaThu, tvConLai, tvNhanConLai,
            tvLichCoDinh;
    private ImageView ivTrangThai, ivLoaiSan;
    private View btnXacNhan, btnHoanThanh, btnHuyDon, btnGoiKhach, thanhHanhDong, khungTienTrinh, khungNhanBuoc,
            btnThuTien, khungLichCoDinh;
    private com.example.datsanthethao.data.DatSanDAO datSanDAO;
    private DonDatDAO donDatDAO;
    private long donId;
    private DonDat don;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_don);
        datTieuDe("Chi tiết đơn đặt", true);

        donDatDAO = new DonDatDAO(this);
        donId = getIntent().getLongExtra(Constants.EXTRA_DON_ID, -1);

        tvMaDon = findViewById(R.id.tvMaDon);
        tvTrangThai = findViewById(R.id.tvTrangThai);
        tvMoTaTrangThai = findViewById(R.id.tvMoTaTrangThai);
        tvTenSan = findViewById(R.id.tvTenSan);
        tvThoiGian = findViewById(R.id.tvThoiGian);
        tvKhachHang = findViewById(R.id.tvKhachHang);
        tvSdtKhach = findViewById(R.id.tvSdtKhach);
        tvAvatarKhach = findViewById(R.id.tvAvatarKhach);
        tvGhiChu = findViewById(R.id.tvGhiChu);
        tvDonGia = findViewById(R.id.tvDonGia);
        tvThoiLuong = findViewById(R.id.tvThoiLuong);
        tvTongTien = findViewById(R.id.tvTongTien);
        tvNgayTao = findViewById(R.id.tvNgayTao);
        ivTrangThai = findViewById(R.id.ivTrangThai);
        ivLoaiSan = findViewById(R.id.ivLoaiSan);
        btnXacNhan = findViewById(R.id.btnXacNhan);
        btnHoanThanh = findViewById(R.id.btnHoanThanh);
        btnHuyDon = findViewById(R.id.btnHuyDon);
        btnGoiKhach = findViewById(R.id.btnGoiKhach);
        thanhHanhDong = findViewById(R.id.thanhHanhDong);
        khungTienTrinh = findViewById(R.id.khungTienTrinh);
        khungNhanBuoc = findViewById(R.id.khungNhanBuoc);
        tvDaThu = findViewById(R.id.tvDaThu);
        tvConLai = findViewById(R.id.tvConLai);
        tvNhanConLai = findViewById(R.id.tvNhanConLai);
        btnThuTien = findViewById(R.id.btnThuTien);
        khungLichCoDinh = findViewById(R.id.khungLichCoDinh);
        tvLichCoDinh = findViewById(R.id.tvLichCoDinh);
        datSanDAO = new com.example.datsanthethao.data.DatSanDAO(this);
        btnThuTien.setOnClickListener(v -> moThuTien(null));
        findViewById(R.id.btnDungLich).setOnClickListener(v -> dungLichCoDinh());

        btnXacNhan.setOnClickListener(v -> doiTrangThai(Constants.DON_DA_XAC_NHAN));
        btnHoanThanh.setOnClickListener(v -> xacNhanHoanThanh());
        btnHuyDon.setOnClickListener(v -> huyDon());
        btnGoiKhach.setOnClickListener(v -> goiKhach());
    }

    /** Tải lại mỗi lần quay về (vd sau khi sửa đơn). */
    @Override
    protected void onResume() {
        super.onResume();
        hienThi();
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        android.view.MenuItem sua = menu.add(0, 1, 0, "Sửa đơn");
        sua.setIcon(R.drawable.ic_edit);
        if (sua.getIcon() != null) sua.getIcon().setTint(UiUtils.mau(this, R.color.chu_chinh));
        sua.setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_IF_ROOM);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        android.view.MenuItem sua = menu.findItem(1);
        if (sua != null) sua.setVisible(don != null && don.suaDuoc());
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == 1 && don != null) {
            Intent i = new Intent(this, com.example.datsanthethao.ui.chusan.dondat.DatSanActivity.class);
            i.putExtra(Constants.EXTRA_SUA_DON_ID, don.getId());
            startActivity(i);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void hienThi() {
        ChayNen.chay(this, () -> donDatDAO.layTheoId(donId), d -> {
            if (d == null) {
                thongBao("Không tìm thấy đơn");
                finish();
                return;
            }
            don = d;
            veDon();
        });
    }

    private void veDon() {
        String tt = don.getTrangThai();
        tvMaDon.setText("Đơn #" + don.getId());
        DonDatAdapter.ganNhanTrangThai(tvTrangThai, tt);
        UiUtils.toIcon(ivTrangThai, UiUtils.mauTrangThaiDon(tt));
        ivTrangThai.setImageResource(iconTrangThai(tt));
        tvMoTaTrangThai.setText(moTaTrangThai(tt));
        veTienTrinh(tt);

        tvTenSan.setText(don.getTenSan() + " · " + don.getLoaiSan());
        ivLoaiSan.setImageResource(UiUtils.iconLoaiSan(don.getLoaiSan()));
        UiUtils.toIcon(ivLoaiSan, UiUtils.mauLoaiSan(don.getLoaiSan()));
        tvThoiGian.setText(DonDatAdapter.nhanNgay(don.getNgayDat())
                + "\n" + don.getGioBatDau() + " – " + don.getGioKetThuc());

        tvAvatarKhach.setText(UiUtils.chuCaiDau(don.getTenKhach()));
        tvKhachHang.setText(don.getTenKhach());
        tvSdtKhach.setText(don.getSdtKhach());

        String ghiChu = don.getGhiChu();
        String chuGhiChu = ghiChu == null || ghiChu.trim().isEmpty() ? "Không có ghi chú" : ghiChu.trim();
        if (don.datQuaApp()) chuGhiChu = "Khách tự đặt qua app\n" + chuGhiChu;
        if (don.getLyDo() != null && !don.getLyDo().isEmpty()) chuGhiChu += "\nLý do huỷ / từ chối: " + don.getLyDo();
        tvGhiChu.setText(chuGhiChu);

        tvDonGia.setText(FormatUtils.tien(don.getDonGia()) + "/giờ");
        tvThoiLuong.setText(FormatUtils.thoiLuong(don.getSoPhut()));
        tvTongTien.setText(FormatUtils.tien(don.getTongTien()));
        tvNgayTao.setText("Tạo lúc " + dinhDangThoiDiem(don.getNgayTao()));
        veThanhToan();
        veLichCoDinh();
        invalidateOptionsMenu();

        // Chỉ hiện nút khi được phép chuyển sang trạng thái đó
        boolean xacNhan = DonDatDAO.coTheChuyen(tt, Constants.DON_DA_XAC_NHAN);
        boolean hoanThanh = DonDatDAO.coTheChuyen(tt, Constants.DON_HOAN_THANH);
        boolean huy = DonDatDAO.coTheChuyen(tt, Constants.DON_DA_HUY);
        // Đơn khách đặt qua app còn chờ xác nhận: "Từ chối" (kèm lý do) thay cho "Huỷ đơn"
        ((com.google.android.material.button.MaterialButton) btnHuyDon).setText(
                don.datQuaApp() && Constants.DON_CHO_XAC_NHAN.equals(tt) ? "Từ chối" : "Huỷ đơn");
        btnXacNhan.setVisibility(xacNhan ? View.VISIBLE : View.GONE);
        btnHoanThanh.setVisibility(hoanThanh ? View.VISIBLE : View.GONE);
        btnHuyDon.setVisibility(huy ? View.VISIBLE : View.GONE);
        thanhHanhDong.setVisibility(xacNhan || hoanThanh || huy ? View.VISIBLE : View.GONE);
    }

    private void veThanhToan() {
        boolean daHuy = Constants.DON_DA_HUY.equals(don.getTrangThai()) || Constants.DON_TU_CHOI.equals(don.getTrangThai());
        long conLai = don.getConLai();
        tvDaThu.setText(FormatUtils.tien(don.getDaThu()));
        if (daHuy) {
            tvNhanConLai.setText("Đơn đã huỷ");
            tvConLai.setText(don.getDaThu() > 0 ? "Giữ lại " + FormatUtils.tien(don.getDaThu()) : "–");
            tvConLai.setTextColor(UiUtils.mau(this, R.color.chu_phu));
        } else if (conLai > 0) {
            tvNhanConLai.setText("Còn phải thu");
            tvConLai.setText(FormatUtils.tien(conLai));
            tvConLai.setTextColor(UiUtils.mau(this, R.color.cam));
        } else {
            tvNhanConLai.setText("Thanh toán");
            tvConLai.setText(conLai == 0 ? "Đã thu đủ" : "Thu thừa " + FormatUtils.tien(-conLai));
            tvConLai.setTextColor(UiUtils.mau(this, R.color.xanh_chinh));
        }
        btnThuTien.setVisibility(daHuy ? View.GONE : View.VISIBLE);
        veChuyenKhoan(daHuy);
    }

    /**
     * Các lần khách chuyển khoản qua app. Tiền vào tài khoản hệ thống (Admin) rồi vào ví chủ sân sau giờ chơi;
     * đơn bị huỷ thì phần hoàn về ví khách; giao dịch không tự khớp do Admin xử lý.
     */
    private void veChuyenKhoan(boolean daHuy) {
        android.widget.LinearLayout k = findViewById(R.id.khungChuyenKhoan);
        k.removeAllViews();
        if (don.getTienCoc() > 0) {
            k.addView(dongChu("Cọc yêu cầu: " + FormatUtils.tien(don.getTienCoc())
                    + (daHuy ? "" : don.getDaThu() >= don.getTienCoc() ? " · đã cọc" : " · chưa cọc"), R.color.chu_phu, false));
        }
        long quaApp = 0;
        for (com.example.datsanthethao.model.ThanhToan t : don.getThanhToan()) {
            quaApp += t.getSoTienNhan();
            String chu = t.tenLoai() + " " + FormatUtils.tien(t.getSoTien()) + " · mã " + t.getMa() + "\n" + t.tenTrangThai()
                    + (t.getSoTienNhan() > 0 && !t.daNhan() ? " (đã nhận " + FormatUtils.tien(t.getSoTienNhan()) + ")" : "");
            k.addView(dongChu(chu, t.daNhan() ? R.color.xanh_chinh : t.dangCho() ? R.color.cam : R.color.chu_phu, true));
        }
        if (quaApp > 0) {
            long hoanCk = Math.min(don.getTienHoan(), quaApp);
            k.addView(dongChu("Khách đã chuyển qua app " + FormatUtils.tien(quaApp)
                    + (quaApp > hoanCk ? " · " + FormatUtils.tien(quaApp - hoanCk) + " vào Ví của bạn sau giờ chơi" : ""),
                    R.color.chu_phu, false));
        }
        if (don.getTienHoan() > 0) {
            k.addView(dongChu("Đã hoàn cho khách " + FormatUtils.tien(don.getTienHoan())
                    + (don.isDaHoan() ? "" : " (về ví khách)"), R.color.xanh_chinh, true));
        }
        k.setVisibility(k.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private TextView dongChu(String chu, int mau, boolean dam) {
        TextView tv = new TextView(this);
        tv.setText(chu);
        tv.setTextSize(13);
        tv.setTextColor(UiUtils.mau(this, mau));
        if (dam) tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        tv.setPadding(0, UiUtils.dp(this, 6), 0, 0);
        return tv;
    }

    private void veLichCoDinh() {
        long lichId = don.getLichCoDinhId();
        khungLichCoDinh.setVisibility(lichId > 0 ? View.VISIBLE : View.GONE);
        if (lichId <= 0) return;
        tvLichCoDinh.setText("Đang tải…");
        ChayNen.chay(this, () -> datSanDAO.layLichCoDinh(lichId), l -> {
            if (l == null) {
                khungLichCoDinh.setVisibility(View.GONE);
                return;
            }
            tvLichCoDinh.setText("Mỗi " + com.example.datsanthethao.model.LichCoDinh.tenCacThu(l.thu) + " · "
                    + l.gioBatDau + "–" + l.gioKetThuc + "\n" + FormatUtils.ngayDbSangVn(l.tuNgay) + " → "
                    + FormatUtils.ngayDbSangVn(l.denNgay) + " · còn " + l.soBuoiSapToi + "/" + l.tongBuoi + " buổi");
            findViewById(R.id.btnDungLich).setVisibility(l.soBuoiSapToi > 0 ? View.VISIBLE : View.GONE);
        }, loi -> tvLichCoDinh.setText("Không tải được lịch"));
    }

    private void dungLichCoDinh() {
        if (don == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Dừng lịch cố định")
                .setMessage("Huỷ tất cả các buổi chưa tới giờ chơi của lịch này? Các buổi đã qua giữ nguyên.")
                .setPositiveButton("Dừng lịch", (d, w) -> ChayNen.chay(this,
                        () -> datSanDAO.dungLichCoDinh(don.getLichCoDinhId()), so -> {
                            thongBao("Đã huỷ " + so + " buổi sắp tới");
                            hienThi();
                        }))
                .setNegativeButton("Không", null)
                .show();
    }

    /**
     * Ghi nhận khách đưa thêm tiền. trangThaiSau != null: lưu xong thì chuyển trạng thái luôn (vd hoàn thành).
     * Nhập số tiền khách vừa đưa THÊM; nút "Thu đủ" điền sẵn số còn lại.
     */
    private void moThuTien(String trangThaiSau) {
        if (don == null) return;
        long conLai = Math.max(0, don.getConLai());
        View v = getLayoutInflater().inflate(R.layout.dialog_thu_tien, null);
        com.google.android.material.textfield.TextInputLayout til = v.findViewById(R.id.tilSoTien);
        android.widget.EditText edt = til.getEditText();
        ((TextView) v.findViewById(R.id.tvTomTat)).setText("Tổng " + FormatUtils.tien(don.getTongTien())
                + " · đã thu " + FormatUtils.tien(don.getDaThu()) + " · còn " + FormatUtils.tien(conLai));
        if (edt != null) edt.setText(conLai > 0 ? String.valueOf(conLai) : "");
        v.findViewById(R.id.btnThuDu).setOnClickListener(x -> { if (edt != null) edt.setText(String.valueOf(conLai)); });
        // Chủ sân chỉ tự hoàn được tiền mặt mình đã thu; tiền khách chuyển qua app chỉ hoàn khi huỷ đơn (về ví khách)
        long quaApp = don.tienQuaApp();
        long tienMat = Math.max(0, don.getDaThu() - quaApp);
        v.findViewById(R.id.btnHoanTien).setOnClickListener(x -> { if (edt != null) edt.setText("-" + tienMat); });
        v.findViewById(R.id.btnHoanTien).setVisibility(tienMat > 0 ? View.VISIBLE : View.GONE);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(trangThaiSau == null ? "Ghi nhận thu tiền" : "Thu tiền & hoàn thành")
                .setView(v)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Huỷ", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            long them;
            try {
                them = Long.parseLong(edt == null ? "0" : edt.getText().toString().trim());
            } catch (NumberFormatException e) {
                til.setError("Nhập số tiền");
                return;
            }
            long moi = don.getDaThu() + them;
            if (moi < 0 || moi > don.getTongTien()) {
                til.setError("Tổng đã thu phải từ 0 đến " + FormatUtils.tien(don.getTongTien()));
                return;
            }
            if (moi < quaApp) {
                til.setError("Khách đã chuyển " + FormatUtils.tien(quaApp) + " qua app, không ghi thấp hơn được");
                return;
            }
            dialog.dismiss();
            ChayNen.chay(this, () -> donDatDAO.ghiThanhToan(donId, moi, trangThaiSau), d2 -> {
                thongBaoNhe(trangThaiSau != null ? "Đã hoàn thành đơn" : them >= 0 ? "Đã thu " + FormatUtils.tien(them)
                        : "Đã hoàn " + FormatUtils.tien(-them));
                don = d2;
                veDon();
            });
        }));
        dialog.show();
    }

    /** Tô 3 chấm + 2 vạch theo bước hiện tại. Đơn đã huỷ thì ẩn tiến trình. */
    private void veTienTrinh(String tt) {
        boolean daHuy = Constants.DON_DA_HUY.equals(tt) || Constants.DON_TU_CHOI.equals(tt);
        khungTienTrinh.setVisibility(daHuy ? View.GONE : View.VISIBLE);
        khungNhanBuoc.setVisibility(daHuy ? View.GONE : View.VISIBLE);
        if (daHuy) return;

        int buoc = Constants.DON_HOAN_THANH.equals(tt) ? 3 : Constants.DON_DA_XAC_NHAN.equals(tt) ? 2 : 1;
        int[] cham = {R.id.buoc1, R.id.buoc2, R.id.buoc3};
        int[] vach = {R.id.vach1, R.id.vach2};
        int xanh = UiUtils.mau(this, R.color.xanh_chinh);
        int xam = UiUtils.mau(this, R.color.vien);
        for (int i = 0; i < cham.length; i++) {
            ImageView iv = findViewById(cham[i]);
            boolean xong = i < buoc;
            iv.setBackgroundTintList(ColorStateList.valueOf(xong ? xanh : xam));
            iv.setImageTintList(ColorStateList.valueOf(xong ? 0xFFFFFFFF : xam));
        }
        for (int i = 0; i < vach.length; i++) {
            findViewById(vach[i]).setBackgroundTintList(ColorStateList.valueOf(i + 1 < buoc ? xanh : xam));
        }
    }

    private static int iconTrangThai(String tt) {
        if (Constants.DON_CHO_XAC_NHAN.equals(tt)) return R.drawable.ic_hourglass;
        if (Constants.DON_DA_XAC_NHAN.equals(tt)) return R.drawable.ic_check_circle;
        if (Constants.DON_DA_HUY.equals(tt) || Constants.DON_TU_CHOI.equals(tt)) return R.drawable.ic_cancel;
        return R.drawable.ic_check_circle;
    }

    private static String moTaTrangThai(String tt) {
        if (Constants.DON_CHO_XAC_NHAN.equals(tt)) return "Gọi lại cho khách để xác nhận lịch đặt";
        if (Constants.DON_DA_XAC_NHAN.equals(tt)) return "Đã chốt lịch – chờ khách đến sân";
        if (Constants.DON_DA_HUY.equals(tt)) return "Đơn đã huỷ, khung giờ đã được mở lại";
        if (Constants.DON_TU_CHOI.equals(tt)) return "Đã từ chối yêu cầu đặt sân của khách";
        return "Khách đã sử dụng sân xong";
    }

    /** "2026-12-05 14:30:00" -> "14:30 – 05/12/2026" */
    private static String dinhDangThoiDiem(String thoiDiem) {
        if (thoiDiem == null || thoiDiem.length() < 16) return thoiDiem == null ? "" : thoiDiem;
        return thoiDiem.substring(11, 16) + " – " + FormatUtils.ngayDbSangVn(thoiDiem.substring(0, 10));
    }

    private void doiTrangThai(String trangThaiMoi) {
        doiTrangThai(trangThaiMoi, null);
    }

    private void doiTrangThai(String trangThaiMoi, String lyDo) {
        thanhHanhDong.setEnabled(false);
        ChayNen.chay(this, () -> donDatDAO.capNhatTrangThai(donId, trangThaiMoi, lyDo), ok -> {
            thanhHanhDong.setEnabled(true);
            if (ok) {
                thongBaoNhe("Đã cập nhật: " + Constants.tenTrangThaiDon(trangThaiMoi));
            } else {
                thongBaoNhe("Không thể chuyển sang trạng thái này");
            }
            hienThi();
        }, loi -> {
            thanhHanhDong.setEnabled(true);
            thongBao(loi);
            hienThi();
        });
    }

    private void xacNhanHoanThanh() {
        if (don != null && don.getConLai() > 0) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Khách còn nợ " + FormatUtils.tien(don.getConLai()))
                    .setMessage("Thu nốt tiền rồi hoàn thành đơn, hay hoàn thành mà chưa thu?")
                    .setPositiveButton("Thu tiền", (d, w) -> moThuTien(Constants.DON_HOAN_THANH))
                    .setNeutralButton("Chưa thu", (d, w) -> doiTrangThai(Constants.DON_HOAN_THANH))
                    .setNegativeButton("Huỷ", null)
                    .show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Hoàn thành đơn")
                .setMessage("Đánh dấu đơn #" + donId + " đã hoàn thành? Sau đó không thể đổi trạng thái nữa.")
                .setPositiveButton("Hoàn thành", (d, w) -> doiTrangThai(Constants.DON_HOAN_THANH))
                .setNegativeButton("Không", null)
                .show();
    }

    private void huyDon() {
        if (don != null && don.datQuaApp()) {
            // Khách đặt qua app sẽ thấy lý do trong "Đơn của tôi"
            boolean tuChoi = Constants.DON_CHO_XAC_NHAN.equals(don.getTrangThai());
            com.example.datsanthethao.common.HopThoaiLyDo.hoi(this,
                    tuChoi ? "Từ chối đơn #" + donId : "Huỷ đơn #" + donId,
                    "Khách " + don.getTenKhach() + " sẽ thấy lý do này. Khung giờ được mở lại cho khách khác."
                            + (don.tienQuaApp() > 0 ? "\n\nKhách đã chuyển qua app " + FormatUtils.tien(don.tienQuaApp())
                            + ": trừ khỏi ví của bạn và hoàn toàn bộ về ví khách." : "")
                            + (don.getDaThu() > don.tienQuaApp() ? "\n\nTiền mặt bạn đã thu "
                            + FormatUtils.tien(don.getDaThu() - don.tienQuaApp()) + ": bạn tự trả lại khách." : ""),
                    "Lý do (vd: sân bảo trì, trùng lịch giải đấu…)",
                    tuChoi ? "Từ chối" : "Huỷ đơn", true,
                    lyDo -> doiTrangThai(tuChoi ? Constants.DON_TU_CHOI : Constants.DON_DA_HUY, lyDo));
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Huỷ đơn")
                .setMessage("Bạn chắc chắn muốn huỷ đơn #" + donId + "?\n"
                        + "Sau khi huỷ, khung giờ này sẽ được mở lại cho khách khác đặt.")
                .setPositiveButton("Huỷ đơn", (d, w) -> doiTrangThai(Constants.DON_DA_HUY))
                .setNegativeButton("Không", null)
                .show();
    }

    private void goiKhach() {
        if (don == null) return;
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + don.getSdtKhach())));
        } catch (ActivityNotFoundException e) {
            thongBao("Máy không hỗ trợ gọi điện");
        }
    }
}
