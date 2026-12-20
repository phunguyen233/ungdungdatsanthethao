# Ứng dụng Đặt Sân Thể Thao

Android · Java · SQLite · Material 3 · minSdk 24 — đồ án nhóm 3 người.

Đăng nhập thử: **0123456789** / **123456** (hoặc tự đăng ký tài khoản mới ngay trong app).

| Tài liệu | Nội dung |
|---|---|
| [PHAN_CONG.md](PHAN_CONG.md) | Ai làm gì, file chung, cấu trúc CSDL, quy tắc nghiệp vụ, quy trình Git |
| [CONG_VIEC.md](CONG_VIEC.md) | Checklist chi tiết từng người (đánh `[x]` khi xong) |

## Bắt đầu nhanh

```bash
git clone <link-repo>
cd ungdungdatsanthethao
git checkout nguoi1-quanlysan   # Người 1
git checkout nguoi2-datsan      # Người 2
```

Mở bằng Android Studio → **File → Open** → chọn thư mục dự án → đợi Gradle sync → Run ▶.
Trong code, việc cần làm đều có ghi `// TODO (Người X)` (xem tại **View → Tool Windows → TODO**).

## Quy tắc

1. Chỉ sửa file của mình. File chung (`DatabaseHelper`, `model/*`, `common/*`, `AndroidManifest.xml`, `colors/styles/themes.xml`) → nhắn Người 3 trước.
2. Mỗi buổi trước khi làm: `git pull origin main` vào nhánh của mình.
3. Xong một màn hình → mở **Pull Request vào `main`** → Người 3 xem và gộp.
