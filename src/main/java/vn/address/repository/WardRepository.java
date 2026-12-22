package vn.address.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import vn.address.domain.LegacyWard;

/** Tra cứu xã/phường cũ (trước 1/7/2025). */
@Repository
public class WardRepository {
    private static final String SELECT_LEGACY = """
            SELECT w.code, w.name, d.name AS district, p.name AS province
            FROM admin_unit w
            JOIN admin_unit d ON d.id = w.parent_id
            JOIN admin_unit p ON p.id = d.parent_id
            WHERE w.era = 'OLD' AND w.level = 'WARD'
            """;

    private final JdbcClient jdbc;

    public WardRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<LegacyWard> findLegacyByCode(String code) {
        return jdbc.sql(SELECT_LEGACY + " AND w.code = :code")
                .param("code", code)
                .query(LegacyWard.class)
                .optional();
    }

    /** Tên phường trùng nhau rất nhiều (Phường 1, Tân Định...), nên kết quả là danh sách. */
    public List<LegacyWard> findLegacyByNormalizedName(String normalizedName) {
        return jdbc.sql(SELECT_LEGACY + " AND w.name_normalized = :name ORDER BY w.code LIMIT 100")
                .param("name", normalizedName)
                .query(LegacyWard.class)
                .list();
    }
}
