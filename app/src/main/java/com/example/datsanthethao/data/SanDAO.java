package com.example.datsanthethao.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.datsanthethao.common.Constants;
import com.example.datsanthethao.common.FormatUtils;
import com.example.datsanthethao.model.San;

import java.util.ArrayList;
import java.util.List;

import static com.example.datsanthethao.data.DatabaseHelper.*;

/**
 * NGƯỜI 1 – Truy vấn bảng "san".
 * Người 2 chỉ GỌI layDangHoatDong() / layTheoId(), không sửa file này.
 */
public class SanDAO {

    public static final int XOA_THAT_BAI = 0;
    /** Sân chưa có đơn nào -> xoá hẳn khỏi bảng. */
    public static final int XOA_HAN = 1;
    /** Sân đã có đơn -> không xoá được (sẽ làm hỏng đơn cũ), chuyển sang "ngừng hoạt động". */
    public static final int XOA_MEM = 2;

    private final DatabaseHelper dbHelper;

    public SanDAO(Context context) {
        dbHelper = DatabaseHelper.getInstance(context);
    }

    /** Tất cả sân còn quản lý (bỏ sân đã ngừng hoạt động). */
    public List<San> layTatCa() {
        return timKiem(null, null);
    }

    /** Sân đang hoạt động – Người 2 dùng cho Spinner chọn sân. */
    public List<San> layDangHoatDong() {
        return truyVan(SAN_TRANG_THAI + " = ?", new String[]{Constants.SAN_HOAT_DONG});
    }

    /**
     * Tìm sân theo tên/địa chỉ và loại sân.
     * @param tuKhoa  null hoặc "" = không lọc
     * @param loaiSan null = tất cả loại
     */
    public List<San> timKiem(String tuKhoa, String loaiSan) {
        StringBuilder where = new StringBuilder(SAN_TRANG_THAI + " != ?");
        List<String> args = new ArrayList<>();
        args.add(Constants.SAN_NGUNG);
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            where.append(" AND (").append(SAN_TEN).append(" LIKE ? OR ").append(SAN_DIA_CHI).append(" LIKE ?)");
            args.add("%" + tuKhoa.trim() + "%");
            args.add("%" + tuKhoa.trim() + "%");
        }
        if (loaiSan != null) {
            where.append(" AND ").append(SAN_LOAI).append(" = ?");
            args.add(loaiSan);
        }
        return truyVan(where.toString(), args.toArray(new String[0]));
    }

    public San layTheoId(long id) {
        List<San> ds = truyVan(SAN_ID + " = ?", new String[]{String.valueOf(id)});
        return ds.isEmpty() ? null : ds.get(0);
    }

    /** @return id sân mới, -1 nếu lỗi. */
    public long them(San san) {
        ContentValues v = toValues(san);
        v.put(SAN_NGAY_TAO, FormatUtils.thoiDiemHienTai());
        long id = dbHelper.getWritableDatabase().insert(TB_SAN, null, v);
        san.setId(id);
        return id;
    }

    public boolean capNhat(San san) {
        return dbHelper.getWritableDatabase().update(TB_SAN, toValues(san),
                SAN_ID + " = ?", new String[]{String.valueOf(san.getId())}) > 0;
    }

    /** @return XOA_HAN, XOA_MEM hoặc XOA_THAT_BAI */
    public int xoa(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String[] args = {String.valueOf(id)};
        boolean coDon;
        try (Cursor c = db.rawQuery("SELECT 1 FROM " + TB_DON + " WHERE " + DON_SAN_ID + " = ? LIMIT 1", args)) {
            coDon = c.moveToFirst();
        }
        if (coDon) {
            ContentValues v = new ContentValues();
            v.put(SAN_TRANG_THAI, Constants.SAN_NGUNG);
            return db.update(TB_SAN, v, SAN_ID + " = ?", args) > 0 ? XOA_MEM : XOA_THAT_BAI;
        }
        return db.delete(TB_SAN, SAN_ID + " = ?", args) > 0 ? XOA_HAN : XOA_THAT_BAI;
    }

    /** Số sân còn quản lý – dùng cho Trang chủ. */
    public int demSoSan() {
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TB_SAN + " WHERE " + SAN_TRANG_THAI + " != ?",
                new String[]{Constants.SAN_NGUNG})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    // ===== nội bộ =====
    private List<San> truyVan(String where, String[] args) {
        List<San> ds = new ArrayList<>();
        try (Cursor c = dbHelper.getReadableDatabase().query(TB_SAN, null, where, args,
                null, null, SAN_TEN + " COLLATE NOCASE")) {
            while (c.moveToNext()) {
                ds.add(docSan(c));
            }
        }
        return ds;
    }

    private static ContentValues toValues(San s) {
        ContentValues v = new ContentValues();
        v.put(SAN_TEN, s.getTenSan());
        v.put(SAN_LOAI, s.getLoaiSan());
        v.put(SAN_GIA, s.getGiaThue());
        v.put(SAN_DIA_CHI, s.getDiaChi());
        v.put(SAN_MO_TA, s.getMoTa());
        v.put(SAN_TRANG_THAI, s.getTrangThai() == null ? Constants.SAN_HOAT_DONG : s.getTrangThai());
        return v;
    }

    private static San docSan(Cursor c) {
        San s = new San();
        s.setId(c.getLong(c.getColumnIndexOrThrow(SAN_ID)));
        s.setTenSan(c.getString(c.getColumnIndexOrThrow(SAN_TEN)));
        s.setLoaiSan(c.getString(c.getColumnIndexOrThrow(SAN_LOAI)));
        s.setGiaThue(c.getLong(c.getColumnIndexOrThrow(SAN_GIA)));
        s.setDiaChi(c.getString(c.getColumnIndexOrThrow(SAN_DIA_CHI)));
        s.setMoTa(c.getString(c.getColumnIndexOrThrow(SAN_MO_TA)));
        s.setTrangThai(c.getString(c.getColumnIndexOrThrow(SAN_TRANG_THAI)));
        s.setNgayTao(c.getString(c.getColumnIndexOrThrow(SAN_NGAY_TAO)));
        return s;
    }
}
