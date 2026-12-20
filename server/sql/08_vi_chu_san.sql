-- Booking Sport: nền tảng thu hộ. Khách chuyển khoản vào MỘT tài khoản của Admin (SePay theo dõi),
-- tiền được ghi vào ví nội bộ của chủ sân; chủ sân yêu cầu rút, Admin chuyển khoản thủ công rồi xác nhận.
--
-- Số dư ví KHÔNG lưu thành cột mà tính từ dữ liệu (không bao giờ lệch / cộng trùng):
--   tiền của 1 đơn vào ví = tiền khách chuyển qua app (tổng so_tien_nhan) − phần hoàn qua chuyển khoản
--   đơn chưa qua giờ chơi  -> "chờ tới giờ chơi" (huỷ / hoàn thì tự giảm, ví không bao giờ âm)
--   đơn đã qua giờ chơi    -> "đã về ví"
--   khả dụng = đã về ví − đang chờ rút − đã rút
set search_path to datsan;

-- Tài khoản nhận tiền của hệ thống (1 dòng) + khoá API webhook SePay (chỉ lưu SHA-256)
create table if not exists cau_hinh_thanh_toan (
  id             smallint primary key default 1 check (id = 1),
  ngan_hang      text,
  so_tai_khoan   text,
  chu_tai_khoan  text,
  sepay_khoa     text,
  cap_nhat_luc   timestamptz not null default now()
);
insert into cau_hinh_thanh_toan (id) values (1) on conflict do nothing;

-- Chủ sân: các cột ngan_hang / so_tai_khoan / chu_tai_khoan của tai_khoan giờ là tài khoản NHẬN TIỀN RÚT.
-- Khoá SePay riêng của từng chủ sân không còn dùng.
update tai_khoan set sepay_khoa = null where sepay_khoa is not null;

-- Yêu cầu rút tiền. Tạo ra là giữ tiền ngay (cho_xu_ly); Admin chuyển xong -> hoan_thanh; từ chối -> tu_choi (nhả tiền);
-- chủ sân tự huỷ khi Admin chưa xử lý -> da_huy (nhả tiền).
create table if not exists yeu_cau_rut (
  id              bigint generated always as identity primary key,
  chu_id          bigint not null references tai_khoan (id),
  so_tien         bigint not null check (so_tien > 0),
  ngan_hang       text not null,             -- chụp lại tài khoản nhận lúc tạo yêu cầu
  so_tai_khoan    text not null,
  chu_tai_khoan   text not null,
  trang_thai      text not null default 'cho_xu_ly'
                  check (trang_thai in ('cho_xu_ly', 'hoan_thanh', 'tu_choi', 'da_huy')),
  ma_giao_dich    text,                      -- mã tham chiếu ngân hàng Admin nhập khi xác nhận
  ly_do           text,                      -- lý do từ chối
  xu_ly_boi       bigint references tai_khoan (id),
  tao_luc         timestamptz not null default now(),
  xu_ly_luc       timestamptz
);
create index if not exists yeu_cau_rut_chu_idx on yeu_cau_rut (chu_id, tao_luc desc);
create index if not exists yeu_cau_rut_cho_idx on yeu_cau_rut (tao_luc) where trang_thai = 'cho_xu_ly';
-- Mỗi chủ sân chỉ có 1 yêu cầu đang chờ
create unique index if not exists yeu_cau_rut_mot_cho on yeu_cau_rut (chu_id) where trang_thai = 'cho_xu_ly';

-- Hoàn tiền cho khách giờ do Admin chuyển: ghi mã giao dịch + ai xác nhận
alter table don_dat
  add column if not exists hoan_ma_giao_dich text,
  add column if not exists hoan_boi bigint references tai_khoan (id),
  add column if not exists hoan_luc timestamptz;

-- Đối soát: giao dịch SePay không tự khớp được, Admin xử lý tay (gán vào mã BSP… hoặc đánh dấu đã xử lý)
alter table giao_dich_sepay
  add column if not exists da_xu_ly boolean not null default false,
  add column if not exists ghi_chu_xu_ly text;

grant select, insert, update, delete on datsan.cau_hinh_thanh_toan, datsan.yeu_cau_rut to datsan_api;
