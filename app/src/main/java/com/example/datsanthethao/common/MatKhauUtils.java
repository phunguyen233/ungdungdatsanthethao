package com.example.datsanthethao.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Băm mật khẩu: SHA-256(muối + mật khẩu). Mỗi tài khoản có muối ngẫu nhiên riêng
 * nên 2 người cùng mật khẩu vẫn ra 2 chuỗi băm khác nhau. Không bao giờ lưu mật khẩu gốc.
 */
public final class MatKhauUtils {

    private static final SecureRandom NGAU_NHIEN = new SecureRandom();

    private MatKhauUtils() {
    }

    public static String taoMuoi() {
        byte[] b = new byte[16];
        NGAU_NHIEN.nextBytes(b);
        return sangHex(b);
    }

    public static String bam(String matKhau, String muoi) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(muoi.getBytes(StandardCharsets.UTF_8));
            return sangHex(md.digest(matKhau.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Thiết bị không hỗ trợ SHA-256", e);
        }
    }

    /** So sánh thời gian cố định để tránh đoán mật khẩu qua thời gian phản hồi. */
    public static boolean khop(String matKhau, String muoi, String chuoiBam) {
        return MessageDigest.isEqual(
                bam(matKhau, muoi).getBytes(StandardCharsets.UTF_8),
                chuoiBam.getBytes(StandardCharsets.UTF_8));
    }

    private static String sangHex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
