const express = require('express');
const crypto = require('crypto');
const bcrypt = require('bcryptjs');
const { pool, giaoDich } = require('./db');
const { taoToken, canDangNhap } = require('./auth');
const { coGuiEmail, guiEmail } = require('./mail');

/*
 * API cho app Đặt Sân Thể Thao. Mỗi tài khoản là 1 chủ sân, chỉ thấy sân + đơn của mình:
 * id tài khoản lấy từ token (req.taiKhoanId), KHÔNG tin id do app gửi lên.
 * Tên trường JSON trùng với model Java (San, DonDat, TaiKhoan, ThongKe).
 */

const SAN_NGUNG = 'ngung_hoat_dong';
const DON_HUY = 'da_huy';
const TRANG_THAI_SAN = ['hoat_dong', 'bao_tri', SAN_NGUNG];
const MAT_KHAU_TOI_THIEU = 6;
const NGAY = /^\d{4}-\d{2}-\d{2}$/;
const GIO = /^([01]\d|2[0-4]):[0-5]\d$/;
const OTP_PHUT = 10;          // mã OTP hết hạn sau 10 phút
const OTP_SAI_TOI_DA = 5;     // sai 5 lần thì mã bị huỷ
const OTP_CACH_GIAY = 60;     // 60 giây mới được xin mã mới
const LICH_TOI_DA_NGAY = 366; // lịch cố định dài tối đa 1 năm
const DON_CON_HIEU_LUC = `('cho_xac_nhan', 'da_xac_nhan')`;
const DON_TINH_DOANH_THU = `('da_xac_nhan', 'hoan_thanh')`;

/** Định dạng thời điểm giống app: yyyy-MM-dd HH:mm:ss giờ Việt Nam. */
const NGAY_TAO = (bang) =>
  `to_char(${bang}.ngay_tao at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD HH24:MI:SS') as "ngayTao"`;

const COT_TAI_KHOAN = `t.id, t.ho_ten as "hoTen", t.sdt, t.email, t.vai_tro as "vaiTro", ${NGAY_TAO('t')}`;
const COT_SAN = `s.id, s.ten_san as "tenSan", s.loai_san as "loaiSan", s.danh_muc_id as "danhMucId",
  s.gia_thue as "giaThue",
  s.dia_chi as "diaChi", s.mo_ta as "moTa", s.trang_thai as "trangThai",
  s.gio_mo_cua as "gioMoCua", s.gio_dong_cua as "gioDongCua", s.gia_gio_vang as "giaGioVang",
  s.gio_vang_tu as "gioVangTu", s.gio_vang_den as "gioVangDen", s.vang_cuoi_tuan as "vangCuoiTuan",
  ${NGAY_TAO('s')}`;
const CHON_DON = `select d.id, d.san_id as "sanId", s.ten_san as "tenSan", s.loai_san as "loaiSan",
  d.ten_khach as "tenKhach", d.sdt_khach as "sdtKhach", d.ghi_chu as "ghiChu", d.ngay_dat as "ngayDat",
  d.gio_bat_dau as "gioBatDau", d.gio_ket_thuc as "gioKetThuc", d.don_gia as "donGia",
  d.tong_tien as "tongTien", d.da_thu as "daThu", d.trang_thai as "trangThai",
  d.lich_co_dinh_id as "lichCoDinhId", ${NGAY_TAO('d')}
  from don_dat d join san s on s.id = d.san_id`;

// ===== Danh mục sân =====
const BIEU_TUONG = ['bong_da', 'cau_long', 'tennis', 'bong_ro', 'pickleball', 'khac'];
const MAU_DANH_MUC = ['xanh_chinh', 'xanh_duong', 'cam', 'hong', 'tim', 'mau_do', 'xanh_ngoc'];
const DANH_MUC_MAC_DINH = [
  ['Bóng đá mini', 'bong_da', 'xanh_chinh'],
  ['Cầu lông', 'cau_long', 'xanh_duong'],
  ['Tennis', 'tennis', 'cam'],
  ['Bóng rổ', 'bong_ro', 'hong'],
  ['Pickleball', 'pickleball', 'tim'],
];
const DANH_MUC_TEN_TOI_DA = 40;
const COT_DANH_MUC = `d.id, d.ten, d.bieu_tuong as "bieuTuong", d.mau, d.thu_tu as "thuTu"`;

/** Tài khoản chưa có danh mục nào (mới đăng ký) -> tạo 5 danh mục mặc định. */
async function damBaoDanhMuc(c, taiKhoanId) {
  const daCo = await c.query('select 1 from danh_muc_san where tai_khoan_id = $1 limit 1', [taiKhoanId]);
  if (daCo.rows.length) return;
  for (let i = 0; i < DANH_MUC_MAC_DINH.length; i++) {
    const [ten, bieuTuong, mau] = DANH_MUC_MAC_DINH[i];
    await c.query(
      `insert into danh_muc_san (tai_khoan_id, ten, bieu_tuong, mau, thu_tu) values ($1, $2, $3, $4, $5)
       on conflict do nothing`, [taiKhoanId, ten, bieuTuong, mau, i + 1]);
  }
}

/** cho_xac_nhan -> da_xac_nhan | da_huy ; da_xac_nhan -> hoan_thanh | da_huy */
const CHUYEN_HOP_LE = {
  cho_xac_nhan: ['da_xac_nhan', DON_HUY],
  da_xac_nhan: ['hoan_thanh', DON_HUY],
};

const phut = (gio) => {
  const [h, m] = gio.split(':').map(Number);
  return h * 60 + m;
};

/** Ngày hôm nay theo giờ Việt Nam (yyyy-MM-dd). */
const homNay = () => new Date(Date.now() + 7 * 3600e3).toISOString().slice(0, 10);

/** 1 = thứ 2 ... 7 = chủ nhật */
const thuTrongTuan = (ngay) => {
  const d = new Date(`${ngay}T00:00:00Z`).getUTCDay();
  return d === 0 ? 7 : d;
};

const ngayHopLe = (ngay) => NGAY.test(ngay || '') && !Number.isNaN(Date.parse(`${ngay}T00:00:00Z`))
  && new Date(`${ngay}T00:00:00Z`).toISOString().slice(0, 10) === ngay;

/**
 * Tiền thuê [gioBd, gioKt) của sân s (cột CSDL) vào ngày "ngay":
 * phút trong khung giờ vàng (hoặc cả ngày thứ 7/CN nếu bật) tính giá vàng, còn lại giá thường.
 * App Android tính y hệt (DonGia.tinhTien) để hiện trước tổng tiền; máy chủ là bên quyết định.
 */
