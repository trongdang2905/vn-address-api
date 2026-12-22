package vn.address.repository;

import java.sql.Types;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import vn.address.domain.Era;
import vn.address.domain.Level;

/** Ghi và tra id đơn vị hành chính, dùng khi nạp dữ liệu. */
@Repository
public class AdminUnitRepository {
    private final JdbcClient jdbc;

    public AdminUnitRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> findId(Era era, Level level, String code) {
        return jdbc.sql("SELECT id FROM admin_unit WHERE era = :era AND level = :level AND code = :code")
                .param("era", era.name())
                .param("level", level.name())
                .param("code", code)
                .query(Long.class)
                .optional();
    }

    /** Thêm mới, hoặc cập nhật tên và cấp cha nếu (era, level, code) đã có. */
    public void upsert(Era era, Level level, String code, String name, String normalizedName, Long parentId) {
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
                .param("code", code)
                .param("name", name)
                .param("normalized", normalizedName)
                .param("parentId", parentId, Types.BIGINT)
                .update();
    }
}
