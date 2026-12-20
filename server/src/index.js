const { taoApp } = require('./app');
const { pool } = require('./db');
const { donDepHetHan } = require('./thanh_toan');

const port = Number(process.env.PORT) || 3000;
taoApp().listen(port, () => console.log(`datsanthethao-api chạy ở cổng ${port}`));

// Mỗi phút: huỷ đơn giữ chỗ quá 15 phút chưa cọc để nhả sân cho khách khác
setInterval(() => donDepHetHan(pool).catch((e) => console.error('Dọn đơn quá hạn cọc:', e.message)), 60e3);