function tinhTien(s, ngay, gioBd, gioKt) {
  const a = phut(gioBd);
  const b = phut(gioKt);
  let vang = 0;
  if (s.gia_gio_vang !== null && s.gia_gio_vang !== undefined) {
    if (s.vang_cuoi_tuan && thuTrongTuan(ngay) >= 6) vang = b - a;
    else vang = Math.max(0, Math.min(b, phut(s.gio_vang_den)) - Math.max(a, phut(s.gio_vang_tu)));
  }
  return Math.floor((s.gia_thue * (b - a - vang) + (s.gia_gio_vang || 0) * vang) / 60);
}

const chuoi = (v) => (typeof v === 'string' ? v.trim() : '');
const co = (v) => v !== undefined && v !== null && String(v).trim() !== '';
const sai = (res, loi, status = 400) => res.status(status).json({ loi });

/** Bọc handler async để lỗi rơi về middleware xử lý lỗi. */
const bat = (fn) => (req, res, next) => fn(req, res, next).catch(next);

function taoApp() {
  const app = express();
  app.use(express.json({ limit: '100kb' }));

  app.get('/', (req, res) => res.json({ ten: 'datsanthethao-api', trangThai: 'ok' }));

  app.get('/health', bat(async (req, res) => {
    await pool.query('select 1');
    res.json({ ok: true });
  }));

  // ======================= TÀI KHOẢN =======================

  app.post('/auth/dang-nhap', bat(async (req, res) => {
    const k = chuoi(req.body.taiKhoan);
    const matKhau = String(req.body.matKhau || '');
    const { rows } = await pool.query(
      `select ${COT_TAI_KHOAN}, t.mat_khau from tai_khoan t
       where t.sdt = $1 or lower(t.email) = lower($1) limit 1`, [k]);
    if (!rows.length || !(await bcrypt.compare(matKhau, rows[0].mat_khau))) {
      return sai(res, 'sai_tai_khoan_hoac_mat_khau', 401);
    }
    const { mat_khau, ...taiKhoan } = rows[0];
    res.json({ token: taoToken(taiKhoan.id), taiKhoan });
  }));

  app.post('/auth/dang-ky', bat(async (req, res) => {
    const hoTen = chuoi(req.body.hoTen);
    const sdt = chuoi(req.body.sdt);
    const email = chuoi(req.body.email);
    const matKhau = String(req.body.matKhau || '');
    if (!hoTen || !sdt || !email) return sai(res, 'thieu_thong_tin');
    if (matKhau.length < MAT_KHAU_TOI_THIEU) return sai(res, 'mat_khau_qua_ngan');

    const trung = await pool.query(
      `select sdt = $1 as "trungSdt" from tai_khoan where sdt = $1 or lower(email) = lower($2)
       order by (sdt = $1) desc limit 1`, [sdt, email]);
    if (trung.rows.length) return sai(res, trung.rows[0].trungSdt ? 'trung_sdt' : 'trung_email', 409);

    const bam = await bcrypt.hash(matKhau, 10);
    try {
      const { rows } = await pool.query(
        `insert into tai_khoan as t (ho_ten, sdt, email, mat_khau, vai_tro)
         values ($1, $2, $3, $4, 'quan_ly') returning ${COT_TAI_KHOAN}`, [hoTen, sdt, email, bam]);
      await damBaoDanhMuc(pool, rows[0].id);
      res.status(201).json({ token: taoToken(rows[0].id), taiKhoan: rows[0] });
    } catch (e) {
      if (e.code === '23505') return sai(res, e.constraint === 'tai_khoan_sdt_key' ? 'trung_sdt' : 'trung_email', 409);
      throw e;
    }
  }));

  /**
   * Quên mật khẩu bước 1: gửi mã 6 số về email đã đăng ký.
   * Luôn trả ok dù email có tồn tại hay không (không để người ngoài dò email nào có tài khoản).
   */
  app.post('/auth/quen-mat-khau', bat(async (req, res) => {
    if (!coGuiEmail()) return sai(res, 'chua_cau_hinh_email', 503);
    const email = chuoi(req.body.email);
    if (!email) return sai(res, 'thieu_thong_tin');
    const { rows } = await pool.query(
      `select t.id, t.email, (m.tao_luc > now() - make_interval(secs => $2)) as "vuaGui"
       from tai_khoan t left join ma_dat_lai_mat_khau m on m.tai_khoan_id = t.id
       where lower(t.email) = lower($1)`, [email, OTP_CACH_GIAY]);
    if (!rows.length || rows[0].vuaGui) return res.json({ ok: true });

    const ma = String(crypto.randomInt(0, 1_000_000)).padStart(6, '0');
    await pool.query(
      `insert into ma_dat_lai_mat_khau (tai_khoan_id, ma_bam, het_han, so_lan_sai, tao_luc)
       values ($1, $2, now() + make_interval(mins => $3), 0, now())
       on conflict (tai_khoan_id) do update set ma_bam = excluded.ma_bam, het_han = excluded.het_han,
         so_lan_sai = 0, tao_luc = now()`, [rows[0].id, await bcrypt.hash(ma, 8), OTP_PHUT]);
    try {
      await guiEmail(rows[0].email, `Mã đặt lại mật khẩu: ${ma}`,
        `<p>Mã đặt lại mật khẩu app Đặt Sân Thể Thao của bạn là:</p>
         <p style="font-size:28px;font-weight:bold;letter-spacing:6px">${ma}</p>
         <p>Mã có hiệu lực ${OTP_PHUT} phút. Nếu bạn không yêu cầu, hãy bỏ qua email này.</p>`);
    } catch (e) {
      console.error('Gửi email OTP lỗi:', e.message);
      await pool.query('delete from ma_dat_lai_mat_khau where tai_khoan_id = $1', [rows[0].id]);
      return sai(res, 'gui_email_that_bai', 502);
    }
    res.json({ ok: true });
  }));

  /** Quên mật khẩu bước 2: email + mã 6 số + mật khẩu mới. Sai quá 5 lần thì mã bị huỷ. */
  app.post('/auth/dat-lai-mat-khau', bat(async (req, res) => {
    const email = chuoi(req.body.email);
    const ma = chuoi(req.body.ma);
    const matKhauMoi = String(req.body.matKhauMoi || '');
    if (!email || !/^\d{6}$/.test(ma)) return sai(res, 'ma_sai_hoac_het_han');
    if (matKhauMoi.length < MAT_KHAU_TOI_THIEU) return sai(res, 'mat_khau_qua_ngan');

    const kq = await giaoDich(async (c) => {
      const { rows } = await c.query(
        `select m.tai_khoan_id as id, m.ma_bam, m.so_lan_sai, m.het_han < now() as "hetHan"
         from ma_dat_lai_mat_khau m join tai_khoan t on t.id = m.tai_khoan_id
         where lower(t.email) = lower($1) for update of m`, [email]);
      if (!rows.length) return false;
      const m = rows[0];
      if (m.hetHan || m.so_lan_sai >= OTP_SAI_TOI_DA) {
        await c.query('delete from ma_dat_lai_mat_khau where tai_khoan_id = $1', [m.id]);
        return false;
      }
      if (!(await bcrypt.compare(ma, m.ma_bam))) {
        await c.query('update ma_dat_lai_mat_khau set so_lan_sai = so_lan_sai + 1 where tai_khoan_id = $1', [m.id]);
        return false;
      }
      await c.query('update tai_khoan set mat_khau = $2 where id = $1', [m.id, await bcrypt.hash(matKhauMoi, 10)]);
      await c.query('delete from ma_dat_lai_mat_khau where tai_khoan_id = $1', [m.id]);
      return true;
    });
    if (!kq) return sai(res, 'ma_sai_hoac_het_han');
    res.json({ ok: true });
  }));

  // Mọi đường dẫn bên dưới cần đăng nhập
  app.use(canDangNhap);

  app.get('/toi', bat(async (req, res) => {
    const { rows } = await pool.query(`select ${COT_TAI_KHOAN} from tai_khoan t where t.id = $1`, [req.taiKhoanId]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  app.put('/toi', bat(async (req, res) => {
    const hoTen = chuoi(req.body.hoTen);
    const email = chuoi(req.body.email);
    if (!hoTen || !email) return sai(res, 'thieu_thong_tin');
    try {
      const { rows } = await pool.query(
        `update tai_khoan t set ho_ten = $2, email = $3 where t.id = $1 returning ${COT_TAI_KHOAN}`,
        [req.taiKhoanId, hoTen, email]);
      if (!rows.length) return sai(res, 'khong_tim_thay', 404);
      res.json(rows[0]);
    } catch (e) {
      if (e.code === '23505') return sai(res, 'trung_email', 409);
      throw e;
    }
  }));

  app.put('/toi/mat-khau', bat(async (req, res) => {
    const matKhauMoi = String(req.body.matKhauMoi || '');
    if (matKhauMoi.length < MAT_KHAU_TOI_THIEU) return sai(res, 'mat_khau_qua_ngan');
    const { rows } = await pool.query('select mat_khau from tai_khoan where id = $1', [req.taiKhoanId]);
    if (!rows.length || !(await bcrypt.compare(String(req.body.matKhauCu || ''), rows[0].mat_khau))) {
      return sai(res, 'sai_mat_khau_cu');
    }
    await pool.query('update tai_khoan set mat_khau = $2 where id = $1',
      [req.taiKhoanId, await bcrypt.hash(matKhauMoi, 10)]);
    res.json({ ok: true });
  }));

  // ======================= DANH MỤC SÂN =======================

  /** Danh mục của tài khoản, kèm số sân đang dùng (không tính sân ngừng hoạt động). */
  app.get('/danh-muc', bat(async (req, res) => {
    await damBaoDanhMuc(pool, req.taiKhoanId);
    const { rows } = await pool.query(
      `select ${COT_DANH_MUC},
         (select count(*)::int from san s where s.danh_muc_id = d.id and s.trang_thai <> '${SAN_NGUNG}') as "soSan"
       from danh_muc_san d where d.tai_khoan_id = $1 order by d.thu_tu, d.id`, [req.taiKhoanId]);
    res.json(rows);
  }));

  function docDanhMuc(body) {
    const d = {
      ten: chuoi(body.ten).replace(/\s+/g, ' '),
      bieuTuong: chuoi(body.bieuTuong) || 'khac',
      mau: chuoi(body.mau) || 'xanh_chinh',
    };
    if (!d.ten || d.ten.length > DANH_MUC_TEN_TOI_DA
      || !BIEU_TUONG.includes(d.bieuTuong) || !MAU_DANH_MUC.includes(d.mau)) return null;
    return d;
  }

  app.post('/danh-muc', bat(async (req, res) => {
    const d = docDanhMuc(req.body);
    if (!d) return sai(res, 'du_lieu_khong_hop_le');
    try {
      const { rows } = await pool.query(
        `insert into danh_muc_san as d (tai_khoan_id, ten, bieu_tuong, mau, thu_tu)
         select $1, $2, $3, $4, coalesce(max(thu_tu), 0) + 1 from danh_muc_san where tai_khoan_id = $1
         returning ${COT_DANH_MUC}, 0 as "soSan"`, [req.taiKhoanId, d.ten, d.bieuTuong, d.mau]);
      res.status(201).json(rows[0]);
    } catch (e) {
      if (e.code === '23505') return sai(res, 'trung_danh_muc', 409);
      throw e;
    }
  }));

  /** Sửa danh mục; đổi tên thì tên loại của mọi sân trong danh mục đổi theo. */
  app.put('/danh-muc/:id', bat(async (req, res) => {
    const d = docDanhMuc(req.body);
    if (!d) return sai(res, 'du_lieu_khong_hop_le');
    try {
      const kq = await giaoDich(async (c) => {
        const { rows } = await c.query(
          `update danh_muc_san d set ten = $3, bieu_tuong = $4, mau = $5
           where d.id = $1 and d.tai_khoan_id = $2 returning ${COT_DANH_MUC}`,
          [req.params.id, req.taiKhoanId, d.ten, d.bieuTuong, d.mau]);
        if (!rows.length) return null;
        await c.query('update san set loai_san = $2 where danh_muc_id = $1', [req.params.id, d.ten]);
        const dem = await c.query(
          `select count(*)::int as n from san where danh_muc_id = $1 and trang_thai <> '${SAN_NGUNG}'`,
          [req.params.id]);
        return { ...rows[0], soSan: dem.rows[0].n };
      });
      if (!kq) return sai(res, 'khong_tim_thay', 404);
      res.json(kq);
    } catch (e) {
      if (e.code === '23505') return sai(res, 'trung_danh_muc', 409);
      throw e;
    }
  }));

  /** Chỉ xoá được danh mục không còn sân nào đang dùng (sân ngừng hoạt động thì bỏ liên kết). */
  app.delete('/danh-muc/:id', bat(async (req, res) => {
    const kq = await giaoDich(async (c) => {
      const d = await c.query('select id from danh_muc_san where id = $1 and tai_khoan_id = $2 for update',
        [req.params.id, req.taiKhoanId]);
      if (!d.rows.length) return { loi: 'khong_tim_thay', status: 404 };
      const dem = await c.query(
        `select count(*)::int as n from san where danh_muc_id = $1 and trang_thai <> '${SAN_NGUNG}'`,
        [req.params.id]);
      if (dem.rows[0].n > 0) return { loi: 'danh_muc_dang_dung', status: 409, soSan: dem.rows[0].n };
      await c.query('delete from danh_muc_san where id = $1', [req.params.id]);
      return { ok: true };
    });
    if (kq.loi) return res.status(kq.status).json({ loi: kq.loi, soSan: kq.soSan });
    res.json({ ok: true });
  }));

  // ======================= SÂN =======================

  /** ?tuKhoa=&loaiSan=&trangThai= (mặc định: mọi sân trừ "ngừng hoạt động") */
  app.get('/san', bat(async (req, res) => {
    const where = ['s.tai_khoan_id = $1'];
    const args = [req.taiKhoanId];
    if (co(req.query.trangThai)) {
      args.push(req.query.trangThai);
      where.push(`s.trang_thai = $${args.length}`);
    } else {
      where.push(`s.trang_thai <> '${SAN_NGUNG}'`);
    }
    if (co(req.query.tuKhoa)) {
      args.push(`%${String(req.query.tuKhoa).trim()}%`);
      where.push(`(s.ten_san ilike $${args.length} or s.dia_chi ilike $${args.length})`);
    }
    if (co(req.query.danhMucId)) {
      args.push(req.query.danhMucId);
      where.push(`s.danh_muc_id = $${args.length}`);
    } else if (co(req.query.loaiSan)) {
      args.push(req.query.loaiSan);
      where.push(`s.loai_san = $${args.length}`);
    }
    const { rows } = await pool.query(
      `select ${COT_SAN} from san s where ${where.join(' and ')} order by lower(s.ten_san)`, args);
    res.json(rows);
  }));

  app.get('/san/dem', bat(async (req, res) => {
    const { rows } = await pool.query(
      `select count(*)::int as "soLuong" from san where tai_khoan_id = $1 and trang_thai <> '${SAN_NGUNG}'`,
      [req.taiKhoanId]);
    res.json(rows[0]);
  }));

  app.get('/san/:id', bat(async (req, res) => {
    const { rows } = await pool.query(`select ${COT_SAN} from san s where s.id = $1 and s.tai_khoan_id = $2`,
      [req.params.id, req.taiKhoanId]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  function docSan(body) {
    const s = {
      tenSan: chuoi(body.tenSan),
      loaiSan: chuoi(body.loaiSan),
      danhMucId: co(body.danhMucId) ? Number(body.danhMucId) : null,
      giaThue: Number(body.giaThue),
      diaChi: chuoi(body.diaChi),
      moTa: chuoi(body.moTa),
      trangThai: chuoi(body.trangThai) || 'hoat_dong',
      gioMoCua: chuoi(body.gioMoCua) || '06:00',
      gioDongCua: chuoi(body.gioDongCua) || '22:00',
      giaGioVang: co(body.giaGioVang) ? Number(body.giaGioVang) : null,
      gioVangTu: chuoi(body.gioVangTu) || '17:00',
      gioVangDen: chuoi(body.gioVangDen) || '22:00',
      vangCuoiTuan: body.vangCuoiTuan === undefined ? true : body.vangCuoiTuan === true,
    };
    if (!s.tenSan || (!s.loaiSan && !s.danhMucId)
      || (s.danhMucId !== null && !Number.isInteger(s.danhMucId)) || !Number.isInteger(s.giaThue) || s.giaThue < 0
      || !TRANG_THAI_SAN.includes(s.trangThai)
      || ![s.gioMoCua, s.gioDongCua, s.gioVangTu, s.gioVangDen].every((g) => GIO.test(g))
      || s.gioDongCua <= s.gioMoCua || s.gioVangDen <= s.gioVangTu
      || (s.giaGioVang !== null && (!Number.isInteger(s.giaGioVang) || s.giaGioVang < 0))) return null;
    return s;
  }

  /**
   * Gắn danh mục cho sân: theo danhMucId (app mới) hoặc theo tên loaiSan (app cũ; chưa có thì tạo).
   * Trả false nếu danhMucId không thuộc tài khoản.
   */
  async function ganDanhMuc(c, taiKhoanId, s) {
    if (s.danhMucId) {
      const { rows } = await c.query('select id, ten from danh_muc_san where id = $1 and tai_khoan_id = $2',
        [s.danhMucId, taiKhoanId]);
      if (!rows.length) return false;
      s.loaiSan = rows[0].ten;
      return true;
    }
    await damBaoDanhMuc(c, taiKhoanId);
    const ten = s.loaiSan.slice(0, DANH_MUC_TEN_TOI_DA);
    const { rows } = await c.query(
      `with moi as (
         insert into danh_muc_san (tai_khoan_id, ten, thu_tu)
         select $1, $2, coalesce(max(thu_tu), 0) + 1 from danh_muc_san where tai_khoan_id = $1
         on conflict do nothing returning id, ten)
       select id, ten from moi
       union all
       select id, ten from danh_muc_san where tai_khoan_id = $1 and lower(btrim(ten)) = lower(btrim($2))
       limit 1`, [taiKhoanId, ten]);
    s.danhMucId = Number(rows[0].id);
    s.loaiSan = rows[0].ten;
    return true;
  }

  const thamSoSan = (s) => [s.tenSan, s.loaiSan, s.danhMucId, s.giaThue, s.diaChi, s.moTa, s.trangThai,
    s.gioMoCua, s.gioDongCua, s.giaGioVang, s.gioVangTu, s.gioVangDen, s.vangCuoiTuan];

  app.post('/san', bat(async (req, res) => {
    const s = docSan(req.body);
    if (!s) return sai(res, 'du_lieu_khong_hop_le');
    const kq = await giaoDich(async (c) => {
      if (!await ganDanhMuc(c, req.taiKhoanId, s)) return null;
      const { rows } = await c.query(
        `insert into san as s (tai_khoan_id, ten_san, loai_san, danh_muc_id, gia_thue, dia_chi, mo_ta, trang_thai,
           gio_mo_cua, gio_dong_cua, gia_gio_vang, gio_vang_tu, gio_vang_den, vang_cuoi_tuan)
         values ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14) returning ${COT_SAN}`,
        [req.taiKhoanId, ...thamSoSan(s)]);
      return rows[0];
    });
    if (!kq) return sai(res, 'danh_muc_khong_hop_le');
    res.status(201).json(kq);
  }));

  app.put('/san/:id', bat(async (req, res) => {
    const s = docSan(req.body);
    if (!s) return sai(res, 'du_lieu_khong_hop_le');
    const kq = await giaoDich(async (c) => {
      if (!await ganDanhMuc(c, req.taiKhoanId, s)) return 'danh_muc';
      const { rows } = await c.query(
        `update san s set ten_san = $3, loai_san = $4, danh_muc_id = $5, gia_thue = $6, dia_chi = $7, mo_ta = $8,
           trang_thai = $9, gio_mo_cua = $10, gio_dong_cua = $11, gia_gio_vang = $12, gio_vang_tu = $13,
           gio_vang_den = $14, vang_cuoi_tuan = $15
         where s.id = $1 and s.tai_khoan_id = $2 returning ${COT_SAN}`,
        [req.params.id, req.taiKhoanId, ...thamSoSan(s)]);
      return rows[0] || null;
    });
    if (kq === 'danh_muc') return sai(res, 'danh_muc_khong_hop_le');
    if (!kq) return sai(res, 'khong_tim_thay', 404);
    res.json(kq);
  }));

  /** Sân chưa có đơn -> xoá hẳn ("xoa_han"); đã có đơn -> chuyển "ngừng hoạt động" ("xoa_mem"). */
  app.delete('/san/:id', bat(async (req, res) => {
    const kq = await giaoDich(async (c) => {
      const s = await c.query('select id from san where id = $1 and tai_khoan_id = $2 for update',
        [req.params.id, req.taiKhoanId]);
      if (!s.rows.length) return null;
      const coDon = await c.query('select 1 from don_dat where san_id = $1 limit 1', [req.params.id]);
      if (coDon.rows.length) {
        await c.query(`update san set trang_thai = '${SAN_NGUNG}' where id = $1`, [req.params.id]);
        return 'xoa_mem';
      }
      await c.query('delete from san where id = $1', [req.params.id]);
      return 'xoa_han';
    });
    if (!kq) return sai(res, 'khong_tim_thay', 404);
    res.json({ ketQua: kq });
  }));

  /** Khung giờ đã có người đặt (đơn chưa huỷ) của 1 sân trong 1 ngày. */
  app.get('/san/:id/lich', bat(async (req, res) => {
    if (!NGAY.test(req.query.ngay || '')) return sai(res, 'sai_ngay');
    const { rows } = await pool.query(
      `select d.id, d.gio_bat_dau as "gioBatDau", d.gio_ket_thuc as "gioKetThuc"
       from don_dat d join san s on s.id = d.san_id
       where d.san_id = $1 and s.tai_khoan_id = $2 and d.ngay_dat = $3 and d.trang_thai <> '${DON_HUY}'
       order by d.gio_bat_dau`, [req.params.id, req.taiKhoanId, req.query.ngay]);
    res.json(rows);
  }));

  // ======================= ĐƠN ĐẶT =======================

  /**
   * Hai khoảng [bd1, kt1) và [bd2, kt2) chồng nhau khi bd1 < kt2 và kt1 > bd2. Đơn huỷ không chiếm chỗ.
   * boQuaDonId: khi sửa đơn thì không tính chính nó.
   */
  async function trungLich(c, sanId, ngay, gioBd, gioKt, boQuaDonId = 0) {
    const { rows } = await c.query(
      `select 1 from don_dat where san_id = $1 and ngay_dat = $2 and trang_thai <> '${DON_HUY}'
       and gio_bat_dau < $4 and gio_ket_thuc > $3 and id <> $5 limit 1`, [sanId, ngay, gioBd, gioKt, boQuaDonId]);
    return rows.length > 0;
  }

  /** Khoá sân (của tài khoản) để 2 người thao tác cùng lúc không chen được vào cùng 1 khung giờ. */
  async function khoaSan(c, sanId, taiKhoanId) {
    const { rows } = await c.query('select * from san where id = $1 and tai_khoan_id = $2 for update',
      [sanId, taiKhoanId]);
    return rows[0] || null;
  }

  const trongGioMoCua = (san, gioBd, gioKt) => gioBd >= san.gio_mo_cua && gioKt <= san.gio_dong_cua;

  app.get('/don/trung-lich', bat(async (req, res) => {
    const { sanId, ngay, gioBatDau, gioKetThuc } = req.query;
    if (!NGAY.test(ngay || '') || !GIO.test(gioBatDau || '') || !GIO.test(gioKetThuc || '')) {
      return sai(res, 'du_lieu_khong_hop_le');
    }
    const cuaToi = await pool.query('select 1 from san where id = $1 and tai_khoan_id = $2', [sanId, req.taiKhoanId]);
    if (!cuaToi.rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json({ trung: await trungLich(pool, sanId, ngay, gioBatDau, gioKetThuc, Number(req.query.boQuaDonId) || 0) });
  }));

  /** Đọc + kiểm tra thông tin chung của đơn (tạo / sửa). */
  function docDon(b) {
    const don = {
      sanId: Number(b.sanId),
      tenKhach: chuoi(b.tenKhach),
      sdtKhach: chuoi(b.sdtKhach),
      ghiChu: chuoi(b.ghiChu),
      ngayDat: chuoi(b.ngayDat),
      gioBatDau: chuoi(b.gioBatDau),
      gioKetThuc: chuoi(b.gioKetThuc),
    };
    if (!Number.isInteger(don.sanId) || !don.tenKhach || !don.sdtKhach || !ngayHopLe(don.ngayDat)
      || !GIO.test(don.gioBatDau) || !GIO.test(don.gioKetThuc) || don.gioKetThuc <= don.gioBatDau) return null;
    return don;
  }

  /**
   * Tạo đơn. Chủ sân tự tạo nên mặc định "đã xác nhận"; giuCho = true -> "chờ xác nhận" (giữ chỗ, chưa cọc).
   * daThu: số tiền khách đã đưa (cọc). Tổng tiền do máy chủ tính theo giá sân (có giờ vàng).
   */
  app.post('/don', bat(async (req, res) => {
    const don = docDon(req.body);
    const daThu = co(req.body.daThu) ? Number(req.body.daThu) : 0;
    if (!don || !Number.isInteger(daThu) || daThu < 0) return sai(res, 'du_lieu_khong_hop_le');
    const trangThai = req.body.giuCho === true ? 'cho_xac_nhan' : 'da_xac_nhan';

    const kq = await giaoDich(async (c) => {
      const san = await khoaSan(c, don.sanId, req.taiKhoanId);
      if (!san) return { loi: 'khong_tim_thay', status: 404 };
      if (!trongGioMoCua(san, don.gioBatDau, don.gioKetThuc)) return { loi: 'ngoai_gio_mo_cua', status: 400 };
      if (await trungLich(c, don.sanId, don.ngayDat, don.gioBatDau, don.gioKetThuc)) {
        return { loi: 'trung_lich', status: 409 };
      }
      const tongTien = tinhTien(san, don.ngayDat, don.gioBatDau, don.gioKetThuc);
      if (daThu > tongTien) return { loi: 'tien_thu_qua_lon', status: 400 };
      const { rows } = await c.query(
        `insert into don_dat (san_id, ten_khach, sdt_khach, ghi_chu, ngay_dat, gio_bat_dau, gio_ket_thuc,
           don_gia, tong_tien, da_thu, trang_thai)
         values ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11) returning id`,
        [don.sanId, don.tenKhach, don.sdtKhach, don.ghiChu, don.ngayDat, don.gioBatDau, don.gioKetThuc,
          san.gia_thue, tongTien, daThu, trangThai]);
      const moi = await c.query(`${CHON_DON} where d.id = $1`, [rows[0].id]);
      return { don: moi.rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.status(201).json(kq.don);
  }));

  /** Sửa đơn (đổi sân / ngày / giờ / thông tin khách) khi đơn còn hiệu lực. Tính lại tổng tiền. */
  app.put('/don/:id', bat(async (req, res) => {
    const don = docDon(req.body);
    if (!don) return sai(res, 'du_lieu_khong_hop_le');
    const kq = await giaoDich(async (c) => {
      const cu = await c.query(
        `select d.id, d.trang_thai from don_dat d join san s on s.id = d.san_id
         where d.id = $1 and s.tai_khoan_id = $2 for update of d`, [req.params.id, req.taiKhoanId]);
      if (!cu.rows.length) return { loi: 'khong_tim_thay', status: 404 };
      if (!['cho_xac_nhan', 'da_xac_nhan'].includes(cu.rows[0].trang_thai)) return { loi: 'khong_the_sua', status: 409 };
      const san = await khoaSan(c, don.sanId, req.taiKhoanId);
      if (!san) return { loi: 'khong_tim_thay', status: 404 };
      if (!trongGioMoCua(san, don.gioBatDau, don.gioKetThuc)) return { loi: 'ngoai_gio_mo_cua', status: 400 };
      if (await trungLich(c, don.sanId, don.ngayDat, don.gioBatDau, don.gioKetThuc, cu.rows[0].id)) {
        return { loi: 'trung_lich', status: 409 };
      }
      await c.query(
        `update don_dat set san_id = $2, ten_khach = $3, sdt_khach = $4, ghi_chu = $5, ngay_dat = $6,
           gio_bat_dau = $7, gio_ket_thuc = $8, don_gia = $9, tong_tien = $10 where id = $1`,
        [cu.rows[0].id, don.sanId, don.tenKhach, don.sdtKhach, don.ghiChu, don.ngayDat, don.gioBatDau,
          don.gioKetThuc, san.gia_thue, tinhTien(san, don.ngayDat, don.gioBatDau, don.gioKetThuc)]);
      const moi = await c.query(`${CHON_DON} where d.id = $1`, [cu.rows[0].id]);
      return { don: moi.rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.json(kq.don);
  }));

  /** ?tuKhoa= (tên khách / SĐT / tên sân) &trangThai= &ngay= ; mới nhất trước, cùng ngày theo giờ. */
  app.get('/don', bat(async (req, res) => {
    const where = ['s.tai_khoan_id = $1'];
    const args = [req.taiKhoanId];
    if (co(req.query.tuKhoa)) {
      args.push(`%${String(req.query.tuKhoa).trim()}%`);
      const i = args.length;
      where.push(`(d.ten_khach ilike $${i} or d.sdt_khach ilike $${i} or s.ten_san ilike $${i})`);
    }
    if (co(req.query.trangThai)) {
      args.push(req.query.trangThai);
      where.push(`d.trang_thai = $${args.length}`);
    }
    if (co(req.query.ngay)) {
      args.push(req.query.ngay);
      where.push(`d.ngay_dat = $${args.length}`);
    }
    if (co(req.query.sdt)) {
      args.push(String(req.query.sdt).trim());
      where.push(`d.sdt_khach = $${args.length}`);
    }
    if (co(req.query.lichCoDinhId)) {
      args.push(req.query.lichCoDinhId);
      where.push(`d.lich_co_dinh_id = $${args.length}`);
    }
    const { rows } = await pool.query(
      `${CHON_DON} where ${where.join(' and ')} order by d.ngay_dat desc, d.gio_bat_dau asc, d.id`, args);
    res.json(rows);
  }));

  /** ?ngay= : số đơn chưa huỷ trong ngày ; ?trangThai= : số đơn theo trạng thái. */
  app.get('/don/dem', bat(async (req, res) => {
    const args = [req.taiKhoanId];
    let dk;
    if (co(req.query.ngay)) {
      args.push(req.query.ngay);
      dk = `d.ngay_dat = $2 and d.trang_thai <> '${DON_HUY}'`;
    } else if (co(req.query.trangThai)) {
      args.push(req.query.trangThai);
      dk = 'd.trang_thai = $2';
    } else {
      return sai(res, 'thieu_dieu_kien');
    }
    const { rows } = await pool.query(
      `select count(*)::int as "soLuong" from don_dat d join san s on s.id = d.san_id
       where s.tai_khoan_id = $1 and ${dk}`, args);
    res.json(rows[0]);
  }));

  app.get('/don/:id', bat(async (req, res) => {
    const { rows } = await pool.query(`${CHON_DON} where d.id = $1 and s.tai_khoan_id = $2`,
      [req.params.id, req.taiKhoanId]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  /**
   * Đổi trạng thái đơn theo luồng hợp lệ (xác nhận, hoàn thành, huỷ) và/hoặc ghi số tiền đã thu.
   * Body: { trangThai?, daThu? } – daThu là TỔNG số tiền đã thu (0..tổng tiền).
   */
  app.patch('/don/:id', bat(async (req, res) => {
    const coTrangThai = co(req.body.trangThai);
    const coTien = co(req.body.daThu);
    if (!coTrangThai && !coTien) return sai(res, 'du_lieu_khong_hop_le');
    const kq = await giaoDich(async (c) => {
      const { rows } = await c.query(
        `select d.id, d.trang_thai, d.tong_tien, d.da_thu from don_dat d join san s on s.id = d.san_id
         where d.id = $1 and s.tai_khoan_id = $2 for update of d`, [req.params.id, req.taiKhoanId]);
      if (!rows.length) return { loi: 'khong_tim_thay', status: 404 };
      const d = rows[0];
      let trangThai = d.trang_thai;
      if (coTrangThai) {
        const moi = chuoi(req.body.trangThai);
        if (!(CHUYEN_HOP_LE[d.trang_thai] || []).includes(moi)) return { loi: 'khong_the_chuyen', status: 409 };
        trangThai = moi;
      }
      let daThu = d.da_thu;
      if (coTien) {
        daThu = Number(req.body.daThu);
        if (!Number.isInteger(daThu) || daThu < 0 || daThu > d.tong_tien) return { loi: 'tien_thu_khong_hop_le', status: 400 };
      }
      await c.query('update don_dat set trang_thai = $2, da_thu = $3 where id = $1', [d.id, trangThai, daThu]);
      const moi = await c.query(`${CHON_DON} where d.id = $1`, [d.id]);
      return { don: moi.rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.json(kq.don);
  }));

  // ======================= LỊCH CỐ ĐỊNH HẰNG TUẦN =======================

  const COT_LICH = `l.id, l.san_id as "sanId", s.ten_san as "tenSan", l.ten_khach as "tenKhach",
    l.sdt_khach as "sdtKhach", l.thu, l.gio_bat_dau as "gioBatDau", l.gio_ket_thuc as "gioKetThuc",
    l.tu_ngay as "tuNgay", l.den_ngay as "denNgay"`;

  /**
   * Tạo lịch cố định: mỗi tuần vào các thứ trong "thu" (1 = T2 ... 7 = CN), từ tuNgay đến denNgay.
   * Tạo 1 đơn cho mỗi buổi; buổi nào trùng lịch thì bỏ qua và báo lại trong "biTrung".
   * xemTruoc = true: chỉ tính (số buổi, buổi trùng, tổng tiền), không lưu gì.
   */
  app.post('/lich-co-dinh', bat(async (req, res) => {
    const b = req.body;
    const don = docDon({ ...b, ngayDat: b.tuNgay });
    const denNgay = chuoi(b.denNgay);
    const thu = Array.isArray(b.thu) ? [...new Set(b.thu.map(Number))].filter((t) => t >= 1 && t <= 7).sort() : [];
    if (!don || !ngayHopLe(denNgay) || denNgay < don.ngayDat || !thu.length) return sai(res, 'du_lieu_khong_hop_le');
    if ((Date.parse(denNgay) - Date.parse(don.ngayDat)) / 864e5 > LICH_TOI_DA_NGAY) return sai(res, 'lich_qua_dai');

    const ngays = [];
    for (let t = Date.parse(`${don.ngayDat}T00:00:00Z`); t <= Date.parse(`${denNgay}T00:00:00Z`); t += 864e5) {
      const ngay = new Date(t).toISOString().slice(0, 10);
      if (thu.includes(thuTrongTuan(ngay))) ngays.push(ngay);
    }

    const kq = await giaoDich(async (c) => {
      const san = await khoaSan(c, don.sanId, req.taiKhoanId);
      if (!san) return { loi: 'khong_tim_thay', status: 404 };
      if (!trongGioMoCua(san, don.gioBatDau, don.gioKetThuc)) return { loi: 'ngoai_gio_mo_cua', status: 400 };
      const taoDuoc = [];
      const biTrung = [];
      for (const ngay of ngays) {
        if (await trungLich(c, don.sanId, ngay, don.gioBatDau, don.gioKetThuc)) biTrung.push(ngay);
        else taoDuoc.push({ ngay, tien: tinhTien(san, ngay, don.gioBatDau, don.gioKetThuc) });
      }
      const tom = { soBuoi: taoDuoc.length, tongTien: taoDuoc.reduce((t, x) => t + x.tien, 0),
        ngayTao: taoDuoc.map((x) => x.ngay), biTrung };
      if (b.xemTruoc === true) return tom;
      if (!taoDuoc.length) return { loi: 'trung_lich', status: 409 };

      const lich = await c.query(
        `insert into lich_co_dinh (san_id, ten_khach, sdt_khach, thu, gio_bat_dau, gio_ket_thuc, tu_ngay, den_ngay)
         values ($1, $2, $3, $4, $5, $6, $7, $8) returning id`,
        [don.sanId, don.tenKhach, don.sdtKhach, thu, don.gioBatDau, don.gioKetThuc, don.ngayDat, denNgay]);
      const trangThai = b.giuCho === true ? 'cho_xac_nhan' : 'da_xac_nhan';
      for (const x of taoDuoc) {
        await c.query(
          `insert into don_dat (san_id, ten_khach, sdt_khach, ghi_chu, ngay_dat, gio_bat_dau, gio_ket_thuc,
             don_gia, tong_tien, trang_thai, lich_co_dinh_id)
           values ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11)`,
          [don.sanId, don.tenKhach, don.sdtKhach, don.ghiChu, x.ngay, don.gioBatDau, don.gioKetThuc,
            san.gia_thue, x.tien, trangThai, lich.rows[0].id]);
      }
      return { id: lich.rows[0].id, ...tom };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.status(b.xemTruoc === true ? 200 : 201).json(kq);
  }));

  /** Thông tin lịch cố định + số buổi còn hiệu lực từ hôm nay. */
  app.get('/lich-co-dinh/:id', bat(async (req, res) => {
    const { rows } = await pool.query(
      `select ${COT_LICH},
         (select count(*)::int from don_dat d where d.lich_co_dinh_id = l.id and d.ngay_dat >= $3
            and d.trang_thai in ${DON_CON_HIEU_LUC}) as "soBuoiSapToi",
         (select count(*)::int from don_dat d where d.lich_co_dinh_id = l.id) as "tongBuoi"
       from lich_co_dinh l join san s on s.id = l.san_id where l.id = $1 and s.tai_khoan_id = $2`,
      [req.params.id, req.taiKhoanId, homNay()]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  /** Dừng lịch cố định: huỷ mọi buổi từ hôm nay trở đi còn hiệu lực (buổi đã qua giữ nguyên). */
  app.delete('/lich-co-dinh/:id', bat(async (req, res) => {
    const coLich = await pool.query(
      'select 1 from lich_co_dinh l join san s on s.id = l.san_id where l.id = $1 and s.tai_khoan_id = $2',
      [req.params.id, req.taiKhoanId]);
    if (!coLich.rows.length) return sai(res, 'khong_tim_thay', 404);
    const kq = await pool.query(
      `update don_dat set trang_thai = '${DON_HUY}' where lich_co_dinh_id = $1 and ngay_dat >= $2
       and trang_thai in ${DON_CON_HIEU_LUC}`, [req.params.id, homNay()]);
    res.json({ soDonHuy: kq.rowCount });
  }));

  // ======================= BẢNG LỊCH TỔNG =======================

  /** ?ngay= : mọi sân (trừ đã ngừng) kèm các đơn chưa huỷ trong ngày – để xem sân nào trống giờ nào. */
  app.get('/lich-tong', bat(async (req, res) => {
    if (!ngayHopLe(req.query.ngay)) return sai(res, 'sai_ngay');
    const sans = await pool.query(
      `select ${COT_SAN} from san s where s.tai_khoan_id = $1 and s.trang_thai <> '${SAN_NGUNG}'
       order by lower(s.ten_san)`, [req.taiKhoanId]);
    const dons = await pool.query(
      `${CHON_DON} where s.tai_khoan_id = $1 and d.ngay_dat = $2 and d.trang_thai <> '${DON_HUY}'
       order by d.gio_bat_dau`, [req.taiKhoanId, req.query.ngay]);
    res.json(sans.rows.map((s) => ({ ...s, don: dons.rows.filter((d) => d.sanId === s.id) })));
  }));

  // ======================= KHÁCH HÀNG =======================

  /** Khách quen (gom theo SĐT từ các đơn). ?tuKhoa= tên/SĐT ; ?sdt= đúng 1 SĐT (để tự điền tên khi đặt). */
  app.get('/khach', bat(async (req, res) => {
    const args = [req.taiKhoanId];
    let dkSdt = '';
    let having = '';
    if (co(req.query.sdt)) {
      args.push(String(req.query.sdt).trim());
      dkSdt = `and d.sdt_khach = $${args.length}`;
    }
    if (co(req.query.tuKhoa)) {
      args.push(`%${String(req.query.tuKhoa).trim()}%`);
      having = `having bool_or(d.ten_khach ilike $${args.length} or d.sdt_khach ilike $${args.length})`;
    }
    const { rows } = await pool.query(
      `select d.sdt_khach as sdt,
         (array_agg(d.ten_khach order by d.ngay_dat desc, d.id desc))[1] as "tenKhach",
         count(*)::int as "soDon",
         (count(*) filter (where d.trang_thai = '${DON_HUY}'))::int as "soDonHuy",
         coalesce(sum(d.tong_tien) filter (where d.trang_thai in ${DON_TINH_DOANH_THU}), 0)::bigint as "tongChi",
         coalesce(sum(d.tong_tien - d.da_thu) filter (where d.trang_thai in ${DON_TINH_DOANH_THU}), 0)::bigint as "conNo",
         max(d.ngay_dat) as "lanCuoi"
       from don_dat d join san s on s.id = d.san_id
       where s.tai_khoan_id = $1 ${dkSdt}
       group by d.sdt_khach ${having}
       order by "lanCuoi" desc, "soDon" desc limit 300`, args);
    res.json(rows);
  }));

  // ======================= THỐNG KÊ =======================

  /**
   * ?tuNgay=&denNgay= : số đơn theo trạng thái, doanh thu từng sân.
   * Doanh thu = tổng tiền đơn đã xác nhận + hoàn thành (giữ chỗ chưa cọc và đơn huỷ không tính).
   * daThu = tiền đã thực nhận ; conPhaiThu = doanh thu - đã thu.
   */
  app.get('/thong-ke', bat(async (req, res) => {
    const { tuNgay, denNgay } = req.query;
    if (!NGAY.test(tuNgay || '') || !NGAY.test(denNgay || '')) return sai(res, 'sai_ngay');
    const args = [req.taiKhoanId, tuNgay, denNgay];
    const theoTrangThai = await pool.query(
      `select d.trang_thai, count(*)::int as so, coalesce(sum(d.tong_tien), 0)::bigint as tien,
         coalesce(sum(d.da_thu), 0)::bigint as thu
       from don_dat d join san s on s.id = d.san_id
       where s.tai_khoan_id = $1 and d.ngay_dat between $2 and $3 group by d.trang_thai`, args);
    const theoSan = await pool.query(
      `select s.id as "sanId", s.ten_san as "tenSan", s.loai_san as "loaiSan", count(d.id)::int as "soDon",
         coalesce(sum(d.tong_tien) filter (where d.trang_thai in ${DON_TINH_DOANH_THU}), 0)::bigint as "doanhThu"
       from don_dat d join san s on s.id = d.san_id
       where s.tai_khoan_id = $1 and d.ngay_dat between $2 and $3 and d.trang_thai <> '${DON_HUY}'
       group by s.id order by 5 desc`, args);

    const tk = { tongDon: 0, soChoXacNhan: 0, soDaXacNhan: 0, soHoanThanh: 0, soDaHuy: 0, doanhThu: 0, daThu: 0 };
    const truong = { cho_xac_nhan: 'soChoXacNhan', da_xac_nhan: 'soDaXacNhan', hoan_thanh: 'soHoanThanh', da_huy: 'soDaHuy' };
    for (const r of theoTrangThai.rows) {
      tk.tongDon += r.so;
      tk[truong[r.trang_thai]] = r.so;
      if (r.trang_thai === 'da_xac_nhan' || r.trang_thai === 'hoan_thanh') {
        tk.doanhThu += r.tien;
        tk.daThu += r.thu;
      }
    }
    res.json({ ...tk, conPhaiThu: tk.doanhThu - tk.daThu, theoSan: theoSan.rows });
  }));

  app.use((req, res) => sai(res, 'khong_co_duong_dan', 404));

  // eslint-disable-next-line no-unused-vars
  app.use((err, req, res, next) => {
    if (err.type === 'entity.parse.failed') return sai(res, 'json_khong_hop_le');
    if (err.code === '22P02') return sai(res, 'du_lieu_khong_hop_le'); // id không phải số
    console.error(err);
    sai(res, 'loi_may_chu', 500);
  });

  return app;
}

module.exports = { taoApp };
