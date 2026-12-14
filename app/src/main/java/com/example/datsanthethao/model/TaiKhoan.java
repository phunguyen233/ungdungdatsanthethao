package com.example.datsanthethao.model;

/** Tài khoản nhân viên / quản lý – ánh xạ bảng "tai_khoan". Không chứa mật khẩu. */
public class TaiKhoan {
    private long id;
    private String hoTen;
    private String sdt;
    private String email;
    private String vaiTro;     // Constants.VAI_TRO_*
    private String ngayTao;    // yyyy-MM-dd HH:mm:ss

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }

    public String getSdt() { return sdt; }
    public void setSdt(String sdt) { this.sdt = sdt; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getVaiTro() { return vaiTro; }
    public void setVaiTro(String vaiTro) { this.vaiTro = vaiTro; }

    public String getNgayTao() { return ngayTao; }
    public void setNgayTao(String ngayTao) { this.ngayTao = ngayTao; }
}
