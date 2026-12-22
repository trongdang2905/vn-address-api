package vn.address.dataset;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.address.admin.Era;
import vn.address.admin.Level;
import vn.address.text.VietnameseText;

/** Nạp dữ liệu từ CSV. Chạy lại nhiều lần vẫn an toàn; có lỗi thì rollback toàn bộ. */
@Component
public class DatasetImporter {
    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setHeader().setSkipHeaderRecord(true).setTrim(true).get();

    private final JdbcClient jdbc;
    private final ResourceLoader resources;

    public DatasetImporter(JdbcClient jdbc, ResourceLoader resources) {
        this.jdbc = jdbc;
        this.resources = resources;
    }

    public record Result(int units, int mappings) {
    }

    @Transactional
    public Result importFrom(String location) {
        String base = location.endsWith("/") ? location : location + "/";
        List<CSVRecord> units = read(base + "admin_units.csv");
        List<CSVRecord> mappings = read(base + "ward_mappings.csv");
        checkPartialFlags(mappings);

        // Nạp cấp cha trước cấp con, không phụ thuộc thứ tự dòng trong file.
        units.stream()
                .sorted(Comparator.comparing(row -> Level.valueOf(row.get("level"))))
                .forEach(this::upsertUnit);

        jdbc.sql("DELETE FROM ward_mapping").update();
        mappings.forEach(this::insertMapping);
        return new Result(units.size(), mappings.size());
    }

    private void upsertUnit(CSVRecord row) {
        Era era = Era.valueOf(row.get("era"));
        Level level = Level.valueOf(row.get("level"));
        Level parentLevel = level.parentIn(era);
        Long parentId = parentLevel == null ? null : unitId(era, parentLevel, row.get("parent_code"));

        jdbc.sql("""
                        INSERT INTO admin_unit (era, level, code, name, name_normalized, parent_id)
                        VALUES (:era, :level, :code, :name, :normalized, :parentId)
                        ON CONFLICT (era, level, code) DO UPDATE
                        SET name = excluded.name,
                            name_normalized = excluded.name_normalized,
                            parent_id = excluded.parent_id
                        """)
                .param("era", era.name())
                .param("level", level.name())
                .param("code", row.get("code"))
                .param("name", row.get("name"))
                .param("normalized", VietnameseText.normalize(row.get("name")))
                .param("parentId", parentId, java.sql.Types.BIGINT)
                .update();
    }

    private void insertMapping(CSVRecord row) {
        jdbc.sql("""
                        INSERT INTO ward_mapping (old_ward_id, new_ward_id, is_partial, source)
                        VALUES (:oldId, :newId, :partial, :source)
                        """)
                .param("oldId", unitId(Era.OLD, Level.WARD, row.get("old_ward_code")))
                .param("newId", unitId(Era.NEW, Level.WARD, row.get("new_ward_code")))
                .param("partial", isPartial(row))
                .param("source", row.get("source"))
                .update();
    }

    private long unitId(Era era, Level level, String code) {
        return jdbc.sql("SELECT id FROM admin_unit WHERE era = :era AND level = :level AND code = :code")
                .param("era", era.name())
                .param("level", level.name())
                .param("code", code)
                .query(Long.class)
                .optional()
                .orElseThrow(() -> new DatasetException(
                        "Không tìm thấy đơn vị %s %s mã '%s'".formatted(era, level, code)));
    }

    /**
     * Phường cũ nhập "một phần" thì phải có từ hai phường mới trở lên, và ngược lại.
     * Sai quy tắc này thường là do bóc tách nghị quyết bị sót dòng.
     */
    private static void checkPartialFlags(List<CSVRecord> mappings) {
        Map<String, List<CSVRecord>> byOldWard = mappings.stream()
                .collect(Collectors.groupingBy(row -> row.get("old_ward_code")));
        byOldWard.forEach((code, rows) -> {
            boolean split = rows.size() > 1;
            if (rows.stream().anyMatch(row -> isPartial(row) != split)) {
                throw new DatasetException("Phường cũ %s có %d phường mới nhưng cờ is_partial không khớp"
                        .formatted(code, rows.size()));
            }
        });
    }

    private static boolean isPartial(CSVRecord row) {
        return switch (row.get("is_partial")) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new DatasetException("is_partial phải là true hoặc false, dòng " + row.getRecordNumber());
        };
    }

    private List<CSVRecord> read(String location) {
        Resource resource = resources.getResource(location);
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVParser.parse(reader, FORMAT)) {
            return parser.getRecords();
        } catch (IOException e) {
            throw new DatasetException("Không đọc được " + location, e);
        }
    }
}
