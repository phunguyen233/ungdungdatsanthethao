package com.example.datsanthethao.common;

import android.content.Context;
import android.text.InputType;
import android.widget.FrameLayout;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.function.Consumer;

/** Hộp thoại hỏi lý do (từ chối đơn, huỷ đơn, từ chối / khoá cơ sở). batBuoc = phải nhập mới bấm được nút. */
public final class HopThoaiLyDo {

    private HopThoaiLyDo() {
    }

    public static void hoi(Context c, String tieuDe, String loiNhan, String goiY, String nutOk,
                           boolean batBuoc, Consumer<String> khiOk) {
        hoi(c, tieuDe, loiNhan, goiY, nutOk, batBuoc ? "Hãy nhập lý do" : null, khiOk);
    }

    /** Hỏi 1 dòng chữ bắt buộc (vd mã giao dịch ngân hàng): trống thì báo "Hãy nhập " + gợi ý. */
    public static void nhap(Context c, String tieuDe, String loiNhan, String goiY, String nutOk, Consumer<String> khiOk) {
        hoi(c, tieuDe, loiNhan, goiY, nutOk, "Hãy nhập " + goiY.toLowerCase(), khiOk);
    }

    private static void hoi(Context c, String tieuDe, String loiNhan, String goiY, String nutOk,
                            String loiTrong, Consumer<String> khiOk) {
        TextInputLayout til = new TextInputLayout(c);
        til.setHint(goiY);
        TextInputEditText edt = new TextInputEditText(til.getContext());
        edt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        edt.setMaxLines(4);
        til.addView(edt);
        FrameLayout khung = new FrameLayout(c);
        int le = UiUtils.dp(c, 24);
        khung.setPadding(le, UiUtils.dp(c, 8), le, 0);
        khung.addView(til);
        KiemTra.xoaLoiKhiGo(til);

        AlertDialog d = new MaterialAlertDialogBuilder(c)
                .setTitle(tieuDe)
                .setMessage(loiNhan)
                .setView(khung)
                .setPositiveButton(nutOk, null)
                .setNegativeButton("Quay lại", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String lyDo = KiemTra.chu(til);
            if (loiTrong != null && lyDo.isEmpty()) {
                KiemTra.baoLoi(til, loiTrong);
                return;
            }
            d.dismiss();
            khiOk.accept(lyDo);
        }));
        d.show();
    }
}
