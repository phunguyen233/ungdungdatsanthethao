package com.example.datsanthethao.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.common.MatKhauUtils;

/**
 * FILE CHUNG – CƠ SỞ DỮ LIỆU SQLITE CỦA CẢ ỨNG DỤNG.
 * Do Người 3 (tích hợp) giữ. KHÔNG tự ý sửa: muốn thêm bảng/cột thì báo cả nhóm,
 * sửa ở đây rồi TĂNG DB_VERSION (hoặc gỡ app cài lại) để bảng được tạo lại.
 *
 * Gồm 3 bảng: san, don_dat (bên dưới) và tai_khoan (đăng nhập – xem TaiKhoanDAO).
 *
 *  san                                   don_dat
 *  ------------------------------        ---------------------------------------
 *  id           INTEGER PK               id            INTEGER PK
 *  ten_san      TEXT                     san_id        INTEGER -> san.id
 *  loai_san     TEXT                     ten_khach     TEXT
 *  gia_thue     INTEGER (VNĐ/giờ)        sdt_khach     TEXT
 *  dia_chi      TEXT                     ghi_chu       TEXT
 *  mo_ta        TEXT                     ngay_dat      TEXT  yyyy-MM-dd
 *  trang_thai   TEXT                     gio_bat_dau   TEXT  HH:mm
 *  ngay_tao     TEXT                     gio_ket_thuc  TEXT  HH:mm
 *                                        don_gia       INTEGER (giá/giờ lúc đặt)
 *                                        tong_tien     INTEGER
 *                                        trang_thai    TEXT
 *                                        ngay_tao      TEXT
 *
 * Mỗi người dùng DAO của mình (SanDAO / DatSanDAO / DonDatDAO), không viết SQL ở Activity.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "dat_san_the_thao.db";
    /**
     * v2: thêm bảng tai_khoan (đăng nhập / đăng ký).
     * v3: dữ liệu RIÊNG theo tài khoản – thêm cột san.tai_khoan_id (chủ sân).
     *     Đơn đặt thuộc về sân nên cũng thuộc về chủ sân đó.
     */
    public static final int DB_VERSION = 3;

    // ===== Bảng SAN =====
    public static final String TB_SAN = "san";
    public static final String SAN_ID = "id";
    public static final String SAN_TEN = "ten_san";
    public static final String SAN_LOAI = "loai_san";
    public static final String SAN_GIA = "gia_thue";
    public static final String SAN_DIA_CHI = "dia_chi";
    public static final String SAN_MO_TA = "mo_ta";
    public static final String SAN_TRANG_THAI = "trang_thai";
    public static final String SAN_NGAY_TAO = "ngay_tao";
    /** Tài khoản sở hữu sân – mỗi tài khoản chỉ thấy sân (và đơn của sân) của mình. */
    public static final String SAN_TAI_KHOAN_ID = "tai_khoan_id";

    // ===== Bảng DON_DAT =====
    public static final String TB_DON = "don_dat";
    public static final String DON_ID = "id";
    public static final String DON_SAN_ID = "san_id";
    public static final String DON_TEN_KHACH = "ten_khach";
    public static final String DON_SDT = "sdt_khach";
    public static final String DON_GHI_CHU = "ghi_chu";
    public static final String DON_NGAY = "ngay_dat";
    public static final String DON_GIO_BD = "gio_bat_dau";
    public static final String DON_GIO_KT = "gio_ket_thuc";
    public static final String DON_DON_GIA = "don_gia";
    public static final String DON_TONG_TIEN = "tong_tien";
    public static final String DON_TRANG_THAI = "trang_thai";
    public static final String DON_NGAY_TAO = "ngay_tao";

    // ===== Bảng TAI_KHOAN =====
    public static final String TB_TAI_KHOAN = "tai_khoan";
    public static final String TK_ID = "id";
    public static final String TK_HO_TEN = "ho_ten";
    public static final String TK_SDT = "sdt";
    public static final String TK_EMAIL = "email";
    /** SHA-256(muoi + mật khẩu), dạng hex. KHÔNG lưu mật khẩu gốc. */
    public static final String TK_MAT_KHAU = "mat_khau";
    public static final String TK_MUOI = "muoi";
    public static final String TK_VAI_TRO = "vai_tro";
    public static final String TK_NGAY_TAO = "ngay_tao";

    private static final String SQL_TAO_BANG_TAI_KHOAN =
            "CREATE TABLE " + TB_TAI_KHOAN + " ("
                    + TK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + TK_HO_TEN + " TEXT NOT NULL, "
                    + TK_SDT + " TEXT NOT NULL UNIQUE, "
                    + TK_EMAIL + " TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                    + TK_MAT_KHAU + " TEXT NOT NULL, "
                    + TK_MUOI + " TEXT NOT NULL, "
                    + TK_VAI_TRO + " TEXT NOT NULL DEFAULT '" + Constants.VAI_TRO_NHAN_VIEN + "', "
                    + TK_NGAY_TAO + " TEXT)";

    private static final String SQL_TAO_BANG_SAN =
            "CREATE TABLE " + TB_SAN + " ("
                    + SAN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + SAN_TEN + " TEXT NOT NULL, "
                    + SAN_LOAI + " TEXT NOT NULL, "
                    + SAN_GIA + " INTEGER NOT NULL CHECK (" + SAN_GIA + " >= 0), "
                    + SAN_DIA_CHI + " TEXT, "
                    + SAN_MO_TA + " TEXT, "
                    + SAN_TRANG_THAI + " TEXT NOT NULL DEFAULT '" + Constants.SAN_HOAT_DONG + "' "
                    + "CHECK (" + SAN_TRANG_THAI + " IN ('" + Constants.SAN_HOAT_DONG + "','"
                    + Constants.SAN_BAO_TRI + "','" + Constants.SAN_NGUNG + "')), "
                    + SAN_NGAY_TAO + " TEXT, "
                    + SAN_TAI_KHOAN_ID + " INTEGER REFERENCES tai_khoan(id))";

    private static final String SQL_TAO_BANG_DON =
            "CREATE TABLE " + TB_DON + " ("
                    + DON_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + DON_SAN_ID + " INTEGER NOT NULL REFERENCES " + TB_SAN + "(" + SAN_ID + ") ON DELETE RESTRICT, "
                    + DON_TEN_KHACH + " TEXT NOT NULL, "
                    + DON_SDT + " TEXT NOT NULL, "
                    + DON_GHI_CHU + " TEXT, "
                    + DON_NGAY + " TEXT NOT NULL, "
                    + DON_GIO_BD + " TEXT NOT NULL, "
                    + DON_GIO_KT + " TEXT NOT NULL, "
                    + DON_DON_GIA + " INTEGER NOT NULL, "
                    + DON_TONG_TIEN + " INTEGER NOT NULL, "
                    + DON_TRANG_THAI + " TEXT NOT NULL DEFAULT '" + Constants.DON_CHO_XAC_NHAN + "' "
                    + "CHECK (" + DON_TRANG_THAI + " IN ('" + Constants.DON_CHO_XAC_NHAN + "','"
                    + Constants.DON_DA_XAC_NHAN + "','" + Constants.DON_HOAN_THANH + "','"
                    + Constants.DON_DA_HUY + "')), "
                    + DON_NGAY_TAO + " TEXT, "
                    + "CHECK (" + DON_GIO_KT + " > " + DON_GIO_BD + "))";

    /** Tăng tốc truy vấn kiểm tra trùng lịch (lọc theo sân + ngày). */
    private static final String SQL_TAO_INDEX =
            "CREATE INDEX idx_don_san_ngay ON " + TB_DON + "(" + DON_SAN_ID + ", " + DON_NGAY + ")";

    /** Lọc sân theo chủ sở hữu. */
    private static final String SQL_TAO_INDEX_SAN_TK =
            "CREATE INDEX IF NOT EXISTS idx_san_tai_khoan ON " + TB_SAN + "(" + SAN_TAI_KHOAN_ID + ")";

    private static DatabaseHelper instance;

    /** Luôn lấy DatabaseHelper qua hàm này (dùng chung 1 kết nối cho cả app). */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_TAO_BANG_SAN);
        db.execSQL(SQL_TAO_BANG_DON);
        db.execSQL(SQL_TAO_INDEX);
        db.execSQL(SQL_TAO_INDEX_SAN_TK);
        long quanLyId = taoBangTaiKhoan(db);
        themDuLieuMau(db, quanLyId);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // v1 -> v2: chỉ thêm bảng tài khoản, GIỮ NGUYÊN dữ liệu sân + đơn đang có
            taoBangTaiKhoan(db);
        }
        if (oldVersion < 3) {
            // v2 -> v3: sân cũ (chưa có chủ) giao hết cho tài khoản quản lý mặc định
            db.execSQL("ALTER TABLE " + TB_SAN + " ADD COLUMN " + SAN_TAI_KHOAN_ID + " INTEGER");
            db.execSQL(SQL_TAO_INDEX_SAN_TK);
            db.execSQL("UPDATE " + TB_SAN + " SET " + SAN_TAI_KHOAN_ID + " = (SELECT " + TK_ID
                    + " FROM " + TB_TAI_KHOAN + " WHERE " + TK_SDT + " = ?)", new Object[]{Constants.TK_MAC_DINH_SDT});
        }
    }

    /** Tạo bảng tai_khoan + 1 tài khoản quản lý mặc định để đăng nhập lần đầu. */
    /** @return id tài khoản quản lý mặc định */
    private long taoBangTaiKhoan(SQLiteDatabase db) {
        db.execSQL(SQL_TAO_BANG_TAI_KHOAN);
        String muoi = MatKhauUtils.taoMuoi();
        ContentValues v = new ContentValues();
        v.put(TK_HO_TEN, "Quản lý sân");
        v.put(TK_SDT, Constants.TK_MAC_DINH_SDT);
        v.put(TK_EMAIL, Constants.TK_MAC_DINH_EMAIL);
        v.put(TK_MAT_KHAU, MatKhauUtils.bam(Constants.TK_MAC_DINH_MAT_KHAU, muoi));
        v.put(TK_MUOI, muoi);
        v.put(TK_VAI_TRO, Constants.VAI_TRO_QUAN_LY);
        v.put(TK_NGAY_TAO, FormatUtils.thoiDiemHienTai());
        return db.insert(TB_TAI_KHOAN, null, v);
    }

    // =====================================================================
    // DỮ LIỆU MẪU – để mỗi người test phần của mình mà không cần chờ người khác
    // =====================================================================
    /** Dữ liệu mẫu thuộc tài khoản quản lý mặc định. Tài khoản đăng ký mới bắt đầu trống. */
    private void themDuLieuMau(SQLiteDatabase db, long chuSanId) {
        long s1 = themSan(db, chuSanId, "Sân bóng Thành Công 1", "Bóng đá mini", 300000,
                "12 Nguyễn Trãi, Thanh Xuân, Hà Nội", "Sân cỏ nhân tạo 7 người, có đèn chiếu sáng", Constants.SAN_HOAT_DONG);
        long s2 = themSan(db, chuSanId, "Sân bóng Thành Công 2", "Bóng đá mini", 250000,
                "12 Nguyễn Trãi, Thanh Xuân, Hà Nội", "Sân 5 người, có phòng thay đồ", Constants.SAN_HOAT_DONG);
        long s3 = themSan(db, chuSanId, "Cầu lông Hoà Bình", "Cầu lông", 80000,
                "45 Láng Hạ, Đống Đa, Hà Nội", "Sân trong nhà, sàn gỗ", Constants.SAN_HOAT_DONG);
        long s4 = themSan(db, chuSanId, "Tennis Mỹ Đình", "Tennis", 200000,
                "Đường Lê Đức Thọ, Nam Từ Liêm, Hà Nội", "Sân cứng tiêu chuẩn", Constants.SAN_HOAT_DONG);
        themSan(db, chuSanId, "Bóng rổ Cầu Giấy", "Bóng rổ", 150000,
                "88 Xuân Thuỷ, Cầu Giấy, Hà Nội", "Sân ngoài trời", Constants.SAN_BAO_TRI);
        themSan(db, chuSanId, "Pickleball Tây Hồ", "Pickleball", 120000,
                "20 Lạc Long Quân, Tây Hồ, Hà Nội", "2 sân, cho thuê vợt", Constants.SAN_HOAT_DONG);

        String homKia = FormatUtils.ngayCachHomNay(-2);
        String homQua = FormatUtils.ngayCachHomNay(-1);
        String homNay = FormatUtils.homNay();
        String ngayMai = FormatUtils.ngayCachHomNay(1);

        themDon(db, s1, "Nguyễn Văn An", "0912345678", "", homKia, "17:00", "19:00", 300000, Constants.DON_HOAN_THANH);
        themDon(db, s3, "Trần Thị Bình", "0987654321", "", homKia, "08:00", "09:30", 80000, Constants.DON_HOAN_THANH);
        themDon(db, s2, "Lê Minh Cường", "0901112233", "Khách quen", homQua, "18:00", "20:00", 250000, Constants.DON_HOAN_THANH);
        themDon(db, s4, "Phạm Thu Dung", "0934556677", "", homQua, "06:00", "07:00", 200000, Constants.DON_DA_HUY);
        themDon(db, s1, "Hoàng Văn Em", "0977889900", "", homNay, "19:00", "21:00", 300000, Constants.DON_DA_XAC_NHAN);
        themDon(db, s3, "Vũ Thị Giang", "0966554433", "", homNay, "15:00", "16:00", 80000, Constants.DON_CHO_XAC_NHAN);
        themDon(db, s1, "Đỗ Quang Huy", "0923456789", "Cần thêm áo bib", ngayMai, "17:30", "19:00", 300000, Constants.DON_CHO_XAC_NHAN);
        themDon(db, s4, "Bùi Ngọc Lan", "0945678123", "", ngayMai, "07:00", "09:00", 200000, Constants.DON_DA_XAC_NHAN);
    }

    private long themSan(SQLiteDatabase db, long chuSanId, String ten, String loai, long gia,
                         String diaChi, String moTa, String trangThai) {
        ContentValues v = new ContentValues();
        v.put(SAN_TEN, ten);
        v.put(SAN_LOAI, loai);
        v.put(SAN_GIA, gia);
        v.put(SAN_DIA_CHI, diaChi);
        v.put(SAN_MO_TA, moTa);
        v.put(SAN_TRANG_THAI, trangThai);
        v.put(SAN_NGAY_TAO, FormatUtils.thoiDiemHienTai());
        v.put(SAN_TAI_KHOAN_ID, chuSanId);
        return db.insert(TB_SAN, null, v);
    }

    private void themDon(SQLiteDatabase db, long sanId, String tenKhach, String sdt, String ghiChu,
                         String ngay, String gioBd, String gioKt, long donGia, String trangThai) {
        ContentValues v = new ContentValues();
        v.put(DON_SAN_ID, sanId);
        v.put(DON_TEN_KHACH, tenKhach);
        v.put(DON_SDT, sdt);
        v.put(DON_GHI_CHU, ghiChu);
        v.put(DON_NGAY, ngay);
        v.put(DON_GIO_BD, gioBd);
        v.put(DON_GIO_KT, gioKt);
        v.put(DON_DON_GIA, donGia);
        v.put(DON_TONG_TIEN, FormatUtils.tinhTongTien(donGia, gioBd, gioKt));
        v.put(DON_TRANG_THAI, trangThai);
        v.put(DON_NGAY_TAO, FormatUtils.thoiDiemHienTai());
        db.insert(TB_DON, null, v);
    }
}
