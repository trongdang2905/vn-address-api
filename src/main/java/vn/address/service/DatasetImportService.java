package vn.address.service;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.address.domain.Era;
import vn.address.domain.Level;
import vn.address.dto.ImportResult;
import vn.address.exception.DatasetException;
import vn.address.repository.AdminUnitRepository;
import vn.address.repository.WardMappingRepository;
import vn.address.util.VietnameseText;

/** Nạp dữ liệu từ CSV. Chạy lại nhiều lần vẫn an toàn; có lỗi thì rollback toàn bộ. */
@Service
public class DatasetImportService {
    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setHeader().setSkipHeaderRecord(true).setTrim(true).get();

    private final AdminUnitRepository units;
    private final WardMappingRepository mappings;
    private final ResourceLoader resources;

    public DatasetImportService(AdminUnitRepository units, WardMappingRepository mappings,
                                ResourceLoader resources) {
        this.units = units;
        this.mappings = mappings;
        this.resources = resources;
    }

    @Transactional
    public ImportResult importFrom(String location) {
        String base = location.endsWith("/") ? location : location + "/";
        List<CSVRecord> unitRows = read(base + "admin_units.csv");
        List<CSVRecord> mappingRows = read(base + "ward_mappings.csv");
        checkPartialFlags(mappingRows);

        // Nạp cấp cha trước cấp con, không phụ thuộc thứ tự dòng trong file.
        unitRows.stream()
                .sorted(Comparator.comparing(row -> Level.valueOf(row.get("level"))))
                .forEach(this::importUnit);

        mappings.deleteAll();
        mappingRows.forEach(this::importMapping);
        return new ImportResult(unitRows.size(), mappingRows.size());
    }

    private void importUnit(CSVRecord row) {
        Era era = Era.valueOf(row.get("era"));
        Level level = Level.valueOf(row.get("level"));
        Level parentLevel = level.parentIn(era);
        Long parentId = parentLevel == null ? null : unitId(era, parentLevel, row.get("parent_code"));
        String name = row.get("name");
        units.upsert(era, level, row.get("code"), name, VietnameseText.normalize(name), parentId);
    }

    private void importMapping(CSVRecord row) {
        mappings.insert(
                unitId(Era.OLD, Level.WARD, row.get("old_ward_code")),
                unitId(Era.NEW, Level.WARD, row.get("new_ward_code")),
                isPartial(row),
                row.get("source"));
    }

    private long unitId(Era era, Level level, String code) {
        return units.findId(era, level, code).orElseThrow(() -> new DatasetException(
                "Không tìm thấy đơn vị %s %s mã '%s'".formatted(era, level, code)));
    }

    /**
     * Phường cũ nhập "một phần" thì phải có từ hai phường mới trở lên, và ngược lại.
     * Sai quy tắc này thường là do bóc tách nghị quyết bị sót dòng.
     */
    private static void checkPartialFlags(List<CSVRecord> rows) {
        Map<String, List<CSVRecord>> byOldWard = rows.stream()
                .collect(Collectors.groupingBy(row -> row.get("old_ward_code")));
        byOldWard.forEach((code, group) -> {
            boolean split = group.size() > 1;
            if (group.stream().anyMatch(row -> isPartial(row) != split)) {
                throw new DatasetException("Phường cũ %s có %d phường mới nhưng cờ is_partial không khớp"
                        .formatted(code, group.size()));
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
