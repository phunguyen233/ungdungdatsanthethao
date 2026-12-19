/**
 * Tạo (hoặc đặt lại mật khẩu) tài khoản Super Admin – vai trò "quan_tri".
 * Không có màn đăng ký cho vai trò này: chạy tay 1 lần trên máy có DATABASE_URL.
 *
 *   DATABASE_URL='postgresql://...' node scripts/tao-quan-tri.js <email> <sdt> <mật khẩu> [họ tên]
 */
const bcrypt = require('bcryptjs');
const { pool } = require('../src/db');

async function main() {
  const [email, sdt, matKhau, hoTen = 'Quản trị Booking Sport'] = process.argv.slice(2);
  if (!email || !sdt || !matKhau || matKhau.length < 6) {
    console.error('Cách dùng: node scripts/tao-quan-tri.js <email> <sdt> <mật khẩu ≥ 6 ký tự> [họ tên]');
    process.exit(1);
  }
  const bam = await bcrypt.hash(matKhau, 10);
  const { rows } = await pool.query(
    `insert into tai_khoan (ho_ten, sdt, email, mat_khau, vai_tro) values ($1, $2, $3, $4, 'quan_tri')
     on conflict (sdt) do update set mat_khau = excluded.mat_khau, vai_tro = 'quan_tri', bi_khoa = false
     returning id`, [hoTen, sdt, email, bam]);
  console.log(`Đã tạo / cập nhật Super Admin id=${rows[0].id} (${email})`);
  await pool.end();
}

main().catch((e) => {
  console.error(e.message);
  process.exit(1);
});
