const jwt = require('jsonwebtoken');

const SECRET = process.env.JWT_SECRET;
if (!SECRET) throw new Error('Thiếu biến môi trường JWT_SECRET');

function taoToken(taiKhoanId) {
  return jwt.sign({ sub: String(taiKhoanId) }, SECRET, { expiresIn: '30d' });
}

/** Bắt buộc đăng nhập: gắn req.taiKhoanId từ header "Authorization: Bearer <token>". */
function canDangNhap(req, res, next) {
  const h = req.get('authorization') || '';
  const token = h.startsWith('Bearer ') ? h.slice(7) : null;
  if (!token) return res.status(401).json({ loi: 'chua_dang_nhap' });
  try {
    req.taiKhoanId = Number(jwt.verify(token, SECRET).sub);
    return next();
  } catch {
    return res.status(401).json({ loi: 'phien_het_han' });
  }
}

module.exports = { taoToken, canDangNhap };
