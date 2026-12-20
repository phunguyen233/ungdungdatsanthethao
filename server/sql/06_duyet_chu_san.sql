-- Booking Sport: duyệt TÀI KHOẢN CHỦ SÂN thay vì duyệt từng cơ sở.
-- Chủ sân đăng ký (hoặc khách xin làm chủ sân) -> chờ Super Admin duyệt tài khoản.
-- Đã duyệt thì chủ sân tự thêm bao nhiêu cơ sở cũng được; Super Admin vẫn khoá được từng cơ sở.
set search_path to datsan;

alter table tai_khoan
  add column if not exists trang_thai_chu text
    check (trang_thai_chu in ('cho_duyet', 'da_duyet', 'tu_choi')),
  add column if not exists ly_do_chu text;

-- Chủ sân hiện có: đã có cơ sở được duyệt -> tài khoản đã duyệt; còn lại -> chờ duyệt
update tai_khoan t set trang_thai_chu = case
    when exists (select 1 from co_so c where c.chu_id = t.id and c.trang_thai = 'da_duyet') then 'da_duyet'
    else 'cho_duyet' end
where t.vai_tro in ('quan_ly', 'nhan_vien') and t.trang_thai_chu is null;

-- Cơ sở không còn bước duyệt: chờ duyệt / bị từ chối -> hoạt động ('da_duyet'); 'bi_khoa' giữ nguyên
update co_so set trang_thai = 'da_duyet', ly_do = null where trang_thai in ('cho_duyet', 'tu_choi');
alter table co_so alter column trang_thai set default 'da_duyet';

-- Vị trí cơ sở để khách tìm sân gần nhất (độ thập phân, WGS84). Chưa ghim thì để trống.
alter table co_so
  add column if not exists vi_do double precision check (vi_do between -90 and 90),
  add column if not exists kinh_do double precision check (kinh_do between -180 and 180);
