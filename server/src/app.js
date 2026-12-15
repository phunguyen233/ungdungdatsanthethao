const express = require('express');
const bcrypt = require('bcryptjs');
const { pool, giaoDich } = require('./db');
const { taoToken, canDangNhap } = require('./auth');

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
const GIO = /^\d{2}:\d{2}$/;

/** Định dạng thời điểm giống app: yyyy-MM-dd HH:mm:ss giờ Việt Nam. */
const NGAY_TAO = (bang) =>
  `to_char(${bang}.ngay_tao at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD HH24:MI:SS') as "ngayTao"`;

const COT_TAI_KHOAN = `t.id, t.ho_ten as "hoTen", t.sdt, t.email, t.vai_tro as "vaiTro", ${NGAY_TAO('t')}`;
const COT_SAN = `s.id, s.ten_san as "tenSan", s.loai_san as "loaiSan", s.gia_thue as "giaThue",
  s.dia_chi as "diaChi", s.mo_ta as "moTa", s.trang_thai as "trangThai", ${NGAY_TAO('s')}`;
const CHON_DON = `select d.id, d.san_id as "sanId", s.ten_san as "tenSan", s.loai_san as "loaiSan",
  d.ten_khach as "tenKhach", d.sdt_khach as "sdtKhach", d.ghi_chu as "ghiChu", d.ngay_dat as "ngayDat",
  d.gio_bat_dau as "gioBatDau", d.gio_ket_thuc as "gioKetThuc", d.don_gia as "donGia",
  d.tong_tien as "tongTien", d.trang_thai as "trangThai", ${NGAY_TAO('d')}
  from don_dat d join san s on s.id = d.san_id`;

/** cho_xac_nhan -> da_xac_nhan | da_huy ; da_xac_nhan -> hoan_thanh | da_huy */
const CHUYEN_HOP_LE = {
  cho_xac_nhan: ['da_xac_nhan', DON_HUY],
  da_xac_nhan: ['hoan_thanh', DON_HUY],
};

