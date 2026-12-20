-- CSDL online cho app Đặt Sân Thể Thao (Supabase / PostgreSQL).
-- Cùng cấu trúc với SQLite trong app (DatabaseHelper.java v3), đặt trong schema riêng "datsan"
-- để KHÔNG lộ ra REST API công khai của Supabase: chỉ server trên Render đọc/ghi được.

create schema if not exists datsan;

create table datsan.tai_khoan (
    id         bigint generated always as identity primary key,
    ho_ten     text not null,
    sdt        text not null unique,
    email      text not null,
    mat_khau   text not null,                 -- bcrypt, KHÔNG lưu mật khẩu gốc
    vai_tro    text not null default 'quan_ly' check (vai_tro in ('quan_ly', 'nhan_vien')),
    ngay_tao   timestamptz not null default now()
);
create unique index tai_khoan_email_key on datsan.tai_khoan (lower(email));

create table datsan.san (
    id           bigint generated always as identity primary key,
    tai_khoan_id bigint not null references datsan.tai_khoan (id),
    ten_san      text not null,
    loai_san     text not null,
    gia_thue     bigint not null check (gia_thue >= 0),
    dia_chi      text,
    mo_ta        text,
    trang_thai   text not null default 'hoat_dong'
                 check (trang_thai in ('hoat_dong', 'bao_tri', 'ngung_hoat_dong')),
    ngay_tao     timestamptz not null default now()
);
create index idx_san_tai_khoan on datsan.san (tai_khoan_id);

create table datsan.don_dat (
    id           bigint generated always as identity primary key,
    san_id       bigint not null references datsan.san (id) on delete restrict,
    ten_khach    text not null,
    sdt_khach    text not null,
    ghi_chu      text,
    ngay_dat     text not null check (ngay_dat ~ '^\d{4}-\d{2}-\d{2}$'),   -- yyyy-MM-dd
    gio_bat_dau  text not null check (gio_bat_dau ~ '^\d{2}:\d{2}$'),     -- HH:mm
    gio_ket_thuc text not null check (gio_ket_thuc ~ '^\d{2}:\d{2}$'),
    don_gia      bigint not null,
    tong_tien    bigint not null,
    trang_thai   text not null default 'cho_xac_nhan'
                 check (trang_thai in ('cho_xac_nhan', 'da_xac_nhan', 'hoan_thanh', 'da_huy')),
    ngay_tao     timestamptz not null default now(),
    check (gio_ket_thuc > gio_bat_dau)
);
create index idx_don_san_ngay on datsan.don_dat (san_id, ngay_dat);
