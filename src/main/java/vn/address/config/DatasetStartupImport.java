package vn.address.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import vn.address.dto.ImportResult;
import vn.address.service.DatasetImportService;

/** Nạp dữ liệu khi app khởi động, bật/tắt bằng address.dataset.import-on-startup. */
@Component
@ConditionalOnProperty("address.dataset.import-on-startup")
class DatasetStartupImport implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DatasetStartupImport.class);

    private final DatasetImportService importService;
    private final String location;

    DatasetStartupImport(DatasetImportService importService,
                         @Value("${address.dataset.location}") String location) {
        this.importService = importService;
        this.location = location;
    }

    @Override
    public void run(ApplicationArguments args) {
        ImportResult result = importService.importFrom(location);
        log.info("Imported {} admin units and {} ward mappings from {}", result.units(), result.mappings(), location);
    }
}
