const express = require('express');
const crypto = require('crypto');
const bcrypt = require('bcryptjs');
const { pool, giaoDich } = require('./db');
const { taoToken, canDangNhap } = require('./auth');
const { coGuiEmail, guiEmail } = require('./mail');
const tt = require('./thanh_toan');
const vi = require('./vi');

/*
 * API cho app Đặt Sân Thể Thao. Mỗi tài khoản là 1 chủ sân, chỉ thấy sân + đơn của mình:
 * id tài khoản lấy từ token (req.taiKhoanId), KHÔNG tin id do app gửi lên.
 * Tên trường JSON trùng với model Java (San, DonDat, TaiKhoan, ThongKe).
 */

const SAN_NGUNG = 'ngung_hoat_dong';
const DON_HUY = 'da_huy';
const DON_TU_CHOI = 'tu_choi';
/** Đơn đã huỷ / bị từ chối: không giữ chỗ, không tính doanh thu. */
const DON_KHONG_GIU_CHO = `('da_huy', 'tu_choi')`;
/** Sân khách nhìn thấy: sân hoạt động, thuộc cơ sở đã duyệt, không tạm ngừng, chủ sân không bị khoá. */
const TU_SAN_CONG_KHAI = `san s join co_so c on c.id = s.co_so_id join tai_khoan ct on ct.id = c.chu_id`;
// Khách thấy sân khi: sân hoạt động, cơ sở không bị khoá / tạm ngừng, chủ sân đã được duyệt và không bị khoá
const DK_CONG_KHAI = `s.trang_thai = 'hoat_dong' and c.trang_thai = 'da_duyet' and not c.tam_ngung
  and not ct.bi_khoa and ct.trang_thai_chu = 'da_duyet'`;
// Vai trò
const KHACH = 'khach_hang';
const CHU_SAN = ['quan_ly', 'nhan_vien'];
const QUAN_TRI = 'quan_tri';
const TRANG_THAI_SAN = ['hoat_dong', 'bao_tri', SAN_NGUNG];
const MAT_KHAU_TOI_THIEU = 6;
const NGAY = /^\d{4}-\d{2}-\d{2}$/;
const GIO = /^(([01]\d|2[0-3]):[0-5]\d|24:00)$/;
const SDT = /^0\d{9}$/;
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const GIA_TOI_DA = 10_000_000;      // giá thuê tối đa 1 giờ
const DAT_TOI_THIEU_PHUT = 60;      // giống Constants.THOI_LUONG_TOI_THIEU_PHUT của app
const OTP_PHUT = 10;          // mã OTP hết hạn sau 10 phút
const OTP_SAI_TOI_DA = 5;     // sai 5 lần thì mã bị huỷ
const OTP_CACH_GIAY = 60;     // 60 giây mới được xin mã mới
const LICH_TOI_DA_NGAY = 366; // lịch cố định dài tối đa 1 năm
const DON_CON_HIEU_LUC = `('cho_xac_nhan', 'da_xac_nhan')`;
const DON_TINH_DOANH_THU = `('da_xac_nhan', 'hoan_thanh')`;

/** Định dạng thời điểm giống app: yyyy-MM-dd HH:mm:ss giờ Việt Nam. */
const NGAY_TAO = (bang) =>
  `to_char(${bang}.ngay_tao at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD HH24:MI:SS') as "ngayTao"`;

const COT_TAI_KHOAN = `t.id, t.ho_ten as "hoTen", t.sdt, t.email, t.vai_tro as "vaiTro", t.bi_khoa as "biKhoa",
  t.trang_thai_chu as "trangThaiChu", t.ly_do_chu as "lyDoChu", ${NGAY_TAO('t')}`;
const COT_SAN = `s.id, s.ten_san as "tenSan", s.loai_san as "loaiSan", s.danh_muc_id as "danhMucId",
  s.co_so_id as "coSoId", (select cs.ten from co_so cs where cs.id = s.co_so_id) as "tenCoSo",
  s.gia_thue as "giaThue",
  s.dia_chi as "diaChi", s.mo_ta as "moTa", s.trang_thai as "trangThai",
  s.gio_mo_cua as "gioMoCua", s.gio_dong_cua as "gioDongCua", s.gia_gio_vang as "giaGioVang",
  s.gio_vang_tu as "gioVangTu", s.gio_vang_den as "gioVangDen", s.vang_cuoi_tuan as "vangCuoiTuan",
  ${NGAY_TAO('s')}`;
const CHON_DON = `select d.id, d.san_id as "sanId", s.ten_san as "tenSan", s.loai_san as "loaiSan",
  d.ten_khach as "tenKhach", d.sdt_khach as "sdtKhach", d.ghi_chu as "ghiChu", d.ngay_dat as "ngayDat",
  d.gio_bat_dau as "gioBatDau", d.gio_ket_thuc as "gioKetThuc", d.don_gia as "donGia",
  d.tong_tien as "tongTien", d.da_thu as "daThu", d.trang_thai as "trangThai",
  d.lich_co_dinh_id as "lichCoDinhId", d.khach_id as "khachId", d.ly_do as "lyDo", ${NGAY_TAO('d')},
  ${tt.COT_TIEN_DON}
  from don_dat d join san s on s.id = d.san_id`;

// ===== Danh mục sân =====
const BIEU_TUONG = ['bong_da', 'cau_long', 'tennis', 'bong_ro', 'pickleball', 'khac'];
const MAU_DANH_MUC = ['xanh_chinh', 'xanh_duong', 'cam', 'hong', 'tim', 'mau_do', 'xanh_ngoc'];
const DANH_MUC_TEN_TOI_DA = 40;
const COT_DANH_MUC = `d.id, d.ten, d.bieu_tuong as "bieuTuong", d.mau, d.thu_tu as "thuTu"`;

