package com.example.datsanthethao.model;

/** Kết quả thống kê trong một khoảng ngày (Người 3 dùng). */
public class ThongKe {
    public int tongDon;
    public int soChoXacNhan;
    public int soDaXacNhan;
    public int soHoanThanh;
    public int soDaHuy;
    /** Doanh thu = tổng tiền đơn đã xác nhận + hoàn thành (giữ chỗ chưa cọc, đơn huỷ không tính). */
    public long doanhThu;
    /** Tiền đã thực nhận / còn phải thu trong số doanh thu trên. */
    public long daThu;
    public long conPhaiThu;

    /** Thống kê theo từng sân. */
    public static class TheoSan {
        public long sanId;
        public String tenSan;
        public String loaiSan;
        public int soDon;
        public long doanhThu;
    }
}
