package com.example.datsanthethao.ui.taikhoan;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.example.datsanthethao.R;
import com.example.datsanthethao.common.BaseFragment;
import com.example.datsanthethao.common.ChayNen;
import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.KiemTra;
import com.example.datsanthethao.common.PhienDangNhap;
import com.example.datsanthethao.common.UiUtils;
import com.example.datsanthethao.data.TaiKhoanDAO;
import com.example.datsanthethao.model.TaiKhoan;
import com.example.datsanthethao.ui.dondat.ThongKeActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

/** TAB TÀI KHOẢN: thông tin cá nhân, sửa thông tin, đổi mật khẩu, đăng xuất. */
public class TaiKhoanFragment extends BaseFragment {

    private androidx.core.widget.NestedScrollView cuon;
    private View nenThanhTrangThai, vungTren;

    private TextView tvAvatar, tvHoTen, tvVaiTro, tvSdt, tvEmail, tvNgayThamGia;
    private TaiKhoanDAO taiKhoanDAO;
    private TaiKhoan taiKhoan;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tai_khoan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        taiKhoanDAO = new TaiKhoanDAO(requireContext());
        UiUtils.chenInsetTren(v.findViewById(R.id.vungTren));
        cuon = v.findViewById(R.id.cuonTaiKhoan);
        nenThanhTrangThai = v.findViewById(R.id.nenThanhTrangThai);
        vungTren = v.findViewById(R.id.vungTren);
        UiUtils.ganNenThanhTrangThai(cuon, nenThanhTrangThai, vungTren, requireActivity());
        tvAvatar = v.findViewById(R.id.tvAvatar);
        tvHoTen = v.findViewById(R.id.tvHoTen);
        tvVaiTro = v.findViewById(R.id.tvVaiTro);
        tvSdt = v.findViewById(R.id.tvSdt);
        tvEmail = v.findViewById(R.id.tvEmail);
        tvNgayThamGia = v.findViewById(R.id.tvNgayThamGia);
        tvVaiTro.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_shield_nho_trang, 0, 0, 0);

        ganMuc(v.findViewById(R.id.mucSuaThongTin), R.drawable.ic_edit, R.color.xanh_duong,
                "Sửa thông tin cá nhân", "Họ tên, email", x -> suaThongTin());
        ganMuc(v.findViewById(R.id.mucDoiMatKhau), R.drawable.ic_lock, R.color.cam,
                "Đổi mật khẩu", "Nên đổi định kỳ để bảo mật", x -> doiMatKhau());
        // Mục "Quản lý" theo vai trò: chủ sân = cơ sở + thống kê; Super Admin = danh mục chung; khách = ẩn
        com.example.datsanthethao.model.TaiKhoan tk = PhienDangNhap.layTaiKhoan(requireContext());
        if (tk != null && tk.laQuanTri()) {
            ganMuc(v.findViewById(R.id.mucDanhMuc), R.drawable.ic_san, R.color.xanh_ngoc,
                    "Danh mục sân", "Loại sân dùng chung cho mọi cơ sở",
                    x -> startActivity(new Intent(requireContext(),
                            com.example.datsanthethao.ui.danhmuc.DanhMucSanActivity.class)));
            v.findViewById(R.id.mucThongKe).setVisibility(View.GONE);
            v.findViewById(R.id.vachThongKe).setVisibility(View.GONE);
            v.findViewById(R.id.mucNhanTien).setVisibility(View.GONE);
            v.findViewById(R.id.vachNhanTien).setVisibility(View.GONE);
        } else if (tk != null && tk.laKhach()) {
            // Khách có sân cho thuê: đăng ký làm chủ sân ngay trong tài khoản này
            ((TextView) v.findViewById(R.id.tvNhomQuanLy)).setText("Kinh doanh sân");
            ganMuc(v.findViewById(R.id.mucDanhMuc), R.drawable.ic_shield, R.color.xanh_chinh,
                    "Đăng ký làm chủ sân", "Có sân cho thuê? Đưa sân của bạn lên Booking Sport", x -> troThanhChuSan());
            v.findViewById(R.id.mucThongKe).setVisibility(View.GONE);
            v.findViewById(R.id.vachThongKe).setVisibility(View.GONE);
            v.findViewById(R.id.mucNhanTien).setVisibility(View.GONE);
            v.findViewById(R.id.vachNhanTien).setVisibility(View.GONE);
        } else {
            ganMuc(v.findViewById(R.id.mucDanhMuc), R.drawable.ic_san, R.color.xanh_ngoc,
                    "Cơ sở của tôi", "Thêm cơ sở ở nhiều nơi, ghim vị trí, tạm ngừng",
                    x -> startActivity(new Intent(requireContext(),
                            com.example.datsanthethao.ui.coso.CoSoActivity.class)));
            ganMuc(v.findViewById(R.id.mucNhanTien), R.drawable.ic_money, R.color.cam,
                    "Ví Booking Sport", "Tiền khách chuyển qua app, rút về tài khoản của bạn",
                    x -> startActivity(new Intent(requireContext(), ViActivity.class)));
            ganMuc(v.findViewById(R.id.mucThongKe), R.drawable.ic_chart, R.color.tim,
                    "Báo cáo & thống kê", "Doanh thu, số đơn theo sân",
                    x -> startActivity(new Intent(requireContext(), ThongKeActivity.class)));
        }
        ganMuc(v.findViewById(R.id.mucGioiThieu), R.drawable.ic_info, R.color.xanh_chinh,
                "Giới thiệu ứng dụng", "Phiên bản, quy định đặt sân", x -> gioiThieu());

        ((TextView) v.findViewById(R.id.tvPhienBan)).setText(getString(R.string.app_name) + " · Phiên bản 1.0");
        v.findViewById(R.id.btnDangXuat).setOnClickListener(x -> dangXuat());
    }

    private void ganMuc(View muc, @DrawableRes int icon, @ColorRes int mau, String ten, String moTa,
                        View.OnClickListener khiBam) {
        ImageView iv = muc.findViewById(R.id.ivIcon);
        iv.setImageResource(icon);
        UiUtils.toIcon(iv, mau);
        ((TextView) muc.findViewById(R.id.tvTen)).setText(ten);
        ((TextView) muc.findViewById(R.id.tvMoTa)).setText(moTa);
        muc.setOnClickListener(khiBam);
    }

    @Override
    protected void lamMoi() {
        cuon.post(() -> UiUtils.capNhatNenThanhTrangThai(cuon, nenThanhTrangThai, vungTren, requireActivity()));
        taiKhoan = PhienDangNhap.layTaiKhoan(requireContext());
        if (taiKhoan == null) {
            veDangNhap();
            return;
        }
        tvAvatar.setText(UiUtils.chuCaiDau(taiKhoan.getHoTen()));
        tvHoTen.setText(taiKhoan.getHoTen());
        tvVaiTro.setText(Constants.tenVaiTro(taiKhoan.getVaiTro()));
        tvSdt.setText(taiKhoan.getSdt());
        tvEmail.setText(taiKhoan.getEmail());
        String ngayTao = taiKhoan.getNgayTao();
        tvNgayThamGia.setText(ngayTao != null && ngayTao.length() >= 10
                ? FormatUtils.ngayDbSangVn(ngayTao.substring(0, 10)) : "—");
    }

    /** Khách -> chủ sân (chờ Super Admin duyệt tài khoản). Cơ sở đầu tiên có thể bỏ trống, thêm sau. */
    private void troThanhChuSan() {
        View v = getLayoutInflater().inflate(R.layout.dialog_co_so, null);
        v.findViewById(R.id.tilSdtCoSo).setVisibility(View.GONE);
        v.findViewById(R.id.tilMoTaCoSo).setVisibility(View.GONE);
        v.findViewById(R.id.tilPhanTramCoc).setVisibility(View.GONE);
        v.findViewById(R.id.khungViTri).setVisibility(View.GONE);
        TextInputLayout tilTen = v.findViewById(R.id.tilTenCoSo);
        TextInputLayout tilDiaChi = v.findViewById(R.id.tilDiaChiCoSo);
        tilTen.setHint("Tên cơ sở (không bắt buộc)");
        tilDiaChi.setHint("Địa chỉ cơ sở (không bắt buộc)");
        KiemTra.xoaLoiKhiGo(tilTen, tilDiaChi);
        AlertDialog d = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Đăng ký làm chủ sân")
                .setMessage("Tài khoản của bạn sẽ chuyển sang chủ sân và chờ quản trị Booking Sport duyệt. "
                        + "Sau đó bạn tự thêm bao nhiêu cơ sở cũng được. Các đơn bạn đã đặt vẫn được giữ.")
                .setView(v)
                .setPositiveButton("Gửi đăng ký", null)
                .setNegativeButton("Huỷ", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String ten = KiemTra.chu(tilTen);
            String diaChi = KiemTra.chu(tilDiaChi);
            if (ten.isEmpty() && !diaChi.isEmpty()) {
                KiemTra.baoLoi(tilTen, "Nhập tên cơ sở");
                return;
            }
            if (diaChi.isEmpty() && !ten.isEmpty()) {
                KiemTra.baoLoi(tilDiaChi, "Nhập địa chỉ cơ sở");
                return;
            }
            b.setEnabled(false);
            ChayNen.chay(this, () -> new com.example.datsanthethao.data.KhachHangDAO(requireContext())
                    .troThanhChuSan(ten, diaChi), moi -> {
                d.dismiss();
                PhienDangNhap.capNhatTaiKhoan(requireContext(), moi);
                thongBao("Đã gửi đăng ký chủ sân. Chờ quản trị duyệt nhé!");
                Intent i = new Intent(requireContext(), PhienDangNhap.manChinh(requireContext()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
            }, loi -> {
                b.setEnabled(true);
                thongBao(loi);
            });
        }));
        d.show();
    }

    private void suaThongTin() {
        View v = getLayoutInflater().inflate(R.layout.dialog_sua_thong_tin, null);
        TextInputLayout tilHoTen = v.findViewById(R.id.tilHoTen);
        TextInputLayout tilEmail = v.findViewById(R.id.tilEmail);
        tilHoTen.getEditText().setText(taiKhoan.getHoTen());
        tilEmail.getEditText().setText(taiKhoan.getEmail());
        KiemTra.xoaLoiKhiGo(tilHoTen, tilEmail);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sửa thông tin cá nhân")
                .setView(v)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Huỷ", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String hoTen = KiemTra.chu(tilHoTen);
            String email = KiemTra.chu(tilEmail);
            if (hoTen.length() < 2) {
                KiemTra.baoLoi(tilHoTen, "Vui lòng nhập họ tên");
                return;
            }
            if (!KiemTra.laEmail(email)) {
                KiemTra.baoLoi(tilEmail, "Email không hợp lệ");
                return;
            }
            b.setEnabled(false);
            ChayNen.chay(this, () -> taiKhoanDAO.capNhatThongTin(hoTen, email), kq -> {
                b.setEnabled(true);
                if (kq == TaiKhoanDAO.DK_TRUNG_EMAIL) {
                    KiemTra.baoLoi(tilEmail, "Email đã được tài khoản khác sử dụng");
                    return;
                }
                dialog.dismiss();
                thongBao(kq == TaiKhoanDAO.DK_THANH_CONG ? "Đã cập nhật thông tin" : "Cập nhật thất bại");
                lamMoi();
            }, loi -> {
                b.setEnabled(true);
                thongBao(loi);
            });
        }));
        dialog.show();
    }

    private void doiMatKhau() {
        View v = getLayoutInflater().inflate(R.layout.dialog_doi_mat_khau, null);
        TextInputLayout tilCu = v.findViewById(R.id.tilMatKhauCu);
        TextInputLayout tilMoi = v.findViewById(R.id.tilMatKhauMoi);
        TextInputLayout tilNhapLai = v.findViewById(R.id.tilNhapLai);
        KiemTra.xoaLoiKhiGo(tilCu, tilMoi, tilNhapLai);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Đổi mật khẩu")
                .setView(v)
                .setPositiveButton("Đổi mật khẩu", null)
                .setNegativeButton("Huỷ", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String cu = tilCu.getEditText().getText().toString();
            String moi = tilMoi.getEditText().getText().toString();
            String nhapLai = tilNhapLai.getEditText().getText().toString();
            if (cu.isEmpty()) {
                KiemTra.baoLoi(tilCu, "Vui lòng nhập mật khẩu hiện tại");
            } else if (moi.length() < Constants.MAT_KHAU_TOI_THIEU) {
                KiemTra.baoLoi(tilMoi, "Mật khẩu tối thiểu " + Constants.MAT_KHAU_TOI_THIEU + " ký tự");
            } else if (moi.equals(cu)) {
                KiemTra.baoLoi(tilMoi, "Mật khẩu mới phải khác mật khẩu hiện tại");
            } else if (!moi.equals(nhapLai)) {
                KiemTra.baoLoi(tilNhapLai, "Mật khẩu nhập lại không khớp");
            } else {
                b.setEnabled(false);
                ChayNen.chay(this, () -> taiKhoanDAO.doiMatKhau(cu, moi), ok -> {
                    b.setEnabled(true);
                    if (!ok) {
                        KiemTra.baoLoi(tilCu, "Mật khẩu hiện tại không đúng");
                        return;
                    }
                    dialog.dismiss();
                    thongBao("Đã đổi mật khẩu");
                }, loi -> {
                    b.setEnabled(true);
                    thongBao(loi);
                });
            }
        }));
        dialog.show();
    }

    private void gioiThieu() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.app_name))
                .setMessage("Booking Sport: khách hàng tìm và đặt sân ở nhiều cơ sở; chủ sân quản lý sân, lịch đặt, doanh thu; "
                        + "quản trị hệ thống duyệt chủ sân, khoá cơ sở vi phạm và quản lý tài khoản.\n\n"
                        + "• Giờ mở cửa và giá giờ vàng: cài riêng cho từng sân\n"
                        + "• Đặt tối thiểu " + Constants.THOI_LUONG_TOI_THIEU_PHUT + " phút, bước "
                        + Constants.BUOC_PHUT + " phút\n"
                        + "• Đơn đã huỷ sẽ mở lại khung giờ cho khách khác\n\n"
                        + "Phiên bản 1.0")
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void dangXuat() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc muốn đăng xuất khỏi tài khoản này?")
                .setPositiveButton("Đăng xuất", (d, w) -> {
                    PhienDangNhap.dangXuat(requireContext());
                    veDangNhap();
                })
                .setNegativeButton("Huỷ", null)
                .show();
    }

    private void veDangNhap() {
        Intent i = new Intent(requireContext(), DangNhapActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        requireActivity().finish();
    }
}
