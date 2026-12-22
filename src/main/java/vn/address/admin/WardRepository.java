package vn.address.admin;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import vn.address.text.VietnameseText;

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
    public List<LegacyWard> findLegacyByName(String name) {
        return jdbc.sql(SELECT_LEGACY + " AND w.name_normalized = :name ORDER BY w.code LIMIT 100")
                .param("name", VietnameseText.normalize(name))
                .query(LegacyWard.class)
                .list();
    }

    public List<WardSuccessor> findSuccessors(String legacyCode) {
        return jdbc.sql("""
                        SELECT n.code, n.name, p.name AS province, m.is_partial AS partial, m.source
                        FROM ward_mapping m
                        JOIN admin_unit o ON o.id = m.old_ward_id
                        JOIN admin_unit n ON n.id = m.new_ward_id
                        JOIN admin_unit p ON p.id = n.parent_id
                        WHERE o.era = 'OLD' AND o.level = 'WARD' AND o.code = :code
                        ORDER BY n.code
                        """)
                .param("code", legacyCode)
                .query(WardSuccessor.class)
                .list();
    }
}
