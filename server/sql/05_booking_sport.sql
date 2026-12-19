-- Booking Sport – Giai đoạn 1: nền tảng nhiều cơ sở, 3 vai trò.
-- Chỉ THÊM / NỚI ràng buộc: server cũ vẫn chạy được trong lúc chuyển.
--  * Vai trò: khach_hang (khách), quan_ly (chủ sân / Admin), quan_tri (Super Admin). Thêm cờ khoá tài khoản.
--  * Danh mục môn thể thao dùng CHUNG cho cả hệ thống (Super Admin quản lý).
--  * Cơ sở kinh doanh (co_so): thuộc 1 chủ sân, phải được Super Admin duyệt thì khách mới thấy sân.
--  * Đơn: thêm trạng thái "tu_choi", khách đặt qua app (khach_id), lý do từ chối / huỷ.

-- ===== 1. Vai trò + khoá tài khoản =====
alter table datsan.tai_khoan drop constraint tai_khoan_vai_tro_check;
alter table datsan.tai_khoan add constraint tai_khoan_vai_tro_check
    check (vai_tro in ('khach_hang', 'quan_ly', 'nhan_vien', 'quan_tri'));
alter table datsan.tai_khoan add column bi_khoa boolean not null default false;

-- ===== 2. Danh mục chung =====
-- Mỗi tên (không phân biệt hoa thường) giữ 1 dòng làm chuẩn, các sân trỏ về dòng chuẩn đó.
create temporary table dm_chuan on commit drop as
    select distinct on (lower(btrim(ten))) id, lower(btrim(ten)) as khoa
    from datsan.danh_muc_san order by lower(btrim(ten)), thu_tu, id;

update datsan.san s set danh_muc_id = c.id
from datsan.danh_muc_san d join dm_chuan c on c.khoa = lower(btrim(d.ten))
where s.danh_muc_id = d.id;

delete from datsan.danh_muc_san where id not in (select id from dm_chuan);

drop index datsan.danh_muc_san_ten_key;
alter table datsan.danh_muc_san drop column tai_khoan_id;
create unique index danh_muc_san_ten_key on datsan.danh_muc_san (lower(btrim(ten)));

update datsan.danh_muc_san d set thu_tu = x.stt
from (select id, row_number() over (order by thu_tu, id) as stt from datsan.danh_muc_san) x
where x.id = d.id;

-- ===== 3. Cơ sở kinh doanh =====
create table datsan.co_so (
    id         bigint generated always as identity primary key,
    chu_id     bigint not null references datsan.tai_khoan (id),
    ten        text not null check (length(btrim(ten)) between 1 and 80),
    dia_chi    text not null default '',
    sdt        text not null default '',
    mo_ta      text not null default '',
    trang_thai text not null default 'cho_duyet'
               check (trang_thai in ('cho_duyet', 'da_duyet', 'tu_choi', 'bi_khoa')),
    tam_ngung  boolean not null default false,   -- chủ sân tự tạm ngừng nhận khách
    ly_do      text,                             -- lý do từ chối / khoá (Super Admin ghi)
    ngay_tao   timestamptz not null default now()
);
create index co_so_chu_idx on datsan.co_so (chu_id);

alter table datsan.san add column co_so_id bigint references datsan.co_so (id);
create index san_co_so_idx on datsan.san (co_so_id);

-- Mỗi chủ sân đang có 1 cơ sở mặc định chứa toàn bộ sân của họ.
-- Tài khoản thử (@vidu.test) để "chờ duyệt" => khách không thấy.
insert into datsan.co_so (chu_id, ten, dia_chi, sdt, trang_thai)
select t.id,
       'Cơ sở của ' || t.ho_ten,
       coalesce((select s.dia_chi from datsan.san s
                 where s.tai_khoan_id = t.id and coalesce(s.dia_chi, '') <> '' order by s.id limit 1), ''),
       t.sdt,
       case when t.email like '%@vidu.test' then 'cho_duyet' else 'da_duyet' end
from datsan.tai_khoan t
where t.vai_tro in ('quan_ly', 'nhan_vien');

update datsan.san s set co_so_id = c.id
from datsan.co_so c where c.chu_id = s.tai_khoan_id;

-- ===== 4. Đơn đặt =====
alter table datsan.don_dat drop constraint don_dat_trang_thai_check;
alter table datsan.don_dat add constraint don_dat_trang_thai_check
    check (trang_thai in ('cho_xac_nhan', 'da_xac_nhan', 'hoan_thanh', 'da_huy', 'tu_choi'));
alter table datsan.don_dat
    add column khach_id bigint references datsan.tai_khoan (id),   -- null = chủ sân tự ghi lịch
    add column ly_do    text;                                      -- lý do từ chối / huỷ
create index don_dat_khach_idx on datsan.don_dat (khach_id);

grant select, insert, update, delete on datsan.co_so to datsan_api;
