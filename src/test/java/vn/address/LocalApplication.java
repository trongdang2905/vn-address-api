package vn.address;

import org.springframework.boot.SpringApplication;

/** Chạy app với PostgreSQL nhúng: mvn spring-boot:test-run. Dữ liệu mất khi tắt. */
public class LocalApplication {
    public static void main(String[] args) {
        SpringApplication.from(VnAddressApplication::main).with(EmbeddedPostgresConfig.class).run(args);
    }
}
