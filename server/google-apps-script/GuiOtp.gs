/*
 * Gửi email OTP bằng Gmail của chủ script (gói Gmail miễn phí: khoảng 100 người nhận/ngày).
 * Dán file này vào https://script.google.com rồi làm theo server/README.md.
 *
 * 1. Chạy hàm taoKhoa một lần: cấp quyền gửi thư, tạo khoá và in khoá ra Nhật ký thực thi.
 * 2. Triển khai dạng Ứng dụng web: Thực thi với tư cách "Tôi", người có quyền truy cập "Bất kỳ ai".
 */

function taoKhoa() {
  const khoa = Utilities.getUuid() + Utilities.getUuid();
  PropertiesService.getScriptProperties().setProperty('KHOA', khoa);
  console.log('APPS_SCRIPT_KEY = ' + khoa);
  console.log('Số email còn gửi được hôm nay: ' + MailApp.getRemainingDailyQuota());
}

function doPost(e) {
  try {
    const d = JSON.parse(e.postData.contents);
    const khoa = PropertiesService.getScriptProperties().getProperty('KHOA');
    if (!khoa || d.khoa !== khoa) return traLoi({ ok: false, loi: 'sai_khoa' });
    MailApp.sendEmail({ to: d.den, subject: d.tieuDe, htmlBody: d.html, name: 'Đặt Sân Thể Thao' });
    return traLoi({ ok: true });
  } catch (loi) {
    return traLoi({ ok: false, loi: String(loi) });
  }
}

function traLoi(o) {
  return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);
}
