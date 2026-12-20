package com.example.datsanthethao.ui.taikhoan;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.data.NhanTienDAO;
import com.example.datsanthethao.data.NhanTienDAO.NhanTien;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Chủ sân: tài khoản ngân hàng nhận cọc + kết nối SePay.
 * SePay theo dõi tài khoản ngân hàng của chủ sân và gọi webhook của Booking Sport khi có tiền vào;
 * máy chủ đọc mã "BSP…" trong nội dung chuyển khoản để biết tiền của đơn nào và tự xác nhận.
 */
public class NhanTienActivity extends BaseActivity {

    /** Tên ngân hàng theo chuẩn VietQR (vietqr.app nhận short_name). */
    private static final String[] NGAN_HANG = {"Vietcombank", "VietinBank", "BIDV", "Agribank", "MBBank", "Techcombank",
            "ACB", "VPBank", "TPBank", "Sacombank", "HDBank", "VIB", "SHB", "OCB", "MSB", "SeABank", "Eximbank",
            "LPBank", "NamABank", "BacABank", "VietBank", "KienLongBank", "PVcomBank", "ABBANK", "SCB", "Cake", "Timo"};

    private NhanTienDAO dao;
    private TextInputLayout tilNganHang, tilSoTk, tilChuTk;
    private AutoCompleteTextView edtNganHang;
    private TextView tvTrangThai, tvHuongDan, tvWebhook;
    private MaterialButton btnTaoKhoa;
    private NhanTien hienTai;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nhan_tien);
        datTieuDe("Nhận tiền & SePay", true);
        dao = new NhanTienDAO(this);
        tilNganHang = findViewById(R.id.tilNganHang);
        tilSoTk = findViewById(R.id.tilSoTaiKhoan);
        tilChuTk = findViewById(R.id.tilChuTaiKhoan);
        edtNganHang = findViewById(R.id.edtNganHang);
        edtNganHang.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, NGAN_HANG));
        edtNganHang.setThreshold(0);
        edtNganHang.setOnClickListener(v -> edtNganHang.showDropDown());
        tvTrangThai = findViewById(R.id.tvTrangThaiSepay);
        tvHuongDan = findViewById(R.id.tvHuongDan);
        tvWebhook = findViewById(R.id.tvWebhook);
        btnTaoKhoa = findViewById(R.id.btnTaoKhoa);
        KiemTra.xoaLoiKhiGo(tilNganHang, tilSoTk, tilChuTk);
        findViewById(R.id.btnLuuNhanTien).setOnClickListener(v -> luu());
        findViewById(R.id.btnTatNhanTien).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Tắt thu cọc qua app?")
                .setMessage("Khách đặt sân mới sẽ không phải cọc, trả tiền tại sân. Đơn đã cọc vẫn giữ nguyên.")
                .setPositiveButton("Tắt", (d, w) -> guiLuu("", "", ""))
                .setNegativeButton("Huỷ", null)
                .show());
        findViewById(R.id.btnChepWebhook).setOnClickListener(v -> chep("Webhook", tvWebhook.getText().toString()));
        btnTaoKhoa.setOnClickListener(v -> {
            if (hienTai != null && hienTai.coKhoaSepay) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Tạo khoá mới?")
                        .setMessage("Khoá cũ sẽ hết hiệu lực. Bạn cần dán khoá mới vào webhook trên SePay.")
                        .setPositiveButton("Tạo khoá mới", (d, w) -> taoKhoa())
                        .setNegativeButton("Huỷ", null)
                        .show();
            } else {
                taoKhoa();
            }
        });
        ChayNen.chay(this, dao::lay, this::hien, this::thongBao);
    }

    private void hien(NhanTien n) {
        hienTai = n;
        if (n.daKhai()) {
            edtNganHang.setText(n.nganHang, false);
            tilSoTk.getEditText().setText(n.soTaiKhoan);
            tilChuTk.getEditText().setText(n.chuTaiKhoan);
        }
        tvWebhook.setText(n.webhookUrl);
        tvHuongDan.setText("1. Đăng ký tại my.sepay.vn và liên kết tài khoản ngân hàng ở trên.\n"
                + "2. Cấu hình công ty → Cấu trúc mã thanh toán: thêm tiền tố \"" + n.tienToMa + "\", hậu tố là số.\n"
                + "3. Webhooks → Thêm webhook: sự kiện \"Có tiền vào\", dán URL bên dưới, "
                + "kiểu xác thực \"API Key\" và dán khoá do app tạo.\n"
                + "4. Bấm \"Gửi thử\" trên SePay: thấy thành công là xong.");
        String tt;
        if (!n.daKhai()) tt = "Chưa khai tài khoản nhận tiền: khách đặt sân không phải cọc, trả tại sân.";
        else if (!n.coKhoaSepay) tt = "Đang thu cọc vào " + n.nganHang + " " + n.soTaiKhoan
                + ". Chưa kết nối SePay: bạn xác nhận tiền về bằng tay trong chi tiết đơn.";
        else tt = "Đã có khoá SePay. Tiền về " + n.nganHang + " " + n.soTaiKhoan
                + " kèm mã " + n.tienToMa + "… sẽ được tự xác nhận.";
        tvTrangThai.setText(tt);
        btnTaoKhoa.setText(n.coKhoaSepay ? "Tạo khoá mới" : "Tạo khoá API cho SePay");
    }

    private void luu() {
        String nh = edtNganHang.getText().toString().trim();
        String so = KiemTra.chu(tilSoTk).replace(" ", "");
        String chu = KiemTra.chu(tilChuTk);
        if (nh.isEmpty()) {
            KiemTra.baoLoi(tilNganHang, "Chọn ngân hàng");
            return;
        }
        if (!so.matches("[0-9A-Za-z]{4,25}")) {
            KiemTra.baoLoi(tilSoTk, "Số tài khoản gồm 4–25 chữ số / chữ cái");
            return;
        }
        if (chu.isEmpty()) {
            KiemTra.baoLoi(tilChuTk, "Nhập tên chủ tài khoản");
            return;
        }
        guiLuu(nh, so, chu);
    }

    private void guiLuu(String nh, String so, String chu) {
        ChayNen.chay(this, () -> dao.luu(nh, so, chu), n -> {
            n.coKhoaSepay = hienTai != null && hienTai.coKhoaSepay;
            if (!n.daKhai()) {
                edtNganHang.setText("", false);
                tilSoTk.getEditText().setText("");
                tilChuTk.getEditText().setText("");
            }
            hien(n);
            thongBao(n.daKhai() ? "Đã lưu tài khoản nhận tiền" : "Đã tắt thu cọc qua app");
        }, this::thongBao);
    }

    private void taoKhoa() {
        ChayNen.chay(this, dao::taoKhoaSepay, n -> {
            if (hienTai != null) {
                n.nganHang = hienTai.nganHang;
                n.soTaiKhoan = hienTai.soTaiKhoan;
                n.chuTaiKhoan = hienTai.chuTaiKhoan;
            }
            hien(n);
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Khoá API SePay")
                    .setMessage(n.khoaMoi + "\n\nDán khoá này vào ô API Key khi tạo webhook trên SePay. "
                            + "Khoá chỉ hiện MỘT lần; mất thì tạo khoá mới.")
                    .setPositiveButton("Sao chép khoá", (d, w) -> chep("Khoá API", n.khoaMoi))
                    .setNegativeButton("Đóng", null)
                    .setCancelable(false)
                    .show();
        }, this::thongBao);
    }

    private void chep(String nhan, String giaTri) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(nhan, giaTri));
        thongBaoNhe("Đã sao chép " + nhan.toLowerCase());
    }
}
