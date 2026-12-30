/**
 * Thanh toán chuyển khoản qua SePay: đặt cọc, giữ chỗ 15 phút, trả phần còn lại, hoàn cọc.
 *
 * - Nền tảng thu hộ: khách chuyển vào MỘT tài khoản của Admin (cau_hinh_thanh_toan), VietQR có sẵn số tiền + mã "BSP<id>".
 * - SePay theo dõi tài khoản đó và gọi POST /sepay/webhook (header "Authorization: Apikey <khoá hệ thống>").
 *   Máy chủ tìm lần thanh toán theo mã trong nội dung chuyển khoản rồi ghi nhận tiền; tiền vào ví chủ sân (xem vi.js).
 * - Giao dịch không tự khớp: Admin đối soát tay (gán vào mã BSP… hoặc đánh dấu đã xử lý).
 */
const crypto = require('crypto');

const GIU_CHO_PHUT = 15;
const HOAN_TRUOC_GIO = 24; // huỷ trước giờ chơi từ 24 giờ trở lên: được hoàn cọc
const MA_TIEN_TO = 'BSP';
const MA_REGEX = /BSP\s?(\d{1,12})/i;

/** Cọc = % tổng tiền, làm tròn lên nghìn đồng, không quá tổng tiền. */
function tinhCoc(tongTien, phanTram) {
  if (!phanTram || phanTram <= 0) return 0;
  return Math.min(tongTien, Math.ceil((tongTien * phanTram) / 100 / 1000) * 1000);
}

const bamKhoa = (khoa) => crypto.createHash('sha256').update(String(khoa)).digest('hex');
const taoKhoa = () => 'bs_' + crypto.randomBytes(24).toString('base64url');

/** Danh sách lần thanh toán của đơn d (dùng trong select đơn). */
const JSON_THANH_TOAN = `coalesce((select json_agg(json_build_object(
    'id', t.id, 'ma', '${MA_TIEN_TO}' || t.id, 'loai', t.loai, 'soTien', t.so_tien, 'trangThai', t.trang_thai,
    'cach', t.cach, 'soTienNhan', t.so_tien_nhan,
    'conGiay', case when t.trang_thai = 'cho' and t.han_luc is not null
      then greatest(0, extract(epoch from t.han_luc - now()))::int end,
    'nhanLuc', to_char(t.nhan_luc at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD HH24:MI:SS'))
    order by t.id) from thanh_toan t where t.don_id = d.id), '[]'::json)`;

/** Cột tiền của đơn (thêm vào select đơn của khách và chủ sân). */
const COT_TIEN_DON = `d.tien_coc as "tienCoc", d.tien_hoan as "tienHoan", d.da_hoan as "daHoan",
  ${JSON_THANH_TOAN} as "thanhToan"`;

/**
 * Hết 15 phút giữ chỗ mà chưa cọc: lần thanh toán -> het_han, đơn đang chờ và chưa thu đồng nào -> huỷ (nhả sân).
 * Gọi trước khi kiểm tra trùng lịch / trả lịch sân, và định kỳ mỗi phút.
 */
async function donDepHetHan(db) {
  await db.query(
    `with het as (
       update thanh_toan set trang_thai = 'het_han'
       where trang_thai = 'cho' and han_luc is not null and han_luc < now() returning id, don_id, loai)
     update don_dat d set trang_thai = 'da_huy', ly_do = 'Quá ${GIU_CHO_PHUT} phút chưa thanh toán'
     where d.id in (select don_id from het where loai in ('coc', 'toan_bo'))
       and d.trang_thai = 'cho_xac_nhan' and d.da_thu = 0
       and not exists (select 1 from thanh_toan t where t.don_id = d.id and t.trang_thai = 'cho'
                         and t.id not in (select id from het))`);
}

/** Tạo (hoặc dùng lại) lần thanh toán đang chờ cùng loại. giuCho: hết hạn sau 15 phút;
 * đổi qua lại cọc / trả toàn bộ thì vẫn theo hạn giữ chỗ ban đầu. */
async function taoThanhToan(c, donId, loai, soTien, giuCho) {
  const cu = await c.query(
    `select id from thanh_toan where don_id = $1 and loai = $2 and trang_thai = 'cho' and so_tien = $3`,
    [donId, loai, soTien]);
  if (cu.rows.length) return cu.rows[0].id;
  const { rows } = await c.query(
    `insert into thanh_toan (don_id, loai, so_tien, han_luc)
     values ($1, $2, $3, case when $4 then coalesce(
       (select min(t.han_luc) from thanh_toan t where t.don_id = $1 and t.trang_thai = 'cho'),
       now() + make_interval(mins => ${GIU_CHO_PHUT})) end) returning id`,
    [donId, loai, soTien, giuCho]);
  return rows[0].id;
}

/**
 * Ghi nhận soTien cho lần thanh toán ttId (đã khoá dòng đơn trong giao dịch c).
 * - Cộng vào "đã thu" của đơn; phần thừa so với tổng tiền -> hoàn vào ví khách.
 * - Đơn đã huỷ / bị từ chối mà tiền vẫn tới -> toàn bộ hoàn vào ví khách.
 * - Đủ tiền cọc / trả toàn bộ cho đơn đang chờ -> đơn tự được xác nhận.
 * @return 'da_ghi_nhan' | 'thieu_tien' | 'don_da_dong'
 */
