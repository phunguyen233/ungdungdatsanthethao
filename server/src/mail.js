/*
 * Gửi email (mã OTP quên mật khẩu) qua API HTTP của Brevo – gói miễn phí 300 email/ngày.
 * Render gói miễn phí chặn cổng SMTP nên phải gửi qua HTTP.
 *
 * Biến môi trường:
 *   BREVO_API_KEY  khoá API Brevo (Settings -> SMTP & API -> API keys)
 *   MAIL_FROM      email người gửi đã xác minh trong Brevo (Senders)
 *   OTP_LOG=1      chỉ để thử trên máy: không gửi thật, in mã ra log
 */

const coBrevo = () => Boolean(process.env.BREVO_API_KEY && process.env.MAIL_FROM);

/** Đã cấu hình được cách gửi mã chưa? Chưa thì chức năng quên mật khẩu tạm đóng. */
const coGuiEmail = () => coBrevo() || process.env.OTP_LOG === '1';

async function guiEmail(den, tieuDe, html) {
  if (coBrevo()) {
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
    return;
  }
  if (process.env.OTP_LOG === '1') {
    console.log(`[OTP_LOG] gửi tới ${den}: ${tieuDe} | ${html.replace(/<[^>]+>/g, ' ')}`);
    return;
  }
  throw new Error('Chưa cấu hình gửi email');
}

module.exports = { coGuiEmail, guiEmail };
