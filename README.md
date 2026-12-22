# VN Address API

API chuẩn hoá địa chỉ Việt Nam và chuyển từ đơn vị hành chính cũ (trước 1/7/2025) sang mới.

**Trạng thái:** tuần 1. Đã có schema, nạp dữ liệu, bước chuẩn hoá văn bản và tra cứu phường cũ sang mới.
Dữ liệu mẫu mới có Quận 1, TP.HCM (10 phường cũ, 4 phường mới).

## Chạy thử

Cần JDK 21 và Maven. Không cần cài PostgreSQL: lệnh này dùng bản nhúng, dữ liệu mất khi tắt.

```
mvn spring-boot:test-run
```

- http://localhost:8080/api/v1/legacy-wards?name=da+kao
- http://localhost:8080/api/v1/legacy-wards/26737/successors

Chạy test: `mvn test`

Chạy với PostgreSQL thật: đặt `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` rồi `mvn spring-boot:run`.

## Cấu trúc

Kiến trúc 3 lớp, gọi một chiều **Controller → Service → Repository**:

```
vn/address/
├── controller/   Nhận request, trả response. Không chứa logic, không gọi DB.
├── service/      Logic nghiệp vụ và transaction.
├── repository/   Truy vấn SQL (JdbcClient). Không chứa logic.
├── dto/          Dữ liệu trả ra API.
├── domain/       Kiểu dữ liệu nghiệp vụ: Era, Level, LegacyWard, WardSuccessor.
├── exception/    Exception và GlobalExceptionHandler (lỗi theo RFC 9457).
├── config/       Nạp dữ liệu khi khởi động.
└── util/         Chuẩn hoá văn bản tiếng Việt.
```

Test service dùng Mockito, không cần DB. Test controller và import chạy với PostgreSQL nhúng.

## Quyết định thiết kế

- **Khoá là `(era, level, code)`, không phải `code`.** Mã được dùng lại: `26737` là phường Đa Kao
  trước sáp nhập nhưng là phường Tân Định sau đó.
- **Ánh xạ cũ sang mới là nhiều-nhiều.** Đa Kao bị chia cho Tân Định và Sài Gòn, nên API trả về mọi
  phương án kèm `ambiguous: true` thay vì đoán.
- **Nạp dữ liệu trong một transaction.** File lỗi thì rollback toàn bộ. Cờ `is_partial` được kiểm tra
  với số phường mới để phát hiện dòng bị sót.

## Dữ liệu

| File | Nội dung |
|---|---|
| `admin_units.csv` | Tỉnh, huyện, xã của cả hai thời kỳ (`OLD`, `NEW`) |
| `ward_mappings.csv` | Xã cũ sang xã mới, kèm văn bản căn cứ |

Dùng bộ dữ liệu khác bằng `DATASET_LOCATION=file:/duong/dan/`. Import cập nhật hoặc thêm đơn vị
và thay toàn bộ ánh xạ; đơn vị đã bỏ khỏi CSV không bị xoá khỏi DB.

Mẫu Quận 1 lấy từ [provinces.open-api.vn](https://provinces.open-api.vn), căn cứ Nghị quyết
1685/NQ-UBTVQH15. Cần đối chiếu với văn bản gốc trước khi dùng thật.

## Tiếp theo

1. Nạp toàn bộ TP.HCM và đối chiếu ngẫu nhiên 50 dòng với nghị quyết.
2. Tách địa chỉ tự do thành số nhà, đường, phường, quận, tỉnh.
3. So khớp mờ cho tên sai chính tả, kèm độ tin cậy.
4. Dùng tên đường (OpenStreetMap) để chọn khi phường cũ bị chia.