async function ghiNhanTien(c, tt, don, soTien, cach) {
  const dong = ['da_huy', 'tu_choi'].includes(don.trang_thai);
  const tongNhan = (tt.so_tien_nhan || 0) + soTien; // cộng dồn các lần chuyển cho cùng mã
  const du = tongNhan >= tt.so_tien;
  let daThu = don.da_thu;
  let tienHoan = don.tien_hoan;
  if (dong) {
    tienHoan += soTien;
  } else {
    const vao = Math.min(soTien, don.tong_tien - don.da_thu);
    daThu += vao;
    tienHoan += soTien - vao;
  }
  let trangThai = don.trang_thai;
  if (!dong && du && trangThai === 'cho_xac_nhan' && (['coc', 'toan_bo'].includes(tt.loai)
    || (don.tien_coc > 0 && daThu >= don.tien_coc))) trangThai = 'da_xac_nhan';
  await c.query(
    `update don_dat set da_thu = $2, tien_hoan = $3, da_hoan = ($3 > 0 and tien_da_hoan >= $3),
       trang_thai = $4 where id = $1`, [don.id, daThu, tienHoan, trangThai]);
  if (du || dong) {
    await c.query(
      `update thanh_toan set trang_thai = 'da_nhan', nhan_luc = now(), cach = $2, so_tien_nhan = $3 where id = $1`,
      [tt.id, cach, tongNhan]);
    // Lần cọc / trả toàn bộ khác còn đang chờ của đơn này không cần nữa
    await c.query(
      `update thanh_toan set trang_thai = 'huy' where don_id = $1 and id <> $2 and trang_thai = 'cho'
         and ($3 or loai in ('coc', 'toan_bo'))`, [don.id, tt.id, daThu >= don.tong_tien]);
  } else {
    await c.query('update thanh_toan set so_tien_nhan = coalesce(so_tien_nhan, 0) + $2 where id = $1', [tt.id, soTien]);
  }
  return dong ? 'don_da_dong' : du ? 'da_ghi_nhan' : 'thieu_tien';
}

/**
 * Khi đơn bị huỷ / từ chối: huỷ các lần thanh toán đang chờ và tính tiền cần hoàn.
 * hoanTatCa: chủ sân từ chối / huỷ, hoặc khách huỷ trước 24 giờ -> hoàn hết; không thì giữ lại phần cọc.
 * tien_hoan (vào ví khách ngay, xem vi.js) CỘNG DỒN với phần chuyển thừa trước đó và chỉ gồm tiền khách chuyển qua app;
 * tiền mặt chủ sân tự thu thì chủ sân tự trả. da_thu còn lại = phần chủ sân đang giữ.
 */
async function khiDongDon(c, don, hoanTatCa) {
  await c.query(`update thanh_toan set trang_thai = 'huy' where don_id = $1 and trang_thai = 'cho'`, [don.id]);
  const quaApp = await tienQuaApp(c, don);
  const daThu = Math.max(don.da_thu, quaApp);
  const tienMat = daThu - quaApp;
  const phaiTra = hoanTatCa ? daThu : Math.max(0, daThu - don.tien_coc);
  await hoanThem(c, don.id, Math.min(quaApp, Math.max(0, phaiTra - tienMat)), daThu);
}

/** Tiền khách chuyển qua app đang nằm trong đơn (đã trừ phần phải hoàn). */
async function tienQuaApp(c, don) {
  const { rows } = await c.query(
    'select coalesce(sum(so_tien_nhan), 0)::int as online from thanh_toan where don_id = $1', [don.id]);
  return Math.max(0, rows[0].online - don.tien_hoan);
}

/** Chuyển "hoan" đồng từ phần đã thu sang phần hoàn vào ví khách. */
async function hoanThem(c, donId, hoan, daThu) {
  await c.query(
    `update don_dat set tien_hoan = tien_hoan + $2, da_thu = $3,
       da_hoan = (tien_hoan + $2 > 0 and tien_da_hoan >= tien_hoan + $2) where id = $1`, [donId, hoan, daThu - hoan]);
}

/**
 * Chủ sân sửa đơn làm tổng tiền đổi: tiền app thừa ra thì đưa vào phần phải hoàn, cọc không quá tổng tiền mới,
 * các lần chuyển khoản đang chờ tính lại số tiền.
 */
