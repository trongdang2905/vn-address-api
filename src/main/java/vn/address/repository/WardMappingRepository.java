package vn.address.repository;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import vn.address.domain.WardSuccessor;

/** Bảng ánh xạ xã/phường cũ sang mới. */
@Repository
public class WardMappingRepository {
    private final JdbcClient jdbc;

    public WardMappingRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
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

    public void deleteAll() {
        jdbc.sql("DELETE FROM ward_mapping").update();
    }

    public void insert(long oldWardId, long newWardId, boolean partial, String source) {
        jdbc.sql("""
                        INSERT INTO ward_mapping (old_ward_id, new_ward_id, is_partial, source)
                        VALUES (:oldId, :newId, :partial, :source)
                        """)
                .param("oldId", oldWardId)
                .param("newId", newWardId)
                .param("partial", partial)
                .param("source", source)
                .update();
    }
}
