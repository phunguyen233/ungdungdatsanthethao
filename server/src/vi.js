/**
 * Ví nội bộ của chủ sân + tài chính của Super Admin (nền tảng thu hộ).
 *
 * Tiền thật nằm ở tài khoản ngân hàng của Admin; ví chỉ là sổ sách. Số dư không lưu thành cột mà tính từ đơn:
 *   tiền 1 đơn vào ví = tiền khách chuyển qua app − phần hoàn qua chuyển khoản (Admin hoàn)
 *   đơn chưa qua giờ chơi -> "chờ tới giờ chơi"; đã qua giờ chơi -> "đã về ví"
 *   khả dụng = đã về ví − đang chờ rút − đã rút
 * Rút tiền: chủ sân tạo yêu cầu (giữ tiền ngay) -> Admin chuyển khoản thủ công -> nhập mã giao dịch, xác nhận.
 */
const tt = require('./thanh_toan');

const RUT_TOI_THIEU = 10000;
const SO_TK = /^[0-9A-Za-z]{4,25}$/;

/** Mỗi đơn có tiền chuyển qua app: online = tổng tiền nhận, hoanCk = phần phải hoàn qua chuyển khoản. */
const TIEN_DON = `cross join lateral (
    select coalesce(sum(t.so_tien_nhan), 0)::bigint as online from thanh_toan t where t.don_id = d.id) o`;
const HOAN_CK = 'least(d.tien_hoan, o.online)';
/** Phần phải hoàn mà Admin chưa chuyển. */
const HOAN_CHO = `greatest(0, ${HOAN_CK} - d.tien_da_hoan)`;
const DA_QUA_GIO = `((d.ngay_dat || ' ' || d.gio_ket_thuc)::timestamp at time zone 'Asia/Ho_Chi_Minh' <= now())`;

/** Từng đơn góp vào ví của chủ sân $1. */
const TIEN_VAO_VI = `select d.id as "donId", s.ten_san as "tenSan", d.ten_khach as "tenKhach",
    d.ngay_dat as "ngayDat", d.gio_bat_dau as "gioBatDau", d.gio_ket_thuc as "gioKetThuc",
    d.trang_thai as "trangThai", (o.online - ${HOAN_CK})::bigint as "soTien", ${DA_QUA_GIO} as "daVeVi"
  from don_dat d join san s on s.id = d.san_id ${TIEN_DON}
  where s.tai_khoan_id = $1 and o.online > ${HOAN_CK}`;

const COT_RUT = `r.id, 'RUT' || r.id as ma, r.chu_id as "chuId", r.so_tien as "soTien", r.ngan_hang as "nganHang",
  r.so_tai_khoan as "soTaiKhoan", r.chu_tai_khoan as "chuTaiKhoan", r.trang_thai as "trangThai",
  r.ma_giao_dich as "maGiaoDich", r.ly_do as "lyDo",
  to_char(r.tao_luc at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD HH24:MI:SS') as "taoLuc",
  to_char(r.xu_ly_luc at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD HH24:MI:SS') as "xuLyLuc"`;

/** Số dư ví của chủ sân (dùng client c để đọc trong cùng giao dịch khi cần). */
async function soDu(c, chuId) {
  const vao = (await c.query(
    `select coalesce(sum("soTien") filter (where "daVeVi"), 0)::bigint as "daVeVi",
            coalesce(sum("soTien") filter (where not "daVeVi"), 0)::bigint as "choGioChoi"
     from (${TIEN_VAO_VI}) x`, [chuId])).rows[0];
  const ra = (await c.query(
    `select coalesce(sum(so_tien) filter (where trang_thai = 'cho_xu_ly'), 0)::bigint as "dangChoRut",
            coalesce(sum(so_tien) filter (where trang_thai = 'hoan_thanh'), 0)::bigint as "daRut"
     from yeu_cau_rut where chu_id = $1`, [chuId])).rows[0];
  const khaDung = vao.daVeVi - ra.dangChoRut - ra.daRut;
  return { ...vao, ...ra, khaDung, tongSoDu: khaDung + ra.dangChoRut };
}