async function khiDoiTongTien(c, donId) {
  const don = (await c.query('select * from don_dat where id = $1', [donId])).rows[0];
  const hoan = Math.min(Math.max(0, don.da_thu - don.tong_tien), await tienQuaApp(c, don));
  if (hoan > 0) await hoanThem(c, donId, hoan, don.da_thu);
  const daThu = don.da_thu - hoan;
  const coc = Math.min(don.tien_coc, don.tong_tien);
  await c.query('update don_dat set tien_coc = $2 where id = $1', [donId, coc]);
  const cho = await c.query(
    `select id, loai, so_tien, coalesce(so_tien_nhan, 0) as nhan from thanh_toan where don_id = $1 and trang_thai = 'cho'`,
    [donId]);
  for (const t of cho.rows) {
    const con = Math.max(0, (t.loai === 'coc' ? coc : don.tong_tien) - daThu);
    if (con === 0) await c.query(`update thanh_toan set trang_thai = 'huy' where id = $1`, [t.id]);
    else if (t.nhan + con !== t.so_tien) await c.query('update thanh_toan set so_tien = $2 where id = $1', [t.id, t.nhan + con]);
  }
}

/** Còn ít nhất 24 giờ tới giờ chơi (giờ Việt Nam). */
function conDuHanHoan(ngayDat, gioBatDau) {
  const batDau = new Date(`${ngayDat}T${gioBatDau}:00+07:00`).getTime();
  return batDau - Date.now() >= HOAN_TRUOC_GIO * 3600e3;
}

/** POST /sepay/webhook – không cần đăng nhập, xác thực bằng khoá API của hệ thống (Super Admin tạo trong app). */
function ganWebhook(app, { pool, giaoDich, bat }) {
  app.post('/sepay/webhook', bat(async (req, res) => {
    const auth = String(req.get('authorization') || '');
    const m = /^apikey\s+(.+)$/i.exec(auth.trim());
    if (!m) return res.status(401).json({ success: false, loi: 'thieu_khoa' });
    const ch = (await pool.query(
      'select so_tai_khoan from cau_hinh_thanh_toan where id = 1 and sepay_khoa = $1', [bamKhoa(m[1].trim())])).rows[0];
    if (!ch) return res.status(401).json({ success: false, loi: 'sai_khoa' });

    const b = req.body || {};
    const sepayId = Number(b.id);
    const soTien = Math.round(Number(b.transferAmount));
    if (!Number.isSafeInteger(sepayId) || !Number.isFinite(soTien)) {
      return res.status(400).json({ success: false, loi: 'du_lieu_khong_hop_le' });
    }
    // Tiền ra hoặc số tiền không dương: báo nhận để SePay không gửi lại
    if (b.transferType !== 'in' || soTien <= 0) return res.json({ success: true, boQua: true });

    const noiDung = `${b.code || ''} ${b.content || ''} ${b.description || ''}`;
    const ma = MA_REGEX.exec(noiDung);
    const ketQua = await giaoDich(async (c) => {
      const moi = await c.query(
        `insert into giao_dich_sepay (sepay_id, so_tien, noi_dung, ket_qua) values ($1, $2, $3, 'dang_xu_ly')
         on conflict (sepay_id) do nothing returning sepay_id`,
        [sepayId, soTien, String(b.content || '').slice(0, 500)]);
      if (!moi.rows.length) return 'trung_lap';
      const ghi = (kq, tt = null) => c.query(
        `update giao_dich_sepay set ket_qua = $2, thanh_toan_id = $3,
           chu_id = (select s.tai_khoan_id from thanh_toan t join don_dat d on d.id = t.don_id
                     join san s on s.id = d.san_id where t.id = $3)
         where sepay_id = $1`, [sepayId, kq, tt ? tt.id : null]).then(() => kq);
      // Tiền phải vào đúng tài khoản hệ thống (số tài khoản chính hoặc tài khoản ảo VA)
      const gon = (x) => String(x || '').replace(/\s/g, '');
      if (ch.so_tai_khoan && ![b.accountNumber, b.subAccount].some((x) => gon(x) && gon(x) === gon(ch.so_tai_khoan))) {
        return ghi('sai_tai_khoan');
      }
      if (!ma) return ghi('khong_khop_ma');
      const kq = await ghiVaoDon(c, Number(ma[1]), soTien, 'sepay');
      return kq ? ghi(kq.ketQua, kq.tt) : ghi('khong_khop_ma');
    });
    res.json({ success: true, ketQua });
  }));
}

/**
 * Ghi soTien cho lần thanh toán ttId: khoá đơn trước rồi tới lần thanh toán (cùng thứ tự với các chỗ khác, tránh deadlock).
 * @return {ketQua, tt} hoặc null nếu không có mã này.
 */
async function ghiVaoDon(c, ttId, soTien, cach) {
  if (!Number.isSafeInteger(ttId)) return null;
  const goc = (await c.query('select don_id from thanh_toan where id = $1', [ttId])).rows[0];
  if (!goc) return null;
  const don = (await c.query('select * from don_dat where id = $1 for update', [goc.don_id])).rows[0];
  const tt = (await c.query('select * from thanh_toan where id = $1 for update', [ttId])).rows[0];
  return { ketQua: await ghiNhanTien(c, tt, don, soTien, cach), tt };
}

module.exports = {
  GIU_CHO_PHUT, MA_TIEN_TO, COT_TIEN_DON, tinhCoc, bamKhoa, taoKhoa,
  donDepHetHan, taoThanhToan, ghiNhanTien, ghiVaoDon, khiDongDon, khiDoiTongTien, tienQuaApp, conDuHanHoan, ganWebhook,
};
