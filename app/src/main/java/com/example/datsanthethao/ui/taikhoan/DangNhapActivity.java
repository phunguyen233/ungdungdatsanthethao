package com.example.datsanthethao.ui.taikhoan;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.data.TaiKhoanDAO;
import com.example.datsanthethao.ui.trangchu.MainActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Màn hình mở đầu của app. Đã đăng nhập từ trước -> vào thẳng Trang chủ.
 * Đăng nhập bằng SĐT hoặc email + mật khẩu.
 */
public class DangNhapActivity extends BaseActivity {

    private TextInputLayout tilTaiKhoan, tilMatKhau;
    private View vungTren, vungForm;
    private int dauTren, dauDuoi;
    private TaiKhoanDAO taiKhoanDAO;

    @Override
    protected boolean coThanhTieuDe() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (PhienDangNhap.daDangNhap(this)) {
            vaoTrangChu();
            return;
        }
        setContentView(R.layout.activity_dang_nhap);
        iconThanhTrangThaiToi(false);

        taiKhoanDAO = new TaiKhoanDAO(this);
        vungTren = findViewById(R.id.vungTren);
        vungForm = findViewById(R.id.vungForm);
        dauTren = vungTren.getPaddingTop();
        dauDuoi = vungForm.getPaddingBottom();
        tilTaiKhoan = findViewById(R.id.tilTaiKhoan);
        tilMatKhau = findViewById(R.id.tilMatKhau);
        KiemTra.xoaLoiKhiGo(tilTaiKhoan, tilMatKhau);

        TextView tvDungThu = findViewById(R.id.tvDungThu);
        tvDungThu.setText("Tài khoản dùng thử: " + Constants.TK_MAC_DINH_SDT + " / "
                + Constants.TK_MAC_DINH_MAT_KHAU + " (bấm để điền)");
        findViewById(R.id.khungDungThu).setOnClickListener(v -> {
            tilTaiKhoan.getEditText().setText(Constants.TK_MAC_DINH_SDT);
            tilMatKhau.getEditText().setText(Constants.TK_MAC_DINH_MAT_KHAU);
        });

        ((TextView) findViewById(R.id.edtMatKhau)).setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                dangNhap();
                return true;
            }
            return false;
        });
        findViewById(R.id.btnDangNhap).setOnClickListener(v -> dangNhap());
        findViewById(R.id.tvQuenMatKhau).setOnClickListener(v -> moQuenMatKhau());
        findViewById(R.id.tvDangKy).setOnClickListener(v ->
                startActivity(new Intent(this, DangKyActivity.class)));
    }

    @Override
    protected void apDungInset(View goc, Insets he) {
        // Nền gradient tràn dưới thanh trạng thái; chỉ đẩy nội dung xuống
        goc.setPadding(he.left, 0, he.right, 0);
        vungTren.setPadding(vungTren.getPaddingLeft(), dauTren + he.top, vungTren.getPaddingRight(), vungTren.getPaddingBottom());
        vungForm.setPadding(vungForm.getPaddingLeft(), vungForm.getPaddingTop(), vungForm.getPaddingRight(), dauDuoi + he.bottom);
    }

    private void dangNhap() {
        String taiKhoan = KiemTra.chu(tilTaiKhoan);
        String matKhau = tilMatKhau.getEditText().getText().toString();

        if (taiKhoan.isEmpty()) {
            KiemTra.baoLoi(tilTaiKhoan, "Vui lòng nhập số điện thoại hoặc email");
            return;
        }
        if (matKhau.isEmpty()) {
            KiemTra.baoLoi(tilMatKhau, "Vui lòng nhập mật khẩu");
            return;
        }
        View btn = findViewById(R.id.btnDangNhap);
        btn.setEnabled(false);
        ChayNen.chay(this, () -> taiKhoanDAO.dangNhap(taiKhoan, matKhau), tk -> {
            btn.setEnabled(true);
            if (tk == null) {
                KiemTra.baoLoi(tilMatKhau, "Tài khoản hoặc mật khẩu không đúng");
                return;
            }
            // TaiKhoanDAO đã tự lưu phiên đăng nhập (token)
            thongBao("Xin chào, " + tk.getHoTen() + "!");
            vaoTrangChu();
        }, loi -> {
            btn.setEnabled(true);
            thongBao(loi);
        });
    }

    private void vaoTrangChu() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private void moQuenMatKhau() {
        View v = getLayoutInflater().inflate(R.layout.dialog_quen_mat_khau, null);
        TextInputLayout tilSdt = v.findViewById(R.id.tilSdt);
        TextInputLayout tilEmail = v.findViewById(R.id.tilEmail);
        TextInputLayout tilMoi = v.findViewById(R.id.tilMatKhauMoi);
        KiemTra.xoaLoiKhiGo(tilSdt, tilEmail, tilMoi);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Quên mật khẩu")
                .setView(v)
                .setPositiveButton("Đặt lại", null)
                .setNegativeButton("Huỷ", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String sdt = KiemTra.chu(tilSdt);
            String email = KiemTra.chu(tilEmail);
            String moi = tilMoi.getEditText().getText().toString();
            if (!KiemTra.laSdt(sdt)) {
                KiemTra.baoLoi(tilSdt, "Số điện thoại gồm 10 số, bắt đầu bằng 0");
            } else if (!KiemTra.laEmail(email)) {
                KiemTra.baoLoi(tilEmail, "Email không hợp lệ");
            } else if (moi.length() < Constants.MAT_KHAU_TOI_THIEU) {
                KiemTra.baoLoi(tilMoi, "Mật khẩu tối thiểu " + Constants.MAT_KHAU_TOI_THIEU + " ký tự");
            } else {
                b.setEnabled(false);
                ChayNen.chay(this, () -> taiKhoanDAO.datLaiMatKhau(sdt, email, moi), ok -> {
                    b.setEnabled(true);
                    if (!ok) {
                        KiemTra.baoLoi(tilEmail, "Không tìm thấy tài khoản khớp SĐT và email này");
                        return;
                    }
                    dialog.dismiss();
                    tilTaiKhoan.getEditText().setText(sdt);
                    tilMatKhau.getEditText().setText("");
                    tilMatKhau.getEditText().requestFocus();
                    thongBaoNhe("Đã đặt lại mật khẩu, mời bạn đăng nhập");
                }, loi -> {
                    b.setEnabled(true);
                    thongBao(loi);
                });
            }
        }));
        dialog.show();
    }
}
