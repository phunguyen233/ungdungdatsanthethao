package com.example.datsanthethao.common;

import android.util.Patterns;

import com.google.android.material.textfield.TextInputLayout;

/** Kiểm tra dữ liệu nhập dùng chung (SĐT, email, ô bắt buộc). */
public final class KiemTra {

    private KiemTra() {
    }

    /** SĐT Việt Nam: 10 số, bắt đầu bằng 0. */
    public static boolean laSdt(String s) {
        return s != null && s.matches("0\\d{9}");
    }

    public static boolean laEmail(String s) {
        return s != null && Patterns.EMAIL_ADDRESS.matcher(s).matches();
    }

    /** Lấy chữ trong ô (đã trim). */
    public static String chu(TextInputLayout til) {
        return til.getEditText() == null || til.getEditText().getText() == null
                ? "" : til.getEditText().getText().toString().trim();
    }

    /** Hiện lỗi dưới ô + focus vào ô. Luôn trả về false để viết gọn: return baoLoi(...). */
    public static boolean baoLoi(TextInputLayout til, String loi) {
        til.setError(loi);
        if (til.getEditText() != null) til.getEditText().requestFocus();
        return false;
    }

    /** Xoá lỗi khi người dùng gõ lại. */
    public static void xoaLoiKhiGo(TextInputLayout... ds) {
        for (TextInputLayout til : ds) {
            if (til.getEditText() == null) continue;
            til.getEditText().addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void onTextChanged(CharSequence s, int a, int b, int c) {
                    if (til.getError() != null) til.setError(null);
                }

                @Override
                public void afterTextChanged(android.text.Editable s) {
                }
            });
        }
    }
}
