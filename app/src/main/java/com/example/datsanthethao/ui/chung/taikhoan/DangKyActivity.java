package com.example.datsanthethao.ui.chung.taikhoan;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.core.graphics.Insets;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.data.TaiKhoanDAO;
import com.example.datsanthethao.common.PhienDangNhap;
import com.google.android.material.textfield.TextInputLayout;

/** Đăng ký tài khoản chủ sân (dữ liệu riêng, bắt đầu trống). Đăng ký xong tự đăng nhập và vào Trang chủ. */
public class DangKyActivity extends BaseActivity {

    private TextInputLayout tilHoTen, tilSdt, tilEmail, tilMatKhau, tilNhapLai, tilTenCoSo, tilDiaChiCoSo;
    private com.google.android.material.button.MaterialButtonToggleGroup nhomLoai;
    private CheckBox cbDongY;
    private View vungTren, vungForm;
    private int dauTren, dauDuoi;

    @Override
    protected boolean coThanhTieuDe() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dang_ky);
        iconThanhTrangThaiToi(false);

        vungTren = findViewById(R.id.vungTren);
        vungForm = findViewById(R.id.vungForm);
        dauTren = vungTren.getPaddingTop();
        dauDuoi = vungForm.getPaddingBottom();

        tilHoTen = findViewById(R.id.tilHoTen);
        tilSdt = findViewById(R.id.tilSdt);
        tilEmail = findViewById(R.id.tilEmail);
        tilMatKhau = findViewById(R.id.tilMatKhau);
        tilNhapLai = findViewById(R.id.tilNhapLai);
        cbDongY = findViewById(R.id.cbDongY);
        tilTenCoSo = findViewById(R.id.tilTenCoSo);
        tilDiaChiCoSo = findViewById(R.id.tilDiaChiCoSo);
        KiemTra.xoaLoiKhiGo(tilHoTen, tilSdt, tilEmail, tilMatKhau, tilNhapLai, tilTenCoSo, tilDiaChiCoSo);

        // Khách hàng (mặc định) / Chủ sân: chủ sân điền thêm thông tin cơ sở
        nhomLoai = findViewById(R.id.nhomLoaiTaiKhoan);
        nhomLoai.check(R.id.btnLaKhach);
        nhomLoai.addOnButtonCheckedListener((g, id, chon) -> {
            if (chon) findViewById(R.id.khungCoSo).setVisibility(id == R.id.btnLaChuSan ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.btnQuayLai).setOnClickListener(v -> finish());
        findViewById(R.id.tvDangNhap).setOnClickListener(v -> finish());
        findViewById(R.id.btnDangKy).setOnClickListener(v -> dangKy());
        ((TextView) findViewById(R.id.edtNhapLai)).setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                dangKy();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void apDungInset(View goc, Insets he) {
        goc.setPadding(he.left, 0, he.right, 0);
        vungTren.setPadding(vungTren.getPaddingLeft(), dauTren + he.top, vungTren.getPaddingRight(), vungTren.getPaddingBottom());
        vungForm.setPadding(vungForm.getPaddingLeft(), vungForm.getPaddingTop(), vungForm.getPaddingRight(), dauDuoi + he.bottom);
    }

    private void dangKy() {
        String hoTen = KiemTra.chu(tilHoTen);
        String sdt = KiemTra.chu(tilSdt);
        String email = KiemTra.chu(tilEmail);
        String matKhau = tilMatKhau.getEditText().getText().toString();
        String nhapLai = tilNhapLai.getEditText().getText().toString();

        if (hoTen.length() < 2) {
            KiemTra.baoLoi(tilHoTen, "Vui lòng nhập họ tên");
            return;
        }
        if (!KiemTra.laSdt(sdt)) {
            KiemTra.baoLoi(tilSdt, "Số điện thoại gồm 10 số, bắt đầu bằng 0");
            return;
        }
        if (!KiemTra.laEmail(email)) {
            KiemTra.baoLoi(tilEmail, "Email không hợp lệ");
            return;
        }
        if (matKhau.length() < Constants.MAT_KHAU_TOI_THIEU) {
            KiemTra.baoLoi(tilMatKhau, "Mật khẩu tối thiểu " + Constants.MAT_KHAU_TOI_THIEU + " ký tự");
            return;
        }
        if (!matKhau.equals(nhapLai)) {
            KiemTra.baoLoi(tilNhapLai, "Mật khẩu nhập lại không khớp");
            return;
        }
        boolean laChuSan = nhomLoai.getCheckedButtonId() == R.id.btnLaChuSan;
        String tenCoSo = laChuSan ? KiemTra.chu(tilTenCoSo) : null;
        String diaChiCoSo = laChuSan ? KiemTra.chu(tilDiaChiCoSo) : null;
        // Cơ sở đầu tiên không bắt buộc, nhưng đã nhập tên thì phải có địa chỉ (và ngược lại)
        if (laChuSan && tenCoSo.isEmpty() && !diaChiCoSo.isEmpty()) {
            KiemTra.baoLoi(tilTenCoSo, "Nhập tên cơ sở");
            return;
        }
        if (laChuSan && diaChiCoSo.isEmpty() && !tenCoSo.isEmpty()) {
            KiemTra.baoLoi(tilDiaChiCoSo, "Nhập địa chỉ cơ sở");
            return;
        }
        if (!cbDongY.isChecked()) {
            thongBaoNhe("Bạn cần đồng ý với điều khoản sử dụng");
            return;
        }

        TaiKhoanDAO dao = new TaiKhoanDAO(this);
        View btn = findViewById(R.id.btnDangKy);
        btn.setEnabled(false);
        ChayNen.chay(this, () -> dao.dangKy(hoTen, sdt, email, matKhau, tenCoSo, diaChiCoSo), kq -> {
            btn.setEnabled(true);
            if (kq == TaiKhoanDAO.DK_TRUNG_SDT) {
                KiemTra.baoLoi(tilSdt, "Số điện thoại đã được đăng ký");
                return;
            }
            if (kq == TaiKhoanDAO.DK_TRUNG_EMAIL) {
                KiemTra.baoLoi(tilEmail, "Email đã được đăng ký");
                return;
            }
            if (kq != TaiKhoanDAO.DK_THANH_CONG) {
                thongBaoNhe("Đăng ký thất bại, vui lòng thử lại");
                return;
            }
            // Đăng ký thành công thì TaiKhoanDAO đã tự đăng nhập (lưu token)
            thongBao(laChuSan ? "Đăng ký thành công. Tài khoản chủ sân đang chờ duyệt." : "Đăng ký thành công. Chào mừng " + hoTen + "!");
            Intent i = new Intent(this, PhienDangNhap.manChinh(this));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        }, loi -> {
            btn.setEnabled(true);
            thongBao(loi);
        });
    }
}