/** Kiểm tra tài khoản ngân hàng gửi lên. Bỏ trống cả 3 -> { xoa: true }. */
function docTaiKhoanNganHang(body, chuoi) {
  const nganHang = chuoi(body.nganHang);
  const soTaiKhoan = chuoi(body.soTaiKhoan).replace(/\s/g, '');
  const chuTaiKhoan = chuoi(body.chuTaiKhoan).toUpperCase();
  if (!nganHang && !soTaiKhoan && !chuTaiKhoan) return { xoa: true };
  if (!nganHang || nganHang.length > 40 || !SO_TK.test(soTaiKhoan) || !chuTaiKhoan || chuTaiKhoan.length > 60) {
    return null;
  }
  return { nganHang, soTaiKhoan, chuTaiKhoan };
}

function ganVi(app, { pool, giaoDich, bat, sai, chuoi, urlWebhook }) {
  // ======================= CHỦ SÂN: VÍ =======================

  async function layVi(chuId) {
    const [du, tk, vao, rut] = await Promise.all([
      soDu(pool, chuId),
      pool.query(`select ngan_hang as "nganHang", so_tai_khoan as "soTaiKhoan", chu_tai_khoan as "chuTaiKhoan"
                  from tai_khoan where id = $1`, [chuId]),
      pool.query(`${TIEN_VAO_VI} order by d.ngay_dat desc, d.gio_bat_dau desc, d.id desc limit 50`, [chuId]),
      pool.query(`select ${COT_RUT} from yeu_cau_rut r where r.chu_id = $1 order by r.tao_luc desc limit 50`, [chuId]),
    ]);
    return { ...du, ...tk.rows[0], rutToiThieu: RUT_TOI_THIEU, tienVao: vao.rows, rutTien: rut.rows };
  }

  app.get('/vi', bat(async (req, res) => res.json(await layVi(req.taiKhoanId))));

  /** Chủ sân yêu cầu rút soTien về tài khoản đã khai. Tiền bị giữ ngay tới khi Admin xử lý. */
  app.post('/vi/rut', bat(async (req, res) => {
    const soTien = Number(req.body.soTien);
    if (!Number.isSafeInteger(soTien) || soTien < RUT_TOI_THIEU) return sai(res, 'so_tien_rut_khong_hop_le');
    const kq = await giaoDich(async (c) => {
      // Khoá dòng tài khoản: 2 yêu cầu rút cùng lúc không thể cùng tiêu 1 khoản tiền
      const tk = (await c.query('select ngan_hang, so_tai_khoan, chu_tai_khoan from tai_khoan where id = $1 for update',
        [req.taiKhoanId])).rows[0];
      if (!tk.ngan_hang || !tk.so_tai_khoan) return { loi: 'chua_khai_tai_khoan_rut', status: 409 };
      const dangCho = await c.query(`select 1 from yeu_cau_rut where chu_id = $1 and trang_thai = 'cho_xu_ly'`,
        [req.taiKhoanId]);
      if (dangCho.rows.length) return { loi: 'dang_co_yeu_cau_rut', status: 409 };
      const du = await soDu(c, req.taiKhoanId);
      if (soTien > du.khaDung) return { loi: 'vuot_so_du_kha_dung', status: 409 };
      await c.query(
        `insert into yeu_cau_rut (chu_id, so_tien, ngan_hang, so_tai_khoan, chu_tai_khoan) values ($1, $2, $3, $4, $5)`,
        [req.taiKhoanId, soTien, tk.ngan_hang, tk.so_tai_khoan, tk.chu_tai_khoan]);
      return {};
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.status(201).json(await layVi(req.taiKhoanId));
  }));

  /** Chủ sân huỷ yêu cầu rút khi Admin chưa xử lý: tiền trở lại khả dụng. */
  app.post('/vi/rut/:id/huy', bat(async (req, res) => {
    const { rows } = await pool.query(
      `update yeu_cau_rut set trang_thai = 'da_huy', xu_ly_luc = now()
       where id = $1 and chu_id = $2 and trang_thai = 'cho_xu_ly' returning id`, [req.params.id, req.taiKhoanId]);
    if (!rows.length) return sai(res, 'khong_the_huy_yeu_cau', 409);
    res.json(await layVi(req.taiKhoanId));
  }));

  // ======================= SUPER ADMIN: TÀI CHÍNH =======================

  const COT_CAU_HINH = `ngan_hang as "nganHang", so_tai_khoan as "soTaiKhoan", chu_tai_khoan as "chuTaiKhoan",
    (sepay_khoa is not null) as "coKhoaSepay"`;

  /** Tài khoản nhận tiền của hệ thống + trạng thái SePay. */
  app.get('/qt/thanh-toan', bat(async (req, res) => {
    const { rows } = await pool.query(`select ${COT_CAU_HINH} from cau_hinh_thanh_toan where id = 1`);
    res.json({ ...rows[0], webhookUrl: urlWebhook(req), tienToMa: tt.MA_TIEN_TO });
  }));

  /** Lưu tài khoản nhận tiền của hệ thống. Bỏ trống cả 3 = tắt thanh toán qua app (khách trả tại sân). */
  app.put('/qt/thanh-toan', bat(async (req, res) => {
    const tk = docTaiKhoanNganHang(req.body, chuoi);
    if (!tk) return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `update cau_hinh_thanh_toan set ngan_hang = $1, so_tai_khoan = $2, chu_tai_khoan = $3, cap_nhat_luc = now()
       where id = 1 returning ${COT_CAU_HINH}`,
      tk.xoa ? [null, null, null] : [tk.nganHang, tk.soTaiKhoan, tk.chuTaiKhoan]);
    res.json({ ...rows[0], webhookUrl: urlWebhook(req), tienToMa: tt.MA_TIEN_TO });
  }));

  /** Tạo khoá API mới cho webhook SePay của hệ thống. Khoá gốc chỉ trả về 1 lần. */
  app.post('/qt/thanh-toan/khoa-sepay', bat(async (req, res) => {
    const khoa = tt.taoKhoa();
    const { rows } = await pool.query(
      `update cau_hinh_thanh_toan set sepay_khoa = $1, cap_nhat_luc = now() where id = 1 returning ${COT_CAU_HINH}`,
      [tt.bamKhoa(khoa)]);
    res.json({ ...rows[0], khoa, webhookUrl: urlWebhook(req), tienToMa: tt.MA_TIEN_TO });
  }));

  /** Yêu cầu rút: ?trangThai=cho_xu_ly (mặc định) | da_xu_ly. Cũ nhất trước với yêu cầu đang chờ. */
  app.get('/qt/rut-tien', bat(async (req, res) => {
    const cho = req.query.trangThai !== 'da_xu_ly';
    const { rows } = await pool.query(
      `select ${COT_RUT}, t.ho_ten as "tenChuSan", t.sdt as "sdtChuSan"
       from yeu_cau_rut r join tai_khoan t on t.id = r.chu_id
       where ${cho ? `r.trang_thai = 'cho_xu_ly'` : `r.trang_thai <> 'cho_xu_ly'`}
       order by ${cho ? 'r.tao_luc' : 'r.xu_ly_luc desc'} limit 200`);
    res.json(rows);
  }));

  /**
   * Admin xử lý yêu cầu rút: { hanhDong: 'hoan_thanh', maGiaoDich } sau khi đã chuyển khoản thành công,
   * hoặc { hanhDong: 'tu_choi', lyDo } (tiền trở lại khả dụng cho chủ sân).
   */
  app.patch('/qt/rut-tien/:id', bat(async (req, res) => {
    const hanhDong = chuoi(req.body.hanhDong);
    const maGd = chuoi(req.body.maGiaoDich).slice(0, 60);
    const lyDo = chuoi(req.body.lyDo).slice(0, 200);
    if (hanhDong === 'hoan_thanh' && !maGd) return sai(res, 'thieu_ma_giao_dich');
    if (hanhDong === 'tu_choi' && !lyDo) return sai(res, 'thieu_ly_do');
    if (!['hoan_thanh', 'tu_choi'].includes(hanhDong)) return sai(res, 'du_lieu_khong_hop_le');
    const { rows } = await pool.query(
      `update yeu_cau_rut set trang_thai = $2, ma_giao_dich = $3, ly_do = $4, xu_ly_boi = $5, xu_ly_luc = now()
       where id = $1 and trang_thai = 'cho_xu_ly' returning id`,
      [req.params.id, hanhDong, hanhDong === 'hoan_thanh' ? maGd : null, hanhDong === 'tu_choi' ? lyDo : null,
        req.taiKhoanId]);
    if (!rows.length) return sai(res, 'yeu_cau_da_xu_ly', 409);
    const moi = await pool.query(
      `select ${COT_RUT}, t.ho_ten as "tenChuSan", t.sdt as "sdtChuSan"
       from yeu_cau_rut r join tai_khoan t on t.id = r.chu_id where r.id = $1`, [rows[0].id]);
    res.json(moi.rows[0]);
  }));

  /** Đơn cần Admin hoàn tiền cho khách: ?daHoan=true để xem đã hoàn. */
  const chonHoan = (daHoan) => `select d.id as "donId", d.ten_khach as "tenKhach", d.sdt_khach as "sdtKhach",
      s.ten_san as "tenSan", cs.ten as "tenCoSo", d.ngay_dat as "ngayDat", d.gio_bat_dau as "gioBatDau",
      d.gio_ket_thuc as "gioKetThuc", d.trang_thai as "trangThai", d.ly_do as "lyDo",
      ${daHoan ? 'd.tien_da_hoan' : HOAN_CHO}::bigint as "soTienHoan", ${daHoan} as "daHoan", d.hoan_ma_giao_dich as "maGiaoDich",
      (select string_agg('${tt.MA_TIEN_TO}' || t.id, ', ' order by t.id) from thanh_toan t
        where t.don_id = d.id and t.so_tien_nhan > 0) as "maThanhToan"
    from don_dat d join san s on s.id = d.san_id left join co_so cs on cs.id = s.co_so_id ${TIEN_DON}`;

  app.get('/qt/hoan-tien', bat(async (req, res) => {
    const daHoan = req.query.daHoan === 'true';
    const { rows } = await pool.query(
      `${chonHoan(daHoan)} where ${daHoan ? 'd.tien_da_hoan' : HOAN_CHO} > 0
       order by ${daHoan ? 'd.hoan_luc desc nulls last' : 'd.ngay_dat, d.gio_bat_dau'} limit 200`);
    res.json(rows);
  }));

  /** Admin xác nhận đã chuyển hoàn tiền cho khách (kèm mã giao dịch ngân hàng). */
  app.patch('/qt/hoan-tien/:donId', bat(async (req, res) => {
    const maGd = chuoi(req.body.maGiaoDich).slice(0, 60);
    if (!maGd) return sai(res, 'thieu_ma_giao_dich');
    const kq = await giaoDich(async (c) => {
      const co = await c.query('select id from don_dat where id = $1 for update', [req.params.donId]);
      if (!co.rows.length) return { loi: 'khong_co_tien_hoan' };
      const cho = Number((await c.query(`select ${HOAN_CHO} as cho from don_dat d ${TIEN_DON} where d.id = $1`,
        [co.rows[0].id])).rows[0].cho);
      if (cho <= 0) return { loi: 'khong_co_tien_hoan' };
      // Số tiền Admin vừa chuyển phải đúng số đang cần hoàn (đơn có thể vừa bị huỷ thêm trong lúc chuyển)
      if (req.body.soTien !== undefined && Number(req.body.soTien) !== cho) return { loi: 'so_tien_hoan_da_doi' };
      await c.query(
        `update don_dat set tien_da_hoan = tien_da_hoan + $4, da_hoan = true, hoan_boi = $3, hoan_luc = now(),
           hoan_ma_giao_dich = case when hoan_ma_giao_dich is null then $2 else hoan_ma_giao_dich || ', ' || $2 end
         where id = $1`, [co.rows[0].id, maGd, req.taiKhoanId, cho]);
      return { don: (await c.query(`${chonHoan(true)} where d.id = $1`, [co.rows[0].id])).rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, 409);
    res.json(kq.don);
  }));

  /** Giao dịch SePay không tự khớp được đơn: ?daXuLy=true để xem đã xử lý. */
  const CHON_DOI_SOAT = `select g.sepay_id as "sepayId", g.so_tien as "soTien", g.noi_dung as "noiDung",
      g.ket_qua as "ketQua", g.da_xu_ly as "daXuLy", g.ghi_chu_xu_ly as "ghiChu",
      case when g.thanh_toan_id is not null then '${tt.MA_TIEN_TO}' || g.thanh_toan_id end as "maThanhToan",
      to_char(g.nhan_luc at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD HH24:MI:SS') as "nhanLuc"
    from giao_dich_sepay g`;
  const CAN_DOI_SOAT = `g.ket_qua in ('khong_khop_ma', 'sai_tai_khoan')`;

  app.get('/qt/doi-soat', bat(async (req, res) => {
    const daXuLy = req.query.daXuLy === 'true';
    const { rows } = await pool.query(
      `${CHON_DOI_SOAT} where ${daXuLy ? 'g.da_xu_ly' : `${CAN_DOI_SOAT} and not g.da_xu_ly`}
       order by g.nhan_luc desc limit 200`);
    res.json(rows);
  }));

  /**
   * Admin xử lý 1 giao dịch chưa khớp:
   *  { maThanhToan: "BSP12" } -> ghi số tiền đó vào lần thanh toán BSP12 (như SePay tự khớp);
   *  { ghiChu } -> chỉ đánh dấu đã xử lý (vd đã chuyển trả người gửi).
   */
  app.patch('/qt/doi-soat/:sepayId', bat(async (req, res) => {
    const maTt = chuoi(req.body.maThanhToan);
    const ghiChu = chuoi(req.body.ghiChu).slice(0, 300);
    if (!maTt && !ghiChu) return sai(res, 'du_lieu_khong_hop_le');
    const kq = await giaoDich(async (c) => {
      const g = (await c.query(`select * from giao_dich_sepay g where g.sepay_id = $1 and ${CAN_DOI_SOAT}
                                and not g.da_xu_ly for update`, [req.params.sepayId])).rows[0];
      if (!g) return { loi: 'giao_dich_da_xu_ly', status: 409 };
      let ketQua = g.ket_qua;
      let ttId = null;
      if (maTt) {
        const m = /^(?:BSP)?\s?(\d{1,12})$/i.exec(maTt);
        const ghi = m && await tt.ghiVaoDon(c, Number(m[1]), Number(g.so_tien), 'sepay');
        if (!ghi) return { loi: 'khong_tim_thay_ma_thanh_toan', status: 400 };
        ketQua = ghi.ketQua;
        ttId = ghi.tt.id;
      }
      await c.query(
        `update giao_dich_sepay set da_xu_ly = true, ket_qua = $2, ghi_chu_xu_ly = $3,
           thanh_toan_id = coalesce($4, thanh_toan_id),
           chu_id = coalesce((select s.tai_khoan_id from thanh_toan t join don_dat d on d.id = t.don_id
                              join san s on s.id = d.san_id where t.id = $4), chu_id)
         where sepay_id = $1`,
        [g.sepay_id, ketQua, ghiChu || (ttId ? `Admin gán vào ${tt.MA_TIEN_TO}${ttId}` : null), ttId]);
      return { g: (await c.query(`${CHON_DOI_SOAT} where g.sepay_id = $1`, [g.sepay_id])).rows[0] };
    });
    if (kq.loi) return sai(res, kq.loi, kq.status);
    res.json(kq.g);
  }));

  /** Số việc tài chính Admin cần làm (cho Tổng quan). */
  app.get('/qt/tai-chinh/dem', bat(async (req, res) => {
    const { rows } = await pool.query(
      `select
         (select count(*)::int from yeu_cau_rut where trang_thai = 'cho_xu_ly') as "soRutCho",
         (select coalesce(sum(so_tien), 0)::bigint from yeu_cau_rut where trang_thai = 'cho_xu_ly') as "tienRutCho",
         (select count(*)::int from don_dat d ${TIEN_DON} where ${HOAN_CHO} > 0) as "soCanHoan",
         (select count(*)::int from giao_dich_sepay g where ${CAN_DOI_SOAT} and not g.da_xu_ly) as "soDoiSoat",
         (select (so_tai_khoan is not null) from cau_hinh_thanh_toan where id = 1) as "daKhaiTaiKhoan",
         (select (sepay_khoa is not null) from cau_hinh_thanh_toan where id = 1) as "coKhoaSepay",
         (select ngan_hang from cau_hinh_thanh_toan where id = 1) as "nganHang",
         (select so_tai_khoan from cau_hinh_thanh_toan where id = 1) as "soTaiKhoan"`);
    res.json(rows[0]);
  }));

}

module.exports = { ganVi, soDu, docTaiKhoanNganHang, TIEN_DON, HOAN_CK, HOAN_CHO, DA_QUA_GIO, RUT_TOI_THIEU };
