package vn.address.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.address.exception.DatasetException;
import vn.address.EmbeddedPostgresConfig;

@SpringBootTest
@Import(EmbeddedPostgresConfig.class)
class DatasetImportServiceTest {
    private static final String UNITS = """
            era,level,code,name,parent_code
            OLD,WARD,00001,Phường Thử,001
            OLD,DISTRICT,001,Quận Thử,01
            OLD,PROVINCE,01,Tỉnh Thử,
            NEW,PROVINCE,01,Tỉnh Thử,
            NEW,WARD,00001,Phường Mới,01
            """;

    @Autowired
    DatasetImportService importer;
    @Autowired
    JdbcClient jdbc;
    @TempDir
    Path dir;

    @Test
    void importingTwiceDoesNotDuplicate() {
        importer.importFrom("classpath:dataset/");
        long units = count("admin_unit");
        importer.importFrom("classpath:dataset/");

        assertThat(count("admin_unit")).isEqualTo(units);
        assertThat(count("ward_mapping")).isEqualTo(13);
    }

    @Test
    void rejectsPartialWardWithSingleSuccessor() throws IOException {
        assertThatThrownBy(() -> importer.importFrom(dataset("00001,00001,true,test")))
                .isInstanceOf(DatasetException.class).hasMessageContaining("is_partial");
    }

    @Test
    void failedImportRollsBackEverything() throws IOException {
        importer.importFrom("classpath:dataset/");
        String broken = dataset("00001,88888,false,test");

        assertThatThrownBy(() -> importer.importFrom(broken))
                .isInstanceOf(DatasetException.class).hasMessageContaining("88888");
        assertThat(count("ward_mapping")).isEqualTo(13);
        assertThat(jdbc.sql("SELECT count(*) FROM admin_unit WHERE name = 'Tỉnh Thử'")
                .query(Long.class).single()).isZero();
    }

    private String dataset(String mapping) throws IOException {
        Files.writeString(dir.resolve("admin_units.csv"), UNITS);
        Files.writeString(dir.resolve("ward_mappings.csv"),
                "old_ward_code,new_ward_code,is_partial,source\n" + mapping + "\n");
        return dir.toUri().toString();
    }

    private long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }
}
