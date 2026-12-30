-- 09: ghi SỐ TIỀN đã hoàn cho khách (trước đây chỉ có cờ da_hoan).
-- Đơn chuyển thừa đã hoàn phần thừa, sau đó lại bị huỷ: chỉ phải hoàn phần còn lại, không hoàn 2 lần.
-- Đồng thời da_thu của đơn đã đóng chỉ còn phần chủ sân được giữ (trừ phần hoàn cho khách).
-- Chạy TRƯỚC khi đưa bản máy chủ mới lên. Chạy lại nhiều lần không sao.
set search_path = datsan, extensions;

do $$
begin
  if not exists (select 1 from information_schema.columns
                 where table_schema = 'datsan' and table_name = 'don_dat' and column_name = 'tien_da_hoan') then
    alter table don_dat add column tien_da_hoan int not null default 0 check (tien_da_hoan >= 0);
    update don_dat set tien_da_hoan = tien_hoan where da_hoan;
    update don_dat set da_thu = greatest(0, da_thu - tien_hoan)
      where trang_thai in ('da_huy', 'tu_choi') and tien_hoan > 0;
  end if;
end $$;
