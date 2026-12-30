/*
 * Gửi email (mã OTP quên mật khẩu) qua HTTP, vì Render gói miễn phí chặn cổng SMTP.
 * Có hai cách, cấu hình cách nào thì dùng cách đó (có cả hai thì ưu tiên Apps Script):
 *
 *   1. Google Apps Script: gửi bằng Gmail của nhóm, mã nguồn ở google-apps-script/GuiOtp.gs
 *      APPS_SCRIPT_URL  địa chỉ Ứng dụng web (https://script.google.com/macros/s/.../exec)
 *      APPS_SCRIPT_KEY  khoá do hàm taoKhoa trong script sinh ra
 *   2. Brevo
 *      BREVO_API_KEY    khoá API Brevo (Settings -> SMTP & API -> API keys)
 *      MAIL_FROM        email người gửi đã xác minh trong Brevo (Senders)
 *
 *   OTP_LOG=1           chỉ để thử trên máy: không gửi thật, in mã ra log
 */

const coAppsScript = () => Boolean(process.env.APPS_SCRIPT_URL && process.env.APPS_SCRIPT_KEY);
const coBrevo = () => Boolean(process.env.BREVO_API_KEY && process.env.MAIL_FROM);

/** Đã cấu hình được cách gửi mã chưa? Chưa thì chức năng quên mật khẩu tạm đóng. */
const coGuiEmail = () => coAppsScript() || coBrevo() || process.env.OTP_LOG === '1';

async function guiAppsScript(den, tieuDe, html) {
  // Apps Script trả 302 sang trang kết quả; fetch tự đi theo.
  const r = await fetch(process.env.APPS_SCRIPT_URL, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ khoa: process.env.APPS_SCRIPT_KEY, den, tieuDe, html }),
    signal: AbortSignal.timeout(25000),
  });
  // Script lỗi vẫn trả HTTP 200 (có khi là trang HTML) nên phải xem nội dung mới biết đã gửi hay chưa.
  let kq = null;
  try { kq = JSON.parse(await r.text()); } catch { /* không phải JSON: xem như lỗi */ }
  if (!r.ok || !kq?.ok) throw new Error(`Apps Script ${r.status}: ${String(kq?.loi || 'trả lời không hợp lệ').slice(0, 200)}`);
}

async function guiBrevo(den, tieuDe, html) {
  const r = await fetch('https://api.brevo.com/v3/smtp/email', {
    method: 'POST',
    headers: { 'api-key': process.env.BREVO_API_KEY, 'content-type': 'application/json', accept: 'application/json' },
    body: JSON.stringify({
      sender: { name: 'Đặt Sân Thể Thao', email: process.env.MAIL_FROM },
      to: [{ email: den }],
      subject: tieuDe,
      htmlContent: html,
    }),
    signal: AbortSignal.timeout(15000),
  });
  if (!r.ok) throw new Error(`Brevo ${r.status}: ${(await r.text()).slice(0, 200)}`);
}

async function guiEmail(den, tieuDe, html) {
  if (coAppsScript()) return guiAppsScript(den, tieuDe, html);
  if (coBrevo()) return guiBrevo(den, tieuDe, html);
  if (process.env.OTP_LOG === '1') {
    console.log(`[OTP_LOG] gửi tới ${den}: ${tieuDe} | ${html.replace(/<[^>]+>/g, ' ')}`);
    return;
  }
  throw new Error('Chưa cấu hình gửi email');
}

module.exports = { coGuiEmail, guiEmail };
