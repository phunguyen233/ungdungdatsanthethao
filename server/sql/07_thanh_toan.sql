-- Booking Sport: thanh toán chuyển khoản qua SePay, đặt cọc, giữ chỗ 15 phút, hoàn cọc.
-- Tiền vào thẳng tài khoản ngân hàng của từng chủ sân; SePay báo về máy chủ qua webhook.
set search_path to datsan;

-- Mỗi cơ sở tự đặt % cọc (0 = không thu cọc, khách trả tại sân; 100 = trả đủ khi đặt)
alter table co_so
  add column if not exists phan_tram_coc int not null default 30 check (phan_tram_coc between 0 and 100);

-- Tài khoản nhận tiền của chủ sân + khoá xác thực webhook SePay (chỉ lưu SHA-256 của khoá)
alter table tai_khoan
  add column if not exists ngan_hang text,
  add column if not exists so_tai_khoan text,
  add column if not exists chu_tai_khoan text,
  add column if not exists sepay_khoa text;
create unique index if not exists tai_khoan_sepay_khoa_key on tai_khoan (sepay_khoa) where sepay_khoa is not null;

-- Đơn: tiền cọc phải trả, tiền phải hoàn cho khách, đã hoàn chưa
alter table don_dat
  add column if not exists tien_coc int not null default 0 check (tien_coc >= 0),
  add column if not exists tien_hoan int not null default 0 check (tien_hoan >= 0),
  add column if not exists da_hoan boolean not null default false;

-- Mỗi lần khách cần chuyển tiền: cọc / trả toàn bộ / phần còn lại. Mã chuyển khoản = 'BSP' || id.
create table if not exists thanh_toan (
  id            bigint generated always as identity primary key,
  don_id        bigint not null references don_dat (id) on delete cascade,
  loai          text not null check (loai in ('coc', 'toan_bo', 'con_lai')),
  so_tien       int not null check (so_tien > 0),
  trang_thai    text not null default 'cho' check (trang_thai in ('cho', 'da_nhan', 'het_han', 'huy')),
  han_luc       timestamptz,               -- cọc / trả toàn bộ: giữ chỗ tới lúc này
  nhan_luc      timestamptz,
  cach          text check (cach in ('sepay', 'tay')),
  so_tien_nhan  int,
  tao_luc       timestamptz not null default now()
);
create index if not exists thanh_toan_don_idx on thanh_toan (don_id);
create index if not exists thanh_toan_cho_idx on thanh_toan (han_luc) where trang_thai = 'cho';

-- Giao dịch SePay đã nhận (chống xử lý trùng khi SePay gửi lại webhook)
create table if not exists giao_dich_sepay (
  sepay_id       bigint primary key,
  chu_id         bigint references tai_khoan (id),
  thanh_toan_id  bigint references thanh_toan (id) on delete set null,
  so_tien        bigint not null,
  noi_dung       text,
  ket_qua        text not null,            -- da_ghi_nhan | khong_khop_ma | sai_tai_khoan | thieu_tien | don_da_dong
  nhan_luc       timestamptz not null default now()
);

grant select, insert, update, delete on datsan.thanh_toan, datsan.giao_dich_sepay to datsan_api;
