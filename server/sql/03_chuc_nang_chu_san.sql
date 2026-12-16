-- Bổ sung chức năng cho chủ sân (chỉ THÊM cột/bảng, server cũ vẫn chạy được trong lúc chuyển):
--  * Sân: giờ mở/đóng cửa riêng, giá giờ vàng (khung giờ + cả ngày cuối tuần)
--  * Đơn: số tiền đã thu (cọc / thanh toán), thuộc lịch cố định nào
--  * Lịch cố định hằng tuần
--  * Mã OTP đặt lại mật khẩu (gửi qua email)

alter table datsan.san
    add column gio_mo_cua     text not null default '06:00' check (gio_mo_cua ~ '^\d{2}:\d{2}$'),
    add column gio_dong_cua   text not null default '22:00' check (gio_dong_cua ~ '^\d{2}:\d{2}$'),
    add column gia_gio_vang   bigint check (gia_gio_vang >= 0),           -- null = không có giá giờ vàng
    add column gio_vang_tu    text not null default '17:00' check (gio_vang_tu ~ '^\d{2}:\d{2}$'),
    add column gio_vang_den   text not null default '22:00' check (gio_vang_den ~ '^\d{2}:\d{2}$'),
    add column vang_cuoi_tuan boolean not null default true,              -- thứ 7, CN tính giá vàng cả ngày
    add constraint san_gio_mo_cua_hop_le check (gio_dong_cua > gio_mo_cua);

create table datsan.lich_co_dinh (
    id           bigint generated always as identity primary key,
    san_id       bigint not null references datsan.san (id) on delete restrict,
    ten_khach    text not null,
    sdt_khach    text not null,
    thu          int[] not null,                -- 1 = thứ 2 ... 7 = chủ nhật
    gio_bat_dau  text not null,
    gio_ket_thuc text not null,
    tu_ngay      text not null,
    den_ngay     text not null,
    ngay_tao     timestamptz not null default now()
);
create index idx_lich_co_dinh_san on datsan.lich_co_dinh (san_id);

alter table datsan.don_dat
    add column da_thu          bigint not null default 0 check (da_thu >= 0),
    add column lich_co_dinh_id bigint references datsan.lich_co_dinh (id) on delete set null;
create index idx_don_lich_co_dinh on datsan.don_dat (lich_co_dinh_id) where lich_co_dinh_id is not null;
create index idx_don_sdt on datsan.don_dat (sdt_khach);

create table datsan.ma_dat_lai_mat_khau (
    tai_khoan_id bigint primary key references datsan.tai_khoan (id) on delete cascade,
    ma_bam       text not null,                 -- bcrypt của mã 6 số
    het_han      timestamptz not null,
    so_lan_sai   int not null default 0,
    tao_luc      timestamptz not null default now()
);

-- Đơn cũ đã hoàn thành coi như đã thu đủ
update datsan.don_dat set da_thu = tong_tien where trang_thai = 'hoan_thanh';

grant select, insert, update, delete on datsan.lich_co_dinh, datsan.ma_dat_lai_mat_khau to datsan_api;
