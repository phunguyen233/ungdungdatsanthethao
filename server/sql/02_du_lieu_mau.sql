-- Dữ liệu mẫu: tài khoản chủ sân mặc định 0123456789 / admin@datsan.vn, mật khẩu 123456,
-- cùng 6 sân và 8 đơn giống dữ liệu mẫu trong app. Ngày đơn tính theo giờ Việt Nam.

do $$
declare
    tk bigint;
    s1 bigint; s2 bigint; s3 bigint; s4 bigint;
    hom_nay date := (now() at time zone 'Asia/Ho_Chi_Minh')::date;
begin
    insert into datsan.tai_khoan (ho_ten, sdt, email, mat_khau, vai_tro)
    values ('Quản lý sân', '0123456789', 'admin@datsan.vn',
            extensions.crypt('123456', extensions.gen_salt('bf', 10)), 'quan_ly')
    returning id into tk;

    insert into datsan.san (tai_khoan_id, ten_san, loai_san, gia_thue, dia_chi, mo_ta, trang_thai) values
        (tk, 'Sân bóng Thành Công 1', 'Bóng đá mini', 300000, '12 Nguyễn Trãi, Thanh Xuân, Hà Nội', 'Sân cỏ nhân tạo 7 người, có đèn chiếu sáng', 'hoat_dong')
        returning id into s1;
    insert into datsan.san (tai_khoan_id, ten_san, loai_san, gia_thue, dia_chi, mo_ta, trang_thai) values
        (tk, 'Sân bóng Thành Công 2', 'Bóng đá mini', 250000, '12 Nguyễn Trãi, Thanh Xuân, Hà Nội', 'Sân 5 người, có phòng thay đồ', 'hoat_dong')
        returning id into s2;
    insert into datsan.san (tai_khoan_id, ten_san, loai_san, gia_thue, dia_chi, mo_ta, trang_thai) values
        (tk, 'Cầu lông Hoà Bình', 'Cầu lông', 80000, '45 Láng Hạ, Đống Đa, Hà Nội', 'Sân trong nhà, sàn gỗ', 'hoat_dong')
        returning id into s3;
    insert into datsan.san (tai_khoan_id, ten_san, loai_san, gia_thue, dia_chi, mo_ta, trang_thai) values
        (tk, 'Tennis Mỹ Đình', 'Tennis', 200000, 'Đường Lê Đức Thọ, Nam Từ Liêm, Hà Nội', 'Sân cứng tiêu chuẩn', 'hoat_dong')
        returning id into s4;
    insert into datsan.san (tai_khoan_id, ten_san, loai_san, gia_thue, dia_chi, mo_ta, trang_thai) values
        (tk, 'Bóng rổ Cầu Giấy', 'Bóng rổ', 150000, '88 Xuân Thuỷ, Cầu Giấy, Hà Nội', 'Sân ngoài trời', 'bao_tri'),
        (tk, 'Pickleball Tây Hồ', 'Pickleball', 120000, '20 Lạc Long Quân, Tây Hồ, Hà Nội', '2 sân, cho thuê vợt', 'hoat_dong');

    insert into datsan.don_dat (san_id, ten_khach, sdt_khach, ghi_chu, ngay_dat, gio_bat_dau, gio_ket_thuc, don_gia, tong_tien, trang_thai) values
        (s1, 'Nguyễn Văn An',  '0912345678', '',               to_char(hom_nay - 2, 'YYYY-MM-DD'), '17:00', '19:00', 300000, 600000, 'hoan_thanh'),
        (s3, 'Trần Thị Bình',  '0987654321', '',               to_char(hom_nay - 2, 'YYYY-MM-DD'), '08:00', '09:30',  80000, 120000, 'hoan_thanh'),
        (s2, 'Lê Minh Cường',  '0901112233', 'Khách quen',     to_char(hom_nay - 1, 'YYYY-MM-DD'), '18:00', '20:00', 250000, 500000, 'hoan_thanh'),
        (s4, 'Phạm Thu Dung',  '0934556677', '',               to_char(hom_nay - 1, 'YYYY-MM-DD'), '06:00', '07:00', 200000, 200000, 'da_huy'),
        (s1, 'Hoàng Văn Em',   '0977889900', '',               to_char(hom_nay,     'YYYY-MM-DD'), '19:00', '21:00', 300000, 600000, 'da_xac_nhan'),
        (s3, 'Vũ Thị Giang',   '0966554433', '',               to_char(hom_nay,     'YYYY-MM-DD'), '15:00', '16:00',  80000,  80000, 'cho_xac_nhan'),
        (s1, 'Đỗ Quang Huy',   '0923456789', 'Cần thêm áo bib', to_char(hom_nay + 1, 'YYYY-MM-DD'), '17:30', '19:00', 300000, 450000, 'cho_xac_nhan'),
        (s4, 'Bùi Ngọc Lan',   '0945678123', '',               to_char(hom_nay + 1, 'YYYY-MM-DD'), '07:00', '09:00', 200000, 400000, 'da_xac_nhan');
end $$;