/** cho_xac_nhan -> da_xac_nhan | da_huy | tu_choi ; da_xac_nhan -> hoan_thanh | da_huy */
const CHUYEN_HOP_LE = {
  cho_xac_nhan: ['da_xac_nhan', DON_HUY, DON_TU_CHOI],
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
    if (rows[0].biKhoa) return sai(res, 'tai_khoan_bi_khoa', 403);
    const { mat_khau, ...taiKhoan } = rows[0];
    res.json({ token: taoToken(taiKhoan.id), taiKhoan });
  }));

  /** Vị trí (vĩ độ, kinh độ): null = không gửi, false = thiếu một nửa / sai. */
  function docViTri(viDo, kinhDo) {
    const coVi = viDo !== undefined && viDo !== null && viDo !== '';
    const coKinh = kinhDo !== undefined && kinhDo !== null && kinhDo !== '';
    if (!coVi && !coKinh) return null;
    const v = Number(viDo);
    const k = Number(kinhDo);
    if (!coVi || !coKinh || !Number.isFinite(v) || !Number.isFinite(k)
      || v < -90 || v > 90 || k < -180 || k > 180) return false;
    return { viDo: v, kinhDo: k };
  }

  /** Cơ sở đầu tiên khi đăng ký chủ sân: null = không gửi, false = gửi thiếu / sai. */
  function docCoSoDau(body) {
    const ten = chuoi(body.tenCoSo);
    const diaChi = chuoi(body.diaChiCoSo);
    if (!ten && !diaChi) return null;
    if (!ten || ten.length > 80 || !diaChi) return false;
    return { ten, diaChi };
  }

  app.post('/auth/dang-ky', bat(async (req, res) => {
    const hoTen = chuoi(req.body.hoTen);
    const sdt = chuoi(req.body.sdt);
    const email = chuoi(req.body.email);
    const matKhau = String(req.body.matKhau || '');
    // Khách hàng (mặc định) hoặc chủ sân: tài khoản chủ sân chờ Super Admin duyệt.
    // Có thể gửi kèm cơ sở đầu tiên (tenCoSo + diaChiCoSo), không bắt buộc – thêm cơ sở sau cũng được.
    const laChuSan = chuoi(req.body.loaiTaiKhoan) === 'chu_san';
    const coSo = laChuSan ? docCoSoDau(req.body) : null;
    if (!hoTen || !sdt || !email) return sai(res, 'thieu_thong_tin');
    if (!SDT.test(sdt)) return sai(res, 'sdt_khong_hop_le');
    if (!EMAIL.test(email)) return sai(res, 'email_khong_hop_le');
    if (coSo === false) return sai(res, 'thieu_thong_tin_co_so');
    if (matKhau.length < MAT_KHAU_TOI_THIEU) return sai(res, 'mat_khau_qua_ngan');

    const trung = await pool.query(
      `select sdt = $1 as "trungSdt" from tai_khoan where sdt = $1 or lower(email) = lower($2)
       order by (sdt = $1) desc limit 1`, [sdt, email]);
    if (trung.rows.length) return sai(res, trung.rows[0].trungSdt ? 'trung_sdt' : 'trung_email', 409);

    const bam = await bcrypt.hash(matKhau, 10);
    try {
      const taiKhoan = await giaoDich(async (c) => {
        const { rows } = await c.query(
          `insert into tai_khoan as t (ho_ten, sdt, email, mat_khau, vai_tro, trang_thai_chu)
           values ($1, $2, $3, $4, $5, $6) returning ${COT_TAI_KHOAN}`,
          [hoTen, sdt, email, bam, laChuSan ? 'quan_ly' : KHACH, laChuSan ? 'cho_duyet' : null]);
        if (coSo) {
          await c.query('insert into co_so (chu_id, ten, dia_chi, sdt) values ($1, $2, $3, $4)',
            [rows[0].id, coSo.ten, coSo.diaChi, sdt]);
        }
        return rows[0];
      });
      res.status(201).json({ token: taoToken(taiKhoan.id), taiKhoan });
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

  // SePay báo tiền vào tài khoản chủ sân (xác thực bằng khoá API riêng của chủ sân, không cần đăng nhập)
  tt.ganWebhook(app, { pool, giaoDich, bat });

  // Mọi đường dẫn bên dưới cần đăng nhập
  app.use(canDangNhap);

  // Mỗi yêu cầu: đọc vai trò + trạng thái khoá từ CSDL (khoá có hiệu lực ngay, không chờ token hết hạn)
  app.use(bat(async (req, res, next) => {
    const { rows } = await pool.query('select vai_tro, bi_khoa from tai_khoan where id = $1', [req.taiKhoanId]);
    if (!rows.length) return sai(res, 'phien_het_han', 401);
    if (rows[0].bi_khoa) return sai(res, 'tai_khoan_bi_khoa', 403);
    req.vaiTro = rows[0].vai_tro;
    next();
  }));

  /** Chỉ cho các vai trò này; vai trò khác nhận 403 "khong_co_quyen" (kiểm tra ở backend, không tin app). */
  const chiCho = (...vaiTro) => (req, res, next) => (vaiTro.flat().includes(req.vaiTro)
    ? next() : sai(res, 'khong_co_quyen', 403));
  app.use(['/san', '/don', '/lich-co-dinh', '/lich-tong', '/khach', '/thong-ke', '/co-so'], chiCho(CHU_SAN));
  app.use(['/nhan-tien', '/vi'], chiCho(CHU_SAN, KHACH));
  app.use('/kh', chiCho(KHACH));
  app.use('/qt', chiCho(QUAN_TRI));

  app.get('/toi', bat(async (req, res) => {
    const { rows } = await pool.query(`select ${COT_TAI_KHOAN} from tai_khoan t where t.id = $1`, [req.taiKhoanId]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  app.put('/toi', bat(async (req, res) => {
    const hoTen = chuoi(req.body.hoTen);
    const email = chuoi(req.body.email);
    if (!hoTen || !email) return sai(res, 'thieu_thong_tin');
    if (!EMAIL.test(email)) return sai(res, 'email_khong_hop_le');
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

  /**
   * Danh mục môn thể thao (chung cả hệ thống) – mọi vai trò đều đọc được.
   * soSan: chủ sân = sân của mình; khách = sân đang mở cho khách; Super Admin = mọi sân còn quản lý.
   */
  app.get('/danh-muc', bat(async (req, res) => {
    let dem;
    if (CHU_SAN.includes(req.vaiTro)) {
      dem = `select count(*)::int from san s where s.danh_muc_id = d.id and s.trang_thai <> '${SAN_NGUNG}'
             and s.tai_khoan_id = $1`;
    } else if (req.vaiTro === KHACH) {
      dem = `select count(*)::int from ${TU_SAN_CONG_KHAI} where ${DK_CONG_KHAI} and s.danh_muc_id = d.id
             and $1::bigint is not null`;
    } else {
      dem = `select count(*)::int from san s where s.danh_muc_id = d.id and s.trang_thai <> '${SAN_NGUNG}'
             and $1::bigint is not null`;
    }
    const { rows } = await pool.query(
      `select ${COT_DANH_MUC}, (${dem}) as "soSan" from danh_muc_san d order by d.thu_tu, d.id`, [req.taiKhoanId]);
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

  const demSanDanhMuc = async (c, id) => (await c.query(
    `select count(*)::int as n from san where danh_muc_id = $1 and trang_thai <> '${SAN_NGUNG}'`, [id])).rows[0].n;

  // Thêm / sửa / xoá danh mục: chỉ Super Admin
  app.post('/danh-muc', chiCho(QUAN_TRI), bat(async (req, res) => {
    const d = docDanhMuc(req.body);
    if (!d) return sai(res, 'du_lieu_khong_hop_le');
    try {
      const { rows } = await pool.query(
        `insert into danh_muc_san as d (ten, bieu_tuong, mau, thu_tu)
         select $1, $2, $3, coalesce(max(thu_tu), 0) + 1 from danh_muc_san
         returning ${COT_DANH_MUC}, 0 as "soSan"`, [d.ten, d.bieuTuong, d.mau]);
      res.status(201).json(rows[0]);
    } catch (e) {
      if (e.code === '23505') return sai(res, 'trung_danh_muc', 409);
      throw e;
    }
  }));

  /** Sửa danh mục; đổi tên thì tên loại của mọi sân trong danh mục đổi theo. */
  app.put('/danh-muc/:id', chiCho(QUAN_TRI), bat(async (req, res) => {
    const d = docDanhMuc(req.body);
    if (!d) return sai(res, 'du_lieu_khong_hop_le');
    try {
      const kq = await giaoDich(async (c) => {
        const { rows } = await c.query(
          `update danh_muc_san d set ten = $2, bieu_tuong = $3, mau = $4 where d.id = $1 returning ${COT_DANH_MUC}`,
          [req.params.id, d.ten, d.bieuTuong, d.mau]);
        if (!rows.length) return null;
        await c.query('update san set loai_san = $2 where danh_muc_id = $1', [req.params.id, d.ten]);
        return { ...rows[0], soSan: await demSanDanhMuc(c, req.params.id) };
      });
      if (!kq) return sai(res, 'khong_tim_thay', 404);
      res.json(kq);
    } catch (e) {
      if (e.code === '23505') return sai(res, 'trung_danh_muc', 409);
      throw e;
    }
  }));

  /** Chỉ xoá được danh mục không còn sân nào đang dùng (sân ngừng hoạt động thì bỏ liên kết). */
  app.delete('/danh-muc/:id', chiCho(QUAN_TRI), bat(async (req, res) => {
    const kq = await giaoDich(async (c) => {
      const d = await c.query('select id from danh_muc_san where id = $1 for update', [req.params.id]);
      if (!d.rows.length) return { loi: 'khong_tim_thay', status: 404 };
      const n = await demSanDanhMuc(c, req.params.id);
      if (n > 0) return { loi: 'danh_muc_dang_dung', status: 409, soSan: n };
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
      coSoId: co(body.coSoId) ? Number(body.coSoId) : null,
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
      || s.giaThue > GIA_TOI_DA || (s.giaGioVang !== null && s.giaGioVang > GIA_TOI_DA)
      || !TRANG_THAI_SAN.includes(s.trangThai)
      || ![s.gioMoCua, s.gioDongCua, s.gioVangTu, s.gioVangDen].every((g) => GIO.test(g))
      || s.gioDongCua <= s.gioMoCua || s.gioVangDen <= s.gioVangTu
      || (s.giaGioVang !== null && (!Number.isInteger(s.giaGioVang) || s.giaGioVang < 0))) return null;
    return s;
  }

  /**
   * Gắn danh mục (chung) + cơ sở (của chủ sân) cho sân.
   * Danh mục: theo danhMucId, hoặc theo tên loaiSan (app cũ). Cơ sở: theo coSoId, không có thì cơ sở đầu tiên.
   * @return mã lỗi, hoặc null nếu hợp lệ
   */
  async function ganDanhMucVaCoSo(c, taiKhoanId, s) {
    const dm = s.danhMucId
      ? await c.query('select id, ten from danh_muc_san where id = $1', [s.danhMucId])
      : await c.query('select id, ten from danh_muc_san where lower(btrim(ten)) = lower(btrim($1))', [s.loaiSan]);
    if (!dm.rows.length) return 'danh_muc_khong_hop_le';
    s.danhMucId = Number(dm.rows[0].id);
    s.loaiSan = dm.rows[0].ten;
    const cs = s.coSoId
      ? await c.query('select id from co_so where id = $1 and chu_id = $2', [s.coSoId, taiKhoanId])
      : await c.query('select id from co_so where chu_id = $1 order by id limit 1', [taiKhoanId]);
    if (!cs.rows.length) return s.coSoId ? 'co_so_khong_hop_le' : 'chua_co_co_so';
    s.coSoId = Number(cs.rows[0].id);
    return null;
  }

  const thamSoSan = (s) => [s.tenSan, s.loaiSan, s.danhMucId, s.coSoId, s.giaThue, s.diaChi, s.moTa, s.trangThai,
    s.gioMoCua, s.gioDongCua, s.giaGioVang, s.gioVangTu, s.gioVangDen, s.vangCuoiTuan];

  app.post('/san', bat(async (req, res) => {
    const s = docSan(req.body);
    if (!s) return sai(res, 'du_lieu_khong_hop_le');
    const kq = await giaoDich(async (c) => {
      const loi = await ganDanhMucVaCoSo(c, req.taiKhoanId, s);
      if (loi) return { loi };
      const { rows } = await c.query(
        `insert into san as s (tai_khoan_id, ten_san, loai_san, danh_muc_id, co_so_id, gia_thue, dia_chi, mo_ta,
           trang_thai, gio_mo_cua, gio_dong_cua, gia_gio_vang, gio_vang_tu, gio_vang_den, vang_cuoi_tuan)
         values ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15) returning ${COT_SAN}`,
        [req.taiKhoanId, ...thamSoSan(s)]);
      return { san: rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi);
    res.status(201).json(kq.san);
  }));

  app.put('/san/:id', bat(async (req, res) => {
    const s = docSan(req.body);
    if (!s) return sai(res, 'du_lieu_khong_hop_le');
    const kq = await giaoDich(async (c) => {
      const loi = await ganDanhMucVaCoSo(c, req.taiKhoanId, s);
      if (loi) return { loi };
      const { rows } = await c.query(
        `update san s set ten_san = $3, loai_san = $4, danh_muc_id = $5, co_so_id = $6, gia_thue = $7, dia_chi = $8,
           mo_ta = $9, trang_thai = $10, gio_mo_cua = $11, gio_dong_cua = $12, gia_gio_vang = $13, gio_vang_tu = $14,
           gio_vang_den = $15, vang_cuoi_tuan = $16
         where s.id = $1 and s.tai_khoan_id = $2 returning ${COT_SAN}`,
        [req.params.id, req.taiKhoanId, ...thamSoSan(s)]);
      return { san: rows[0] || null };
    });
    if (kq.loi) return sai(res, kq.loi);
    if (!kq.san) return sai(res, 'khong_tim_thay', 404);
    res.json(kq.san);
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
       where d.san_id = $1 and s.tai_khoan_id = $2 and d.ngay_dat = $3 and d.trang_thai not in ${DON_KHONG_GIU_CHO}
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
      `select 1 from don_dat where san_id = $1 and ngay_dat = $2 and trang_thai not in ${DON_KHONG_GIU_CHO}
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
      || !GIO.test(don.gioBatDau) || !GIO.test(don.gioKetThuc)
      || phut(don.gioKetThuc) - phut(don.gioBatDau) < DAT_TOI_THIEU_PHUT) return null;
    return don;
  }

  /**
   * Tạo đơn. Chủ sân tự tạo nên mặc định "đã xác nhận"; giuCho = true -> "chờ xác nhận" (giữ chỗ, chưa cọc).
   * daThu: số tiền khách đã đưa (cọc). Tổng tiền do máy chủ tính theo giá sân (có giờ vàng).
   */
  app.post('/don', bat(async (req, res) => {
    await tt.donDepHetHan(pool);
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
        `select d.*, ${vi.DA_QUA_GIO} as da_qua_gio from don_dat d join san s on s.id = d.san_id
         where d.id = $1 and s.tai_khoan_id = $2 for update of d`, [req.params.id, req.taiKhoanId]);
      if (!cu.rows.length) return { loi: 'khong_tim_thay', status: 404 };
      if (!['cho_xac_nhan', 'da_xac_nhan'].includes(cu.rows[0].trang_thai)) return { loi: 'khong_the_sua', status: 409 };
      // Đơn có tiền khách chuyển qua app: qua giờ chơi thì tiền vào ví, nên không dời đơn đã chơi
      // và không dời đơn về quá khứ (tiền sẽ thành khả dụng ngay khi khách chưa chơi)
      const x = cu.rows[0];
      const doiLich = Number(x.san_id) !== don.sanId || x.ngay_dat !== don.ngayDat
        || x.gio_bat_dau !== don.gioBatDau || x.gio_ket_thuc !== don.gioKetThuc;
      const quaApp = await tt.tienQuaApp(c, x);
      if (doiLich && quaApp > 0) {
        if (x.da_qua_gio) return { loi: 'da_qua_gio_choi_co_tien', status: 409 };
        const hn = homNay();
        if (don.ngayDat < hn || (don.ngayDat === hn && don.gioBatDau <= gioBayGio())) return { loi: 'gio_da_qua', status: 400 };
      }
      const san = await khoaSan(c, don.sanId, req.taiKhoanId);
      if (!san) return { loi: 'khong_tim_thay', status: 404 };
      if (!trongGioMoCua(san, don.gioBatDau, don.gioKetThuc)) return { loi: 'ngoai_gio_mo_cua', status: 400 };
      // Tiền đơn đã chơi đã vào ví chủ sân (có thể đã rút): không sửa để tổng tiền thấp hơn số khách đã chuyển
      if (x.da_qua_gio && tinhTien(san, don.ngayDat, don.gioBatDau, don.gioKetThuc) < quaApp) {
        return { loi: 'da_qua_gio_choi_co_tien', status: 409 };
      }
      if (await trungLich(c, don.sanId, don.ngayDat, don.gioBatDau, don.gioKetThuc, cu.rows[0].id)) {
        return { loi: 'trung_lich', status: 409 };
      }
      await c.query(
        `update don_dat set san_id = $2, ten_khach = $3, sdt_khach = $4, ghi_chu = $5, ngay_dat = $6,
           gio_bat_dau = $7, gio_ket_thuc = $8, don_gia = $9, tong_tien = $10 where id = $1`,
        [cu.rows[0].id, don.sanId, don.tenKhach, don.sdtKhach, don.ghiChu, don.ngayDat, don.gioBatDau,
          don.gioKetThuc, san.gia_thue, tinhTien(san, don.ngayDat, don.gioBatDau, don.gioKetThuc)]);
      await tt.khiDoiTongTien(c, cu.rows[0].id);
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
      dk = `d.ngay_dat = $2 and d.trang_thai not in ${DON_KHONG_GIU_CHO}`;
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
        `select d.* from don_dat d join san s on s.id = d.san_id
         where d.id = $1 and s.tai_khoan_id = $2 for update of d`, [req.params.id, req.taiKhoanId]);
      if (!rows.length) return { loi: 'khong_tim_thay', status: 404 };
      const d = rows[0];
      let trangThai = d.trang_thai;
      if (coTrangThai) {
        const moi = chuoi(req.body.trangThai);
        if (!(CHUYEN_HOP_LE[d.trang_thai] || []).includes(moi)) return { loi: 'khong_the_chuyen', status: 409 };
        // Đơn đã qua giờ chơi có tiền khách chuyển qua app: tiền đã vào ví chủ sân, không huỷ được nữa
        if ([DON_HUY, DON_TU_CHOI].includes(moi)) {
          const { rows: x } = await c.query(
            `select 1 from don_dat d ${vi.TIEN_DON} where d.id = $1 and o.online > 0 and ${vi.DA_QUA_GIO}`, [d.id]);
          if (x.length) return { loi: 'da_qua_gio_choi_co_tien', status: 409 };
        }
        trangThai = moi;
      }
      let daThu = d.da_thu;
      if (coTien) {
        if ([DON_HUY, DON_TU_CHOI].includes(d.trang_thai)) return { loi: 'khong_the_sua', status: 409 };
        daThu = Number(req.body.daThu);
        if (!Number.isInteger(daThu) || daThu < 0 || daThu > d.tong_tien) return { loi: 'tien_thu_khong_hop_le', status: 400 };
        // Tiền khách đã chuyển qua app là tiền thật Admin đang giữ: không ghi thấp hơn được
        if (daThu < await tt.tienQuaApp(c, d)) return { loi: 'thap_hon_tien_qua_app', status: 400 };
      }
      const lyDo = coTrangThai && chuoi(req.body.lyDo) ? chuoi(req.body.lyDo).slice(0, 200) : null;
      await c.query('update don_dat set trang_thai = $2, da_thu = $3, ly_do = coalesce($4, ly_do) where id = $1',
        [d.id, trangThai, daThu, lyDo]);
      // Chủ sân từ chối / huỷ đơn khách đặt qua app: hoàn toàn bộ tiền khách đã chuyển
      if (trangThai !== d.trang_thai && [DON_HUY, DON_TU_CHOI].includes(trangThai) && d.khach_id) {
        await tt.khiDongDon(c, { ...d, da_thu: daThu }, true);
      }
      const moi = await c.query(`${CHON_DON} where d.id = $1`, [d.id]);
      return { don: moi.rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.json(kq.don);
  }));

  // ======================= NHẬN TIỀN (chủ sân) =======================
  // Tiền khách chuyển vào tài khoản hệ thống (Admin) rồi vào ví chủ sân (vi.js). Tiền hoàn vào ví khách ngay khi đơn bị huỷ.

  /** Địa chỉ webhook SePay của hệ thống (đằng sau proxy của Render: dùng x-forwarded-proto). */
  const urlWebhook = (req) => `${process.env.PUBLIC_URL
    || `${(req.get('x-forwarded-proto') || req.protocol).split(',')[0]}://${req.get('host')}`}/sepay/webhook`;

  const COT_NHAN_TIEN = `ngan_hang as "nganHang", so_tai_khoan as "soTaiKhoan", chu_tai_khoan as "chuTaiKhoan"`;

  /** Tài khoản ngân hàng nhận tiền rút từ ví (chủ sân và khách). */
  app.get('/nhan-tien', bat(async (req, res) => {
    const { rows } = await pool.query(`select ${COT_NHAN_TIEN} from tai_khoan where id = $1`, [req.taiKhoanId]);
    res.json(rows[0]);
  }));

  /** Lưu tài khoản nhận tiền rút. Bỏ trống cả 3 = xoá. */
  app.put('/nhan-tien', bat(async (req, res) => {
    const tk = vi.docTaiKhoanNganHang(req.body, chuoi);
    if (!tk) return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `update tai_khoan set ngan_hang = $2, so_tai_khoan = $3, chu_tai_khoan = $4 where id = $1 returning ${COT_NHAN_TIEN}`,
      [req.taiKhoanId, ...(tk.xoa ? [null, null, null] : [tk.nganHang, tk.soTaiKhoan, tk.chuTaiKhoan])]);
    res.json(rows[0]);
  }));

  // Ví chủ sân, ví khách + tài chính Super Admin (rút tiền, đối soát, tài khoản hệ thống)
  vi.ganVi(app, { pool, giaoDich, bat, sai, chuoi, urlWebhook });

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
         (select count(*)::int from don_dat d where d.lich_co_dinh_id = l.id
            and (d.ngay_dat > $3 or (d.ngay_dat = $3 and d.gio_bat_dau > $4)) and d.trang_thai in ${DON_CON_HIEU_LUC}) as "soBuoiSapToi",
         (select count(*)::int from don_dat d where d.lich_co_dinh_id = l.id) as "tongBuoi"
       from lich_co_dinh l join san s on s.id = l.san_id where l.id = $1 and s.tai_khoan_id = $2`,
      [req.params.id, req.taiKhoanId, homNay(), gioBayGio()]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  /** Dừng lịch cố định: huỷ mọi buổi chưa tới giờ chơi còn hiệu lực (buổi đã qua / đang chơi giữ nguyên). */
  app.delete('/lich-co-dinh/:id', bat(async (req, res) => {
    const coLich = await pool.query(
      'select 1 from lich_co_dinh l join san s on s.id = l.san_id where l.id = $1 and s.tai_khoan_id = $2',
      [req.params.id, req.taiKhoanId]);
    if (!coLich.rows.length) return sai(res, 'khong_tim_thay', 404);
    const kq = await pool.query(
      `update don_dat set trang_thai = '${DON_HUY}' where lich_co_dinh_id = $1
       and (ngay_dat > $2 or (ngay_dat = $2 and gio_bat_dau > $3))
       and trang_thai in ${DON_CON_HIEU_LUC}`, [req.params.id, homNay(), gioBayGio()]);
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
      `${CHON_DON} where s.tai_khoan_id = $1 and d.ngay_dat = $2 and d.trang_thai not in ${DON_KHONG_GIU_CHO}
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
         (count(*) filter (where d.trang_thai in ${DON_KHONG_GIU_CHO}))::int as "soDonHuy",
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
       where s.tai_khoan_id = $1 and d.ngay_dat between $2 and $3 and d.trang_thai not in ${DON_KHONG_GIU_CHO}
       group by s.id order by 5 desc`, args);

    const tk = { tongDon: 0, soChoXacNhan: 0, soDaXacNhan: 0, soHoanThanh: 0, soDaHuy: 0, doanhThu: 0, daThu: 0 };
    const truong = { cho_xac_nhan: 'soChoXacNhan', da_xac_nhan: 'soDaXacNhan', hoan_thanh: 'soHoanThanh',
      da_huy: 'soDaHuy', tu_choi: 'soDaHuy' }; // đơn bị từ chối gộp vào ô "Đã huỷ"
    for (const r of theoTrangThai.rows) {
      tk.tongDon += r.so;
      tk[truong[r.trang_thai]] += r.so;
      if (r.trang_thai === 'da_xac_nhan' || r.trang_thai === 'hoan_thanh') {
        tk.doanhThu += r.tien;
        tk.daThu += r.thu;
      }
    }
    res.json({ ...tk, conPhaiThu: tk.doanhThu - tk.daThu, theoSan: theoSan.rows });
  }));


  // ======================= CƠ SỞ (chủ sân) =======================

  const COT_CO_SO = `c.id, c.ten, c.dia_chi as "diaChi", c.sdt, c.mo_ta as "moTa", c.trang_thai as "trangThai",
    c.tam_ngung as "tamNgung", c.ly_do as "lyDo", c.vi_do as "viDo", c.kinh_do as "kinhDo",
    c.phan_tram_coc as "phanTramCoc", ${NGAY_TAO('c')},
    (select count(*)::int from san s where s.co_so_id = c.id and s.trang_thai <> '${SAN_NGUNG}') as "soSan",
    (select t.trang_thai_chu from tai_khoan t where t.id = c.chu_id) as "trangThaiChu",
    (select t.ly_do_chu from tai_khoan t where t.id = c.chu_id) as "lyDoChu"`;

  function docCoSo(body) {
    const c = { ten: chuoi(body.ten), diaChi: chuoi(body.diaChi), sdt: chuoi(body.sdt), moTa: chuoi(body.moTa) };
    if (!c.ten || c.ten.length > 80 || !c.diaChi || c.moTa.length > 500) return null;
    const vt = docViTri(body.viDo, body.kinhDo);
    if (vt === false) return null;
    c.viDo = vt ? vt.viDo : null;
    c.kinhDo = vt ? vt.kinhDo : null;
    // % cọc khi khách đặt qua app: 0..100, bỏ trống = 30
    c.phanTramCoc = co(body.phanTramCoc) ? Number(body.phanTramCoc) : 30;
    if (!Number.isInteger(c.phanTramCoc) || c.phanTramCoc < 0 || c.phanTramCoc > 100) return null;
    return c;
  }

  /** Cơ sở của chủ sân đang đăng nhập. */
  app.get('/co-so', bat(async (req, res) => {
    const { rows } = await pool.query(`select ${COT_CO_SO} from co_so c where c.chu_id = $1 order by c.id`,
      [req.taiKhoanId]);
    res.json(rows);
  }));

  /** Thêm cơ sở mới: hoạt động ngay (khách thấy khi tài khoản chủ sân đã được duyệt). */
  app.post('/co-so', bat(async (req, res) => {
    const c = docCoSo(req.body);
    if (!c) return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `insert into co_so as c (chu_id, ten, dia_chi, sdt, mo_ta, vi_do, kinh_do, phan_tram_coc)
       values ($1, $2, $3, $4, $5, $6, $7, $8) returning ${COT_CO_SO}`,
      [req.taiKhoanId, c.ten, c.diaChi, c.sdt, c.moTa, c.viDo, c.kinhDo, c.phanTramCoc]);
    res.status(201).json(rows[0]);
  }));

  /** Sửa thông tin cơ sở. */
  app.put('/co-so/:id', bat(async (req, res) => {
    const c = docCoSo(req.body);
    if (!c) return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `update co_so c set ten = $3, dia_chi = $4, sdt = $5, mo_ta = $6, vi_do = $7, kinh_do = $8, phan_tram_coc = $9
       where c.id = $1 and c.chu_id = $2 returning ${COT_CO_SO}`,
      [req.params.id, req.taiKhoanId, c.ten, c.diaChi, c.sdt, c.moTa, c.viDo, c.kinhDo, c.phanTramCoc]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  /** Tạm ngừng / mở lại nhận khách. */
  app.patch('/co-so/:id', bat(async (req, res) => {
    if (typeof req.body.tamNgung !== 'boolean') return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `update co_so c set tam_ngung = $3 where c.id = $1 and c.chu_id = $2 returning ${COT_CO_SO}`,
      [req.params.id, req.taiKhoanId, req.body.tamNgung]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  // ======================= KHÁCH HÀNG (/kh) =======================

  /**
   * Biểu thức SQL khoảng cách (km, công thức haversine) từ vị trí khách ?viDo=&kinhDo= tới cơ sở c.
   * Không gửi vị trí -> null; gửi sai -> false. Thêm 2 tham số vào args.
   */
  function khoangCach(query, args) {
    if (!co(query.viDo) && !co(query.kinhDo)) return null;
    const vt = docViTri(query.viDo, query.kinhDo);
    if (!vt) return false;
    args.push(vt.viDo, vt.kinhDo);
    const a = `$${args.length - 1}`;
    const b = `$${args.length}`;
    return `(case when c.vi_do is not null and c.kinh_do is not null then 6371 * 2 * asin(least(1, sqrt(power(sin(radians(c.vi_do - ${a}) / 2), 2)
      + cos(radians(${a})) * cos(radians(c.vi_do)) * power(sin(radians(c.kinh_do - ${b}) / 2), 2)))) end)`;
  }

  const COT_SAN_KH = `${COT_SAN}, c.dia_chi as "diaChiCoSo", c.sdt as "sdtCoSo",
    c.vi_do as "viDo", c.kinh_do as "kinhDo", c.phan_tram_coc as "phanTramCoc",
    (select ht.ngan_hang is not null and ht.so_tai_khoan is not null from cau_hinh_thanh_toan ht where ht.id = 1)
      as "nhanChuyenKhoan",
    dm.bieu_tuong as "bieuTuong", dm.mau as "mauDanhMuc"`;
  const TU_SAN_KH = `${TU_SAN_CONG_KHAI} left join danh_muc_san dm on dm.id = s.danh_muc_id`;

  /** Tìm sân trên mọi cơ sở: ?tuKhoa=&danhMucId=&coSoId=&giaTu=&giaDen= */
  app.get('/kh/san', bat(async (req, res) => {
    const where = [DK_CONG_KHAI];
    const args = [];
    const them = (dk, v) => { args.push(v); where.push(dk.replace('?', `$${args.length}`)); };
    if (co(req.query.tuKhoa)) {
      args.push(`%${String(req.query.tuKhoa).trim()}%`);
      const i = `$${args.length}`;
      where.push(`(s.ten_san ilike ${i} or s.dia_chi ilike ${i} or c.ten ilike ${i} or c.dia_chi ilike ${i})`);
    }
    if (co(req.query.danhMucId)) them('s.danh_muc_id = ?', Number(req.query.danhMucId));
    if (co(req.query.coSoId)) them('s.co_so_id = ?', Number(req.query.coSoId));
    if (co(req.query.giaTu)) them('s.gia_thue >= ?', Number(req.query.giaTu));
    if (co(req.query.giaDen)) them('s.gia_thue <= ?', Number(req.query.giaDen));
    if (args.some((a) => Number.isNaN(a))) return sai(res, 'du_lieu_khong_hop_le');
    const kc = khoangCach(req.query, args);
    if (kc === false) return sai(res, 'du_lieu_khong_hop_le');
    // Có vị trí khách: sân gần nhất lên đầu (cơ sở chưa ghim vị trí xếp cuối), không thì theo tên
    const { rows } = await pool.query(
      `select ${COT_SAN_KH}, ${kc || 'null::float'} as "khoangCach" from ${TU_SAN_KH} where ${where.join(' and ')}
       order by ${kc ? `${kc} nulls last, ` : ''}lower(c.ten), lower(s.ten_san)`,
      args);
    res.json(rows);
  }));

  app.get('/kh/san/:id', bat(async (req, res) => {
    const { rows } = await pool.query(
      `select ${COT_SAN_KH} from ${TU_SAN_KH} where ${DK_CONG_KHAI} and s.id = $1`, [req.params.id]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  /** Khung giờ đã có người giữ của 1 sân trong 1 ngày (không lộ thông tin khách khác). */
  app.get('/kh/san/:id/lich', bat(async (req, res) => {
    if (!ngayHopLe(req.query.ngay)) return sai(res, 'du_lieu_khong_hop_le');
    await tt.donDepHetHan(pool); // nhả các khung giờ giữ chỗ quá 15 phút chưa cọc
    const { rows } = await pool.query(
      `select d.gio_bat_dau as "gioBatDau", d.gio_ket_thuc as "gioKetThuc", (d.khach_id = $3) as "cuaToi"
       from don_dat d where d.san_id = $1 and d.ngay_dat = $2 and d.trang_thai not in ${DON_KHONG_GIU_CHO}
       order by d.gio_bat_dau`, [req.params.id, req.query.ngay, req.taiKhoanId]);
    res.json(rows);
  }));

  /** Các cơ sở đã duyệt, kèm số sân đang mở và giá thấp nhất. */
  app.get('/kh/co-so', bat(async (req, res) => {
    const args = [];
    const kc = khoangCach(req.query, args);
    if (kc === false) return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `select c.id, c.ten, c.dia_chi as "diaChi", c.sdt, c.mo_ta as "moTa", c.vi_do as "viDo", c.kinh_do as "kinhDo",
         ct.ho_ten as "tenChu", count(s.id)::int as "soSan", min(s.gia_thue) as "giaTu",
         ${kc || 'null::float'} as "khoangCach"
       from ${TU_SAN_CONG_KHAI} where ${DK_CONG_KHAI}
       group by c.id, ct.ho_ten order by ${kc ? `${kc} nulls last, ` : ''}lower(c.ten)`, args);
    res.json(rows);
  }));

  const CHON_DON_KH = `select d.id, d.san_id as "sanId", s.ten_san as "tenSan", s.loai_san as "loaiSan",
    c.id as "coSoId", c.ten as "tenCoSo", c.dia_chi as "diaChiCoSo", c.sdt as "sdtCoSo",
    d.ten_khach as "tenKhach", d.sdt_khach as "sdtKhach", d.ghi_chu as "ghiChu", d.ngay_dat as "ngayDat",
    d.gio_bat_dau as "gioBatDau", d.gio_ket_thuc as "gioKetThuc", d.don_gia as "donGia",
    d.tong_tien as "tongTien", d.da_thu as "daThu", d.trang_thai as "trangThai", d.ly_do as "lyDo", ${NGAY_TAO('d')},
    ${tt.COT_TIEN_DON},
    ht.ngan_hang as "nganHang", ht.so_tai_khoan as "soTaiKhoan", ht.chu_tai_khoan as "chuTaiKhoan"
    from don_dat d join san s on s.id = d.san_id left join co_so c on c.id = s.co_so_id
    left join cau_hinh_thanh_toan ht on ht.id = 1`;

  /** Giờ hiện tại (Việt Nam) dạng HH:mm. */
  const gioBayGio = () => new Date(Date.now() + 7 * 3600e3).toISOString().slice(11, 16);

  /** Khách tự đặt sân: đơn "chờ xác nhận", gửi tới chủ cơ sở. */
  app.post('/kh/don', bat(async (req, res) => {
    const sanId = Number(req.body.sanId);
    const ngay = chuoi(req.body.ngayDat);
    const bd = chuoi(req.body.gioBatDau);
    const kt = chuoi(req.body.gioKetThuc);
    const ghiChu = chuoi(req.body.ghiChu).slice(0, 200);
    if (!Number.isInteger(sanId) || !ngayHopLe(ngay) || !GIO.test(bd) || !GIO.test(kt) || kt <= bd) {
      return sai(res, 'du_lieu_khong_hop_le');
    }
    if (phut(kt) - phut(bd) < DAT_TOI_THIEU_PHUT) return sai(res, 'thoi_luong_qua_ngan');
    const homNayVN = homNay();
    if (ngay < homNayVN || (ngay === homNayVN && bd <= gioBayGio())) return sai(res, 'gio_da_qua');
    // traToanBo: khách chọn chuyển khoản toàn bộ thay vì chỉ cọc
    const traToanBo = req.body.traToanBo === true;
    await tt.donDepHetHan(pool);
    const kq = await giaoDich(async (c) => {
      const { rows: ds } = await c.query(
        `select s.*, c.phan_tram_coc,
           (select ht.ngan_hang is not null and ht.so_tai_khoan is not null from cau_hinh_thanh_toan ht where ht.id = 1)
             as nhan_ck
         from ${TU_SAN_CONG_KHAI} where ${DK_CONG_KHAI} and s.id = $1 for update of s`, [sanId]);
      const san = ds[0];
      if (!san) return { loi: 'san_khong_nhan_dat', status: 409 };
      if (!trongGioMoCua(san, bd, kt)) return { loi: 'ngoai_gio_mo_cua', status: 400 };
      if (await trungLich(c, sanId, ngay, bd, kt)) return { loi: 'trung_lich', status: 409 };
      const toi = (await c.query('select ho_ten, sdt from tai_khoan where id = $1', [req.taiKhoanId])).rows[0];
      const tong = tinhTien(san, ngay, bd, kt);
      // Hệ thống đã có tài khoản nhận tiền: thu cọc theo % của cơ sở (giữ chỗ 15 phút); chưa có: trả tại sân
      const tienCoc = san.nhan_ck ? tt.tinhCoc(tong, san.phan_tram_coc) : 0;
      const { rows } = await c.query(
        `insert into don_dat (san_id, khach_id, ten_khach, sdt_khach, ghi_chu, ngay_dat, gio_bat_dau, gio_ket_thuc,
           don_gia, tong_tien, tien_coc, trang_thai)
         values ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, 'cho_xac_nhan') returning id`,
        [sanId, req.taiKhoanId, toi.ho_ten, toi.sdt, ghiChu, ngay, bd, kt, san.gia_thue, tong, tienCoc]);
      if (san.nhan_ck && tong > 0 && (traToanBo || tienCoc > 0)) {
        await tt.taoThanhToan(c, rows[0].id, traToanBo ? 'toan_bo' : 'coc', traToanBo ? tong : tienCoc, true);
      }
      return { don: (await c.query(`${CHON_DON_KH} where d.id = $1`, [rows[0].id])).rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.status(201).json(kq.don);
  }));

  /** Đơn của tôi: ?trangThai= ; mới nhất trước. */
  app.get('/kh/don', bat(async (req, res) => {
    const args = [req.taiKhoanId];
    let dk = 'd.khach_id = $1';
    if (co(req.query.trangThai)) {
      args.push(req.query.trangThai);
      dk += ` and d.trang_thai = $2`;
    }
    const { rows } = await pool.query(
      `${CHON_DON_KH} where ${dk} order by d.ngay_dat desc, d.gio_bat_dau desc, d.id desc`, args);
    res.json(rows);
  }));

  app.get('/kh/don/:id', bat(async (req, res) => {
    const { rows } = await pool.query(`${CHON_DON_KH} where d.id = $1 and d.khach_id = $2`,
      [req.params.id, req.taiKhoanId]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  /** Khách huỷ đơn: chỉ khi đơn còn hiệu lực và chưa tới giờ chơi. */
  app.post('/kh/don/:id/huy', bat(async (req, res) => {
    const kq = await giaoDich(async (c) => {
      const { rows } = await c.query(
        'select * from don_dat where id = $1 and khach_id = $2 for update',
        [req.params.id, req.taiKhoanId]);
      const d = rows[0];
      if (!d) return { loi: 'khong_tim_thay', status: 404 };
      if (!['cho_xac_nhan', 'da_xac_nhan'].includes(d.trang_thai)) return { loi: 'khong_the_huy', status: 409 };
      const hn = homNay();
      if (d.ngay_dat < hn || (d.ngay_dat === hn && d.gio_bat_dau <= gioBayGio())) {
        return { loi: 'qua_han_huy', status: 409 };
      }
      const lyDo = chuoi(req.body.lyDo).slice(0, 200) || 'Khách huỷ';
      await c.query(`update don_dat set trang_thai = '${DON_HUY}', ly_do = $2 where id = $1`, [d.id, lyDo]);
      // Huỷ trước giờ chơi từ 24 giờ: hoàn hết tiền đã chuyển; sát giờ hơn: mất phần cọc
      await tt.khiDongDon(c, d, tt.conDuHanHoan(d.ngay_dat, d.gio_bat_dau));
      return { don: (await c.query(`${CHON_DON_KH} where d.id = $1`, [d.id])).rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.json(kq.don);
  }));

  /**
   * Khách tạo lần chuyển khoản cho đơn: loai = coc (đơn đang chờ, chưa cọc) | con_lai (phần còn lại sau cọc).
   * Trả về đơn (kèm danh sách thanh toán + tài khoản nhận tiền để app hiện QR).
   */
  app.post('/kh/don/:id/thanh-toan', bat(async (req, res) => {
    const loai = chuoi(req.body.loai);
    if (!['coc', 'con_lai', 'toan_bo'].includes(loai)) return sai(res, 'du_lieu_khong_hop_le');
    await tt.donDepHetHan(pool);
    const kq = await giaoDich(async (c) => {
      const d = (await c.query(
        `select d.*, (ht.ngan_hang is not null and ht.so_tai_khoan is not null) as nhan_ck
         from don_dat d left join cau_hinh_thanh_toan ht on ht.id = 1
         where d.id = $1 and d.khach_id = $2 for update of d`, [req.params.id, req.taiKhoanId])).rows[0];
      if (!d) return { loi: 'khong_tim_thay', status: 404 };
      if (!d.nhan_ck) return { loi: 'chu_san_chua_nhan_chuyen_khoan', status: 409 };
      if (!['cho_xac_nhan', 'da_xac_nhan'].includes(d.trang_thai)) return { loi: 'khong_the_thanh_toan', status: 409 };
      const con = d.tong_tien - d.da_thu;
      if (con <= 0) return { loi: 'da_thanh_toan_du', status: 409 };
      let soTien;
      if (loai === 'coc') {
        if (d.da_thu >= d.tien_coc || d.tien_coc <= 0) return { loi: 'khong_can_coc', status: 409 };
        soTien = d.tien_coc - d.da_thu;
      } else {
        soTien = con;
      }
      // Cọc / trả toàn bộ cho đơn chưa xác nhận: giữ chỗ 15 phút; phần còn lại: không giới hạn
      await tt.taoThanhToan(c, d.id, loai, soTien, d.trang_thai === 'cho_xac_nhan' && d.da_thu === 0);
      return { don: (await c.query(`${CHON_DON_KH} where d.id = $1`, [d.id])).rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.json(kq.don);
  }));

  // ======================= SUPER ADMIN (/qt) =======================

  /**
   * Tổng quan Super Admin: việc cần xử lý, số liệu tháng này so với tháng trước, biểu đồ 14 ngày,
   * tiền thu hộ (đang giữ cho chủ sân, đã chi trả), trạng thái đơn tháng này và top cơ sở.
   * Ngày tính theo giờ Việt Nam; "đơn trong tháng" = đơn tạo trong tháng.
   */
  app.get('/qt/tong-quan', bat(async (req, res) => {
    const VN = `(now() at time zone 'Asia/Ho_Chi_Minh')`;
    const NGAY_TAO = `(d.ngay_tao at time zone 'Asia/Ho_Chi_Minh')`;
    const DAU_THANG = `date_trunc('month', ${VN})`;
    const HOP_LE = `d.trang_thai in ${DON_TINH_DOANH_THU}`;
    // Tổng tiền rút theo trạng thái, tách ví khách và ví chủ sân
    const tongRut = (ttRut, khach) => `(select coalesce(sum(r.so_tien), 0)::bigint from yeu_cau_rut r
      join tai_khoan k on k.id = r.chu_id where r.trang_thai = '${ttRut}' and k.vai_tro ${khach ? '=' : '<>'} '${KHACH}')`;
    const [so, chuoi, trangThai, top, tien] = await Promise.all([
      pool.query(
        `select
           (select count(*)::int from tai_khoan where vai_tro = '${KHACH}') as "soKhach",
           (select count(*)::int from tai_khoan where vai_tro = '${KHACH}'
              and ngay_tao >= now() - interval '7 days') as "khachMoi7Ngay",
           (select count(*)::int from tai_khoan where vai_tro in ('quan_ly', 'nhan_vien')) as "soChuSan",
           (select count(*)::int from tai_khoan where bi_khoa) as "soBiKhoa",
           (select count(*)::int from co_so) as "soCoSo",
           (select count(*)::int from tai_khoan where vai_tro in ('quan_ly', 'nhan_vien') and trang_thai_chu = 'cho_duyet') as "soChoDuyet",
           (select count(*)::int from tai_khoan where vai_tro in ('quan_ly', 'nhan_vien') and trang_thai_chu = 'da_duyet') as "soChuSanDaDuyet",
           (select count(*)::int from co_so where trang_thai = 'bi_khoa') as "soCoSoBiKhoa",
           (select count(*)::int from san where trang_thai <> '${SAN_NGUNG}') as "soSan",
           (select count(*)::int from don_dat) as "soDon",
           (select count(*)::int from don_dat where khach_id is not null) as "soDonQuaApp",
           (select coalesce(sum(tong_tien), 0) from don_dat d where ${HOP_LE}) as "doanhThu",
           (select count(*)::int from don_dat d where ${NGAY_TAO} >= ${DAU_THANG}) as "donThang",
           (select count(*)::int from don_dat d where ${NGAY_TAO} >= ${DAU_THANG} - interval '1 month'
              and ${NGAY_TAO} < ${DAU_THANG}) as "donThangTruoc",
           (select coalesce(sum(tong_tien), 0) from don_dat d where ${HOP_LE} and ${NGAY_TAO} >= ${DAU_THANG}) as "doanhThuThang",
           (select coalesce(sum(tong_tien), 0) from don_dat d where ${HOP_LE}
              and ${NGAY_TAO} >= ${DAU_THANG} - interval '1 month' and ${NGAY_TAO} < ${DAU_THANG}) as "doanhThuThangTruoc",
           (select count(*)::int from yeu_cau_rut where trang_thai = 'cho_xu_ly') as "soRutCho",
           (select count(*)::int from giao_dich_sepay g
              where g.ket_qua in ('khong_khop_ma', 'sai_tai_khoan') and not g.da_xu_ly) as "soDoiSoat",
           (select (so_tai_khoan is not null and sepay_khoa is not null) from cau_hinh_thanh_toan where id = 1) as "daCauHinhThanhToan"`),
      // 14 ngày gần nhất (kể cả hôm nay): số đơn mới và giá trị đơn hợp lệ
      pool.query(
        `select to_char(n.ngay, 'YYYY-MM-DD') as ngay,
           count(d.id)::int as "soDon",
           coalesce(sum(d.tong_tien) filter (where ${HOP_LE}), 0)::bigint as "doanhThu"
         from generate_series(date_trunc('day', ${VN}) - interval '13 days', date_trunc('day', ${VN}), interval '1 day') n(ngay)
         left join don_dat d on date_trunc('day', ${NGAY_TAO}) = n.ngay
         group by n.ngay order by n.ngay`),
      pool.query(
        `select d.trang_thai as "trangThai", count(*)::int as so from don_dat d
         where ${NGAY_TAO} >= ${DAU_THANG} group by d.trang_thai`),
      pool.query(
        `select c.id, c.ten, t.ho_ten as "tenChu", count(d.id)::int as "soDon",
           coalesce(sum(d.tong_tien), 0)::bigint as "doanhThu"
         from don_dat d join san s on s.id = d.san_id join co_so c on c.id = s.co_so_id join tai_khoan t on t.id = c.chu_id
         where ${HOP_LE} and ${NGAY_TAO} >= ${DAU_THANG}
         group by c.id, c.ten, t.ho_ten order by "doanhThu" desc, "soDon" desc limit 5`),
      // Tiền thu hộ: phần của chủ sân còn giữ (chờ giờ chơi / đã về ví chưa rút), đã chi trả, ví khách
      pool.query(
        `select
           (select coalesce(sum(so_tien_nhan), 0)::bigint from thanh_toan
              where trang_thai = 'da_nhan' and (nhan_luc at time zone 'Asia/Ho_Chi_Minh') >= ${DAU_THANG}) as "daThuThang",
           (select coalesce(sum(o.online - ${vi.HOAN_CK}) filter (where not ${vi.DA_QUA_GIO}), 0)::bigint
              from don_dat d ${vi.TIEN_DON}) as "choGioChoi",
           (select coalesce(sum(o.online - ${vi.HOAN_CK}) filter (where ${vi.DA_QUA_GIO}), 0)::bigint
              from don_dat d ${vi.TIEN_DON}) as "daVeVi",
           ${tongRut('hoan_thanh', false)} as "daChiTra", ${tongRut('cho_xu_ly', false)} as "choChiTra",
           ${tongRut('hoan_thanh', true)} as "khachDaRut", ${tongRut('cho_xu_ly', true)} as "khachChoRut",
           (select coalesce(sum(${vi.HOAN_VI}), 0)::bigint from don_dat d ${vi.TIEN_DON}) as "hoanVaoVi"`),
    ]);
    const t = tien.rows[0];
    res.json({
      ...so.rows[0],
      chuoiNgay: chuoi.rows,
      trangThaiThang: trangThai.rows,
      topCoSo: top.rows,
      tien: {
        daThuThang: Number(t.daThuThang),
        choGioChoi: Number(t.choGioChoi),
        // Số dư ví chủ sân = đã về ví − đã chi trả (gồm cả phần đang chờ rút)
        soDuChuSan: Number(t.daVeVi) - Number(t.daChiTra),
        choChiTra: Number(t.choChiTra),
        daChiTra: Number(t.daChiTra),
        // Ví khách = tiền hoàn đã vào ví − khách đã rút (gồm cả phần đang chờ rút)
        soDuKhach: Number(t.hoanVaoVi) - Number(t.khachDaRut),
        khachChoRut: Number(t.khachChoRut),
        khachDaRut: Number(t.khachDaRut),
      },
    });
  }));

  /** Mọi cơ sở (kèm chủ sân): ?trangThai=&tuKhoa= ; chờ duyệt lên đầu. */
  app.get('/qt/co-so', bat(async (req, res) => {
    const where = ['true'];
    const args = [];
    if (co(req.query.trangThai)) {
      args.push(req.query.trangThai);
      where.push(`c.trang_thai = $${args.length}`);
    }
    if (co(req.query.tuKhoa)) {
      args.push(`%${String(req.query.tuKhoa).trim()}%`);
      where.push(`(c.ten ilike $${args.length} or c.dia_chi ilike $${args.length} or t.ho_ten ilike $${args.length})`);
    }
    const { rows } = await pool.query(
      `select ${COT_CO_SO}, t.id as "chuId", t.ho_ten as "tenChu", t.sdt as "sdtChu", t.email as "emailChu"
       from co_so c join tai_khoan t on t.id = c.chu_id where ${where.join(' and ')}
       order by (c.trang_thai = 'cho_duyet') desc, c.id desc`, args);
    res.json(rows);
  }));

  /** Khoá cơ sở (bi_khoa, cần lý do) / mở khoá (da_duyet = hoạt động). */
  app.patch('/qt/co-so/:id', bat(async (req, res) => {
    const trangThai = chuoi(req.body.trangThai);
    if (!['da_duyet', 'bi_khoa'].includes(trangThai)) return sai(res, 'du_lieu_khong_hop_le');
    const lyDo = chuoi(req.body.lyDo).slice(0, 200) || null;
    if (trangThai !== 'da_duyet' && !lyDo) return sai(res, 'can_ly_do');
    const { rows } = await pool.query(
      `update co_so c set trang_thai = $2, ly_do = $3 where c.id = $1 returning ${COT_CO_SO}`,
      [req.params.id, trangThai, trangThai === 'da_duyet' ? null : lyDo]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  /** Chủ sân kèm các cơ sở: ?trangThai=cho_duyet|da_duyet|tu_choi&tuKhoa= ; chờ duyệt lên đầu. */
  app.get('/qt/chu-san', bat(async (req, res) => {
    const where = [`t.vai_tro in ('quan_ly', 'nhan_vien')`];
    const args = [];
    if (co(req.query.trangThai)) {
      args.push(req.query.trangThai);
      where.push(`t.trang_thai_chu = $${args.length}`);
    }
    if (co(req.query.tuKhoa)) {
      args.push(`%${String(req.query.tuKhoa).trim()}%`);
      const i = `$${args.length}`;
      where.push(`(t.ho_ten ilike ${i} or t.sdt ilike ${i} or t.email ilike ${i}
        or exists (select 1 from co_so c where c.chu_id = t.id and (c.ten ilike ${i} or c.dia_chi ilike ${i})))`);
    }
    const { rows } = await pool.query(
      `select ${COT_TAI_KHOAN},
         (select count(*)::int from san s join co_so c on c.id = s.co_so_id
            where c.chu_id = t.id and s.trang_thai <> '${SAN_NGUNG}') as "soSan",
         coalesce((select json_agg(x order by x.id) from (select ${COT_CO_SO} from co_so c where c.chu_id = t.id) x),
           '[]') as "dsCoSo"
       from tai_khoan t where ${where.join(' and ')}
       order by (t.trang_thai_chu = 'cho_duyet') desc, t.id desc limit 300`, args);
    res.json(rows);
  }));

  /** Duyệt / từ chối (cần lý do) tài khoản chủ sân. */
  app.patch('/qt/chu-san/:id', bat(async (req, res) => {
    const trangThai = chuoi(req.body.trangThai);
    if (!['da_duyet', 'tu_choi'].includes(trangThai)) return sai(res, 'du_lieu_khong_hop_le');
    const lyDo = chuoi(req.body.lyDo).slice(0, 200) || null;
    if (trangThai === 'tu_choi' && !lyDo) return sai(res, 'can_ly_do');
    const { rows } = await pool.query(
      `update tai_khoan t set trang_thai_chu = $2, ly_do_chu = $3
       where t.id = $1 and t.vai_tro in ('quan_ly', 'nhan_vien') returning ${COT_TAI_KHOAN}`,
      [req.params.id, trangThai, trangThai === 'da_duyet' ? null : lyDo]);
    if (!rows.length) return sai(res, 'khong_tim_thay', 404);
    res.json(rows[0]);
  }));

  /** Tài khoản: ?vaiTro=&tuKhoa= ; kèm số liệu tổng (số đơn, ví), không kèm từng đơn / giao dịch. */
  app.get('/qt/tai-khoan', bat(async (req, res) => {
    const where = ['true'];
    const args = [];
    if (co(req.query.vaiTro)) {
      args.push(req.query.vaiTro);
      where.push(`t.vai_tro = $${args.length}`);
    }
    if (co(req.query.tuKhoa)) {
      args.push(`%${String(req.query.tuKhoa).trim()}%`);
      where.push(`(t.ho_ten ilike $${args.length} or t.sdt ilike $${args.length} or t.email ilike $${args.length})`);
    }
    const { rows } = await pool.query(
      `select ${COT_TAI_KHOAN},
         (select count(*)::int from co_so c where c.chu_id = t.id) as "soCoSo",
         (select count(*)::int from don_dat d where d.khach_id = t.id) as "soDonDat",
         (select count(*)::int from don_dat d where d.khach_id = t.id and d.trang_thai in ('da_huy', 'tu_choi')) as "soDonHuy",
         (select count(*)::int from don_dat d join san s on s.id = d.san_id where s.tai_khoan_id = t.id) as "soDonNhan",
         ${vi.COT_THONG_KE_VI}
       from tai_khoan t ${vi.THONG_KE_VI} where ${where.join(' and ')} order by t.id desc limit 300`, args);
    res.json(rows);
  }));

  /** Khoá / mở khoá tài khoản (không khoá được Super Admin). */
  app.patch('/qt/tai-khoan/:id', bat(async (req, res) => {
    if (typeof req.body.biKhoa !== 'boolean') return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `update tai_khoan t set bi_khoa = $2 where t.id = $1 and t.vai_tro <> '${QUAN_TRI}' returning ${COT_TAI_KHOAN}`,
      [req.params.id, req.body.biKhoa]);
    if (!rows.length) return sai(res, 'khong_the_khoa', 409);
    res.json(rows[0]);
  }));

  app.use((req, res) => sai(res, 'khong_co_duong_dan', 404));

  // eslint-disable-next-line no-unused-vars
  app.use((err, req, res, next) => {
    if (err.type === 'entity.parse.failed') return sai(res, 'json_khong_hop_le');
    if (['22P02', '22003'].includes(err.code)) return sai(res, 'du_lieu_khong_hop_le'); // id không phải số / số quá lớn
    console.error(err);
    sai(res, 'loi_may_chu', 500);
  });

  return app;
}

module.exports = { taoApp };