const phut = (gio) => {
  const [h, m] = gio.split(':').map(Number);
  return h * 60 + m;
};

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
      res.status(201).json({ token: taoToken(rows[0].id), taiKhoan: rows[0] });
    } catch (e) {
      if (e.code === '23505') return sai(res, e.constraint === 'tai_khoan_sdt_key' ? 'trung_sdt' : 'trung_email', 409);
      throw e;
    }
  }));

  /** Quên mật khẩu: xác minh bằng cặp SĐT + email đã đăng ký. */
  app.post('/auth/dat-lai-mat-khau', bat(async (req, res) => {
    const matKhauMoi = String(req.body.matKhauMoi || '');
    if (matKhauMoi.length < MAT_KHAU_TOI_THIEU) return sai(res, 'mat_khau_qua_ngan');
    const { rowCount } = await pool.query(
      'update tai_khoan set mat_khau = $3 where sdt = $1 and lower(email) = lower($2)',
      [chuoi(req.body.sdt), chuoi(req.body.email), await bcrypt.hash(matKhauMoi, 10)]);
    if (!rowCount) return sai(res, 'khong_khop', 404);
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
    if (co(req.query.loaiSan)) {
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
      giaThue: Number(body.giaThue),
      diaChi: chuoi(body.diaChi),
      moTa: chuoi(body.moTa),
      trangThai: chuoi(body.trangThai) || 'hoat_dong',
    };
    if (!s.tenSan || !s.loaiSan || !Number.isInteger(s.giaThue) || s.giaThue < 0
      || !TRANG_THAI_SAN.includes(s.trangThai)) return null;
    return s;
  }

  app.post('/san', bat(async (req, res) => {
    const s = docSan(req.body);
    if (!s) return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `insert into san as s (tai_khoan_id, ten_san, loai_san, gia_thue, dia_chi, mo_ta, trang_thai)
       values ($1, $2, $3, $4, $5, $6, $7) returning ${COT_SAN}`,
      [req.taiKhoanId, s.tenSan, s.loaiSan, s.giaThue, s.diaChi, s.moTa, s.trangThai]);
    res.status(201).json(rows[0]);
  }));

  app.put('/san/:id', bat(async (req, res) => {
    const s = docSan(req.body);
    if (!s) return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `update san s set ten_san = $3, loai_san = $4, gia_thue = $5, dia_chi = $6, mo_ta = $7, trang_thai = $8
       where s.id = $1 and s.tai_khoan_id = $2 returning ${COT_SAN}`,
      [req.params.id, req.taiKhoanId, s.tenSan, s.loaiSan, s.giaThue, s.diaChi, s.moTa, s.trangThai]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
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
      `select d.gio_bat_dau as "gioBatDau", d.gio_ket_thuc as "gioKetThuc"
       from don_dat d join san s on s.id = d.san_id
       where d.san_id = $1 and s.tai_khoan_id = $2 and d.ngay_dat = $3 and d.trang_thai <> '${DON_HUY}'
       order by d.gio_bat_dau`, [req.params.id, req.taiKhoanId, req.query.ngay]);
    res.json(rows);
  }));

  // ======================= ĐƠN ĐẶT =======================

  /** Hai khoảng [bd1, kt1) và [bd2, kt2) chồng nhau khi bd1 < kt2 và kt1 > bd2. Đơn huỷ không chiếm chỗ. */
  async function trungLich(c, sanId, ngay, gioBd, gioKt) {
    const { rows } = await c.query(
      `select 1 from don_dat where san_id = $1 and ngay_dat = $2 and trang_thai <> '${DON_HUY}'
       and gio_bat_dau < $4 and gio_ket_thuc > $3 limit 1`, [sanId, ngay, gioBd, gioKt]);
    return rows.length > 0;
  }

  app.get('/don/trung-lich', bat(async (req, res) => {
    const { sanId, ngay, gioBatDau, gioKetThuc } = req.query;
    if (!NGAY.test(ngay || '') || !GIO.test(gioBatDau || '') || !GIO.test(gioKetThuc || '')) {
      return sai(res, 'du_lieu_khong_hop_le');
    }
    const cuaToi = await pool.query('select 1 from san where id = $1 and tai_khoan_id = $2', [sanId, req.taiKhoanId]);
    if (!cuaToi.rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json({ trung: await trungLich(pool, sanId, ngay, gioBatDau, gioKetThuc) });
  }));

  /** Tạo đơn: khoá theo sân để 2 người đặt cùng lúc không chen được vào cùng 1 khung giờ. */
  app.post('/don', bat(async (req, res) => {
    const b = req.body;
    const don = {
      sanId: Number(b.sanId),
      tenKhach: chuoi(b.tenKhach),
      sdtKhach: chuoi(b.sdtKhach),
      ghiChu: chuoi(b.ghiChu),
      ngayDat: chuoi(b.ngayDat),
      gioBatDau: chuoi(b.gioBatDau),
      gioKetThuc: chuoi(b.gioKetThuc),
      donGia: Number(b.donGia),
    };
    if (!don.tenKhach || !don.sdtKhach || !NGAY.test(don.ngayDat) || !GIO.test(don.gioBatDau)
      || !GIO.test(don.gioKetThuc) || don.gioKetThuc <= don.gioBatDau
      || !Number.isInteger(don.donGia) || don.donGia < 0) {
      return sai(res, 'du_lieu_khong_hop_le');
    }
    const tongTien = Math.floor(don.donGia * (phut(don.gioKetThuc) - phut(don.gioBatDau)) / 60);

    const kq = await giaoDich(async (c) => {
      const s = await c.query('select id from san where id = $1 and tai_khoan_id = $2 for update',
        [don.sanId, req.taiKhoanId]);
      if (!s.rows.length) return { loi: 'khong_tim_thay', status: 404 };
      if (await trungLich(c, don.sanId, don.ngayDat, don.gioBatDau, don.gioKetThuc)) {
        return { loi: 'trung_lich', status: 409 };
      }
      const { rows } = await c.query(
        `insert into don_dat (san_id, ten_khach, sdt_khach, ghi_chu, ngay_dat, gio_bat_dau, gio_ket_thuc,
           don_gia, tong_tien, trang_thai)
         values ($1, $2, $3, $4, $5, $6, $7, $8, $9, 'cho_xac_nhan') returning id`,
        [don.sanId, don.tenKhach, don.sdtKhach, don.ghiChu, don.ngayDat, don.gioBatDau, don.gioKetThuc,
          don.donGia, tongTien]);
      const moi = await c.query(`${CHON_DON} where d.id = $1`, [rows[0].id]);
      return { don: moi.rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.status(201).json(kq.don);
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

  /** Đổi trạng thái đơn theo luồng hợp lệ (xác nhận, hoàn thành, huỷ). */
  app.patch('/don/:id', bat(async (req, res) => {
    const moi = chuoi(req.body.trangThai);
    const { rows } = await pool.query(
      `select d.trang_thai from don_dat d join san s on s.id = d.san_id where d.id = $1 and s.tai_khoan_id = $2`,
      [req.params.id, req.taiKhoanId]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    const cu = rows[0].trang_thai;
    if (!(CHUYEN_HOP_LE[cu] || []).includes(moi)) return sai(res, 'khong_the_chuyen', 409);
    // điều kiện trạng thái cũ để 2 thao tác cùng lúc không ghi đè nhau
    const kq = await pool.query('update don_dat set trang_thai = $2 where id = $1 and trang_thai = $3',
      [req.params.id, moi, cu]);
    if (!kq.rowCount) return sai(res, 'khong_the_chuyen', 409);
    const don = await pool.query(`${CHON_DON} where d.id = $1`, [req.params.id]);
    res.json(don.rows[0]);
  }));

  // ======================= THỐNG KÊ =======================

  /** ?tuNgay=&denNgay= : số đơn theo trạng thái, doanh thu (đơn không huỷ) và doanh thu từng sân. */
  app.get('/thong-ke', bat(async (req, res) => {
    const { tuNgay, denNgay } = req.query;
    if (!NGAY.test(tuNgay || '') || !NGAY.test(denNgay || '')) return sai(res, 'sai_ngay');
    const args = [req.taiKhoanId, tuNgay, denNgay];
    const theoTrangThai = await pool.query(
      `select d.trang_thai, count(*)::int as so, coalesce(sum(d.tong_tien), 0)::bigint as tien
       from don_dat d join san s on s.id = d.san_id
       where s.tai_khoan_id = $1 and d.ngay_dat between $2 and $3 group by d.trang_thai`, args);
    const theoSan = await pool.query(
      `select s.id as "sanId", s.ten_san as "tenSan", s.loai_san as "loaiSan", count(d.id)::int as "soDon",
         coalesce(sum(d.tong_tien), 0)::bigint as "doanhThu"
       from don_dat d join san s on s.id = d.san_id
       where s.tai_khoan_id = $1 and d.ngay_dat between $2 and $3 and d.trang_thai <> '${DON_HUY}'
       group by s.id order by 5 desc`, args);

    const tk = { tongDon: 0, soChoXacNhan: 0, soDaXacNhan: 0, soHoanThanh: 0, soDaHuy: 0, doanhThu: 0 };
    const truong = { cho_xac_nhan: 'soChoXacNhan', da_xac_nhan: 'soDaXacNhan', hoan_thanh: 'soHoanThanh', da_huy: 'soDaHuy' };
    for (const r of theoTrangThai.rows) {
      tk.tongDon += r.so;
      tk[truong[r.trang_thai]] = r.so;
      if (r.trang_thai !== DON_HUY) tk.doanhThu += r.tien;
    }
    res.json({ ...tk, theoSan: theoSan.rows });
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
