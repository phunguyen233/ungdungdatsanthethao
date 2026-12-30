package com.example.datsanthethao.ui.chung.taikhoan;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseActivity;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.ViDAO;
import com.example.datsanthethao.data.ViDAO.TienVao;
import com.example.datsanthethao.data.ViDAO.Vi;
import com.example.datsanthethao.data.ViDAO.YeuCauRut;
import com.example.datsanthethao.model.TaiKhoan;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Ví cá nhân của chủ sân và khách hàng.
 * - Chủ sân: khách chuyển khoản vào tài khoản Booking Sport; tiền mỗi đơn "chờ tới giờ chơi", qua giờ chơi thì vào
 *   số dư khả dụng. Đơn bị huỷ có hoàn tiền thì phần hoàn trừ khỏi ví này và vào ví khách.
 * - Khách hàng: tiền hoàn (huỷ trước 24 giờ, chủ sân huỷ, chuyển thừa) vào ví ngay.
 * Rút tiền: tạo yêu cầu (tiền bị giữ) -> Admin chuyển khoản tay -> xác nhận.
 */
public class ViActivity extends BaseActivity {

    private ViDAO dao;
    private SwipeRefreshLayout keo;
    private TextView tvKhaDung, tvChoGioChoi, tvDangChoRut, tvDaRut, tvTaiKhoan;
    private MaterialButton btnRut;
    private LinearLayout khungRut, khungTienVao;
    private Vi vi;
    private boolean laKhach;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vi);
        TaiKhoan tk = PhienDangNhap.layTaiKhoan(this);
        laKhach = tk != null && tk.laKhach();
        datTieuDe(laKhach ? "Ví của tôi" : "Ví Booking Sport", true);
        if (laKhach) {
            findViewById(R.id.hangChoGioChoi).setVisibility(View.GONE);
            findViewById(R.id.hangDaHoan).setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.tvMoTaVi)).setText("Huỷ đơn trước giờ chơi từ 24 giờ, hoặc chủ sân huỷ đơn, "
                    + "thì tiền bạn đã chuyển vào ví này ngay. Khai tài khoản ngân hàng rồi bấm Rút tiền, Booking Sport chuyển khoản cho bạn.");
            ((TextView) findViewById(R.id.tvTieuDeTienVao)).setText("Tiền hoàn về ví");
        }
        dao = new ViDAO(this);
        keo = findViewById(R.id.lamMoi);
        keo.setOnRefreshListener(this::taiLai);
        tvKhaDung = findViewById(R.id.tvKhaDung);
        tvChoGioChoi = findViewById(R.id.tvChoGioChoi);
        tvDangChoRut = findViewById(R.id.tvDangChoRut);
        tvDaRut = findViewById(R.id.tvDaRut);
        tvTaiKhoan = findViewById(R.id.tvTaiKhoanRut);
        btnRut = findViewById(R.id.btnRutTien);
        khungRut = findViewById(R.id.khungRut);
        khungTienVao = findViewById(R.id.khungTienVao);
        findViewById(R.id.btnSuaTaiKhoan).setOnClickListener(v -> moTaiKhoan());
        btnRut.setOnClickListener(v -> hoiRut());
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiLai(); // quay lại từ màn sửa tài khoản
    }

    private void taiLai() {
        keo.setRefreshing(true);
        ChayNen.chay(this, dao::lay, this::hien, loi -> {
            keo.setRefreshing(false);
            thongBao(loi);
        });
    }

    private void moTaiKhoan() {
        startActivity(new Intent(this, NhanTienActivity.class));
    }

    private void hien(Vi v) {
        vi = v;
        keo.setRefreshing(false);
        tvKhaDung.setText(FormatUtils.tien(v.khaDung));
        tvChoGioChoi.setText(FormatUtils.tien(v.choGioChoi));
        ((TextView) findViewById(R.id.tvTongHoan)).setText(FormatUtils.tien(v.tienHoan));
        // Chủ sân từng là khách: vẫn còn tiền hoàn trong ví thì cho xem
        if (!laKhach) findViewById(R.id.hangDaHoan).setVisibility(v.tienHoan > 0 ? View.VISIBLE : View.GONE);
        tvDangChoRut.setText(FormatUtils.tien(v.dangChoRut));
        tvDaRut.setText(FormatUtils.tien(v.daRut));
        tvTaiKhoan.setText(v.daKhaiTaiKhoan()
                ? v.nganHang + " · " + v.soTaiKhoan + "\n" + v.chuTaiKhoan
                : "Chưa khai tài khoản. Bấm \"Sửa\" để thêm trước khi rút tiền.");
        tvTaiKhoan.setTextColor(UiUtils.mau(this, v.daKhaiTaiKhoan() ? R.color.chu_chinh : R.color.cam));
        YeuCauRut dangCho = v.yeuCauDangCho();
        btnRut.setEnabled(dangCho == null && v.khaDung >= v.rutToiThieu);
        btnRut.setText(dangCho != null ? "Đang có yêu cầu chờ xử lý"
                : v.khaDung < v.rutToiThieu ? "Chưa đủ " + FormatUtils.tien(v.rutToiThieu) + " để rút" : "Rút tiền");

        khungRut.removeAllViews();
        if (v.rutTien.isEmpty()) khungRut.addView(chu("Chưa có yêu cầu rút nào.", R.color.chu_phu, false));
        for (YeuCauRut r : v.rutTien) khungRut.addView(theRut(r));

        khungTienVao.removeAllViews();
        for (TienVao t : v.tienHoanVao) khungTienVao.addView(theTienHoan(t));
        if (v.tienVao.isEmpty() && v.tienHoanVao.isEmpty()) {
            khungTienVao.addView(chu(laKhach ? "Chưa có khoản hoàn nào." : "Chưa có tiền khách chuyển qua app.", R.color.chu_phu, false));
        }
        for (TienVao t : v.tienVao) khungTienVao.addView(theTienVao(t));
    }

    private View theRut(YeuCauRut r) {
        LinearLayout the = the();
        int mau = r.dangCho() ? R.color.cam : YeuCauRut.HOAN_THANH.equals(r.trangThai) ? R.color.xanh_chinh : R.color.chu_phu;
        the.addView(hang(r.ma + " · " + FormatUtils.tien(r.soTien), r.tenTrangThai(), mau));
        StringBuilder sb = new StringBuilder(r.nganHang + " · " + r.soTaiKhoan + " · " + r.chuTaiKhoan);
        sb.append("\nGửi lúc ").append(gio(r.taoLuc));
        if (r.maGiaoDich != null) sb.append("\nMã giao dịch: ").append(r.maGiaoDich).append(" · ").append(gio(r.xuLyLuc));
        if (r.lyDo != null) sb.append("\nLý do: ").append(r.lyDo);
        the.addView(chu(sb.toString(), R.color.chu_phu, false));
        if (r.dangCho()) {
            MaterialButton b = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setText("Huỷ yêu cầu");
            b.setTextColor(UiUtils.mau(this, R.color.mau_do));
            b.setOnClickListener(x -> new MaterialAlertDialogBuilder(this)
                    .setTitle("Huỷ yêu cầu " + r.ma + "?")
                    .setMessage(FormatUtils.tien(r.soTien) + " sẽ trở lại số dư khả dụng.")
                    .setPositiveButton("Huỷ yêu cầu", (d, w) -> ChayNen.chay(this, () -> dao.huyRut(r.id), moi -> {
                        thongBao("Đã huỷ yêu cầu rút");
                        hien(moi);
                    }, this::thongBao))
                    .setNegativeButton("Quay lại", null)
                    .show());
            the.addView(b);
        }
        return the;
    }

    /** yyyy-MM-dd HH:mm:ss -> "HH:mm – dd/MM/yyyy". */
    private static String gio(String thoiDiem) {
        if (thoiDiem == null || thoiDiem.length() < 16) return thoiDiem == null ? "" : thoiDiem;
        return thoiDiem.substring(11, 16) + " – " + FormatUtils.ngayDbSangVn(thoiDiem.substring(0, 10));
    }

    private View theTienVao(TienVao t) {
        LinearLayout the = the();
        the.addView(hang(t.tenSan + " · " + t.tenKhach, "+" + FormatUtils.tien(t.soTien + t.hoanKhach),
                t.soTien == 0 ? R.color.chu_phu : t.daVeVi ? R.color.xanh_chinh : R.color.cam));
        if (t.hoanKhach > 0) {
            the.addView(hang("Trừ hoàn về ví khách", "−" + FormatUtils.tien(t.hoanKhach), R.color.mau_do));
        }
        the.addView(chu(lich(t) + (t.soTien == 0 ? " · đã hoàn hết cho khách" : (t.hoanKhach > 0 ? " · còn "
                + FormatUtils.tien(t.soTien) : "") + (t.daVeVi ? " · đã về ví" : " · chờ tới giờ chơi")), R.color.chu_phu, false));
        return the;
    }

    /** Khách: 1 khoản hoàn đã vào ví. */
    private View theTienHoan(TienVao t) {
        LinearLayout the = the();
        the.addView(hang("Hoàn tiền đơn #" + t.donId, "+" + FormatUtils.tien(t.soTien), R.color.xanh_chinh));
        the.addView(chu(t.tenSan + (t.tenCoSo == null ? "" : " · " + t.tenCoSo) + "\n" + lich(t), R.color.chu_phu, false));
        return the;
    }

    private static String lich(TienVao t) {
        return FormatUtils.ngayDbSangVn(t.ngayDat) + " " + t.gioBatDau + "–" + t.gioKetThuc;
    }

    /** Hộp thoại nhập số tiền rút (mặc định = toàn bộ khả dụng). */
    private void hoiRut() {
        if (vi == null) return;
        if (!vi.daKhaiTaiKhoan()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Chưa có tài khoản nhận tiền")
                    .setMessage("Khai tài khoản ngân hàng để Admin chuyển tiền rút cho bạn.")
                    .setPositiveButton("Khai ngay", (d, w) -> moTaiKhoan())
                    .setNegativeButton("Để sau", null)
                    .show();
            return;
        }
        TextInputLayout til = new TextInputLayout(this);
        til.setHint("Số tiền (tối đa " + FormatUtils.tien(vi.khaDung) + ")");
        TextInputEditText edt = new TextInputEditText(til.getContext());
        edt.setInputType(InputType.TYPE_CLASS_NUMBER);
        edt.setText(String.valueOf(vi.khaDung));
        til.addView(edt);
        FrameLayout khung = new FrameLayout(this);
        int le = UiUtils.dp(this, 24);
        khung.setPadding(le, UiUtils.dp(this, 8), le, 0);
        khung.addView(til);
        KiemTra.xoaLoiKhiGo(til);
        AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle("Rút tiền")
                .setMessage("Về " + vi.nganHang + " · " + vi.soTaiKhoan + " · " + vi.chuTaiKhoan
                        + ".\nSố tiền bị giữ lại tới khi Admin chuyển khoản xong.")
                .setView(khung)
                .setPositiveButton("Gửi yêu cầu", null)
                .setNegativeButton("Huỷ", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            long soTien;
            try {
                soTien = Long.parseLong(KiemTra.chu(til).replaceAll("[^0-9]", ""));
            } catch (NumberFormatException e) {
                soTien = 0;
            }
            if (soTien < vi.rutToiThieu) {
                KiemTra.baoLoi(til, "Tối thiểu " + FormatUtils.tien(vi.rutToiThieu));
                return;
            }
            if (soTien > vi.khaDung) {
                KiemTra.baoLoi(til, "Vượt số dư khả dụng");
                return;
            }
            d.dismiss();
            long st = soTien;
            ChayNen.chay(this, () -> dao.rut(st), moi -> {
                thongBao("Đã gửi yêu cầu rút " + FormatUtils.tien(st) + ". Admin sẽ chuyển khoản cho bạn.");
                hien(moi);
            }, this::thongBao);
        }));
        d.show();
    }

    // ===== Dựng giao diện =====

    private LinearLayout the() {
        LinearLayout the = new LinearLayout(this);
        the.setOrientation(LinearLayout.VERTICAL);
        the.setBackgroundResource(R.drawable.bg_the);
        int p = UiUtils.dp(this, 14);
        the.setPadding(p, p, p, UiUtils.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiUtils.dp(this, 8);
        the.setLayoutParams(lp);
        return the;
    }

    private View hang(String trai, String phai, int mauPhai) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        TextView a = chu(trai, R.color.chu_chinh, true);
        a.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView b = chu(phai, mauPhai, true);
        b.setPadding(UiUtils.dp(this, 8), 0, 0, 0);
        h.addView(a);
        h.addView(b);
        return h;
    }

    private TextView chu(String noiDung, int mau, boolean dam) {
        TextView tv = new TextView(this);
        tv.setText(noiDung);
        tv.setTextSize(13);
        tv.setTextColor(UiUtils.mau(this, mau));
        if (dam) tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        tv.setPadding(0, UiUtils.dp(this, 2), 0, UiUtils.dp(this, 2));
        return tv;
    }
}
