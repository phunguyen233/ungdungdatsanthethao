const { Pool, types } = require('pg');

// bigint (id, tiền) trả về dạng số JS thay vì chuỗi. Tiền VNĐ nhỏ hơn 2^53 nên an toàn.
types.setTypeParser(20, (v) => Number(v));

if (!process.env.DATABASE_URL) {
  throw new Error('Thiếu biến môi trường DATABASE_URL (chuỗi kết nối Supabase)');
}

const pool = new Pool({
  connectionString: process.env.DATABASE_URL,
  ssl: process.env.DATABASE_SSL === 'false' ? false : { rejectUnauthorized: false },
  max: 5,
  idleTimeoutMillis: 30000,
  // Bảng nằm trong schema riêng "datsan" (không lộ ra REST API công khai của Supabase)
  options: '-c search_path=datsan,extensions',
});

pool.on('error', (err) => console.error('Lỗi kết nối CSDL:', err.message));

/** Chạy fn(client) trong 1 transaction. */
async function giaoDich(fn) {
  const client = await pool.connect();
  try {
    await client.query('begin');
    const kq = await fn(client);
    await client.query('commit');
    return kq;
  } catch (e) {
    await client.query('rollback').catch(() => {});
    throw e;
  } finally {
    client.release();
  }
}

module.exports = { pool, giaoDich };
