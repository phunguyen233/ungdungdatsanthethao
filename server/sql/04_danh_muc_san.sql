-- Danh mục sân do chủ sân tự quản lý (thay cho danh sách loại sân viết cứng trong app).
-- Chỉ THÊM bảng/cột: server cũ vẫn chạy được trong lúc chuyển.
--  * Mỗi tài khoản có danh mục riêng: tên, biểu tượng, màu, thứ tự.
--  * san.danh_muc_id trỏ tới danh mục; san.loai_san vẫn giữ TÊN danh mục (server tự đồng bộ khi đổi tên)
--    để đơn đặt, thống kê, lọc… không phải đổi.

create table datsan.danh_muc_san (
    id           bigint generated always as identity primary key,
    tai_khoan_id bigint not null references datsan.tai_khoan (id) on delete cascade,
    ten          text not null check (length(btrim(ten)) between 1 and 40),
    bieu_tuong   text not null default 'khac'
                 check (bieu_tuong in ('bong_da', 'cau_long', 'tennis', 'bong_ro', 'pickleball', 'khac')),
    mau          text not null default 'xanh_chinh'
                 check (mau in ('xanh_chinh', 'xanh_duong', 'cam', 'hong', 'tim', 'mau_do', 'xanh_ngoc')),
    thu_tu       int not null default 0,
    ngay_tao     timestamptz not null default now()
);
create unique index danh_muc_san_ten_key on datsan.danh_muc_san (tai_khoan_id, lower(btrim(ten)));

alter table datsan.san
    add column danh_muc_id bigint references datsan.danh_muc_san (id) on delete set null;
create index san_danh_muc_idx on datsan.san (danh_muc_id);

-- 5 danh mục mặc định cho mọi tài khoản đang có (giống danh sách cũ trong app)
insert into datsan.danh_muc_san (tai_khoan_id, ten, bieu_tuong, mau, thu_tu)
select t.id, m.ten, m.bieu_tuong, m.mau, m.thu_tu
from datsan.tai_khoan t
cross join (values
    ('Bóng đá mini', 'bong_da',    'xanh_chinh', 1),
    ('Cầu lông',     'cau_long',   'xanh_duong', 2),
    ('Tennis',       'tennis',     'cam',        3),
    ('Bóng rổ',      'bong_ro',    'hong',       4),
    ('Pickleball',   'pickleball', 'tim',        5)
) as m (ten, bieu_tuong, mau, thu_tu);

-- Loại sân lạ (nếu có) cũng thành danh mục
insert into datsan.danh_muc_san (tai_khoan_id, ten, thu_tu)
select distinct on (s.tai_khoan_id, lower(btrim(s.loai_san))) s.tai_khoan_id, btrim(s.loai_san), 100
from datsan.san s
where btrim(s.loai_san) <> ''
  and not exists (select 1 from datsan.danh_muc_san d
                  where d.tai_khoan_id = s.tai_khoan_id and lower(btrim(d.ten)) = lower(btrim(s.loai_san)));

-- Gắn sân hiện có vào danh mục cùng tên
update datsan.san s set danh_muc_id = d.id, loai_san = d.ten
from datsan.danh_muc_san d
where d.tai_khoan_id = s.tai_khoan_id and lower(btrim(d.ten)) = lower(btrim(s.loai_san));

grant select, insert, update, delete on datsan.danh_muc_san to datsan_api;
