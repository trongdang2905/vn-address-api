package vn.address.dataset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty("address.dataset.import-on-startup")
class DatasetStartupImport implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DatasetStartupImport.class);

    private final DatasetImporter importer;
    private final String location;

    DatasetStartupImport(DatasetImporter importer, @Value("${address.dataset.location}") String location) {
        this.importer = importer;
        this.location = location;
    }

    @Override
    public void run(ApplicationArguments args) {
        DatasetImporter.Result result = importer.importFrom(location);
        log.info("Imported {} admin units and {} ward mappings from {}", result.units(), result.mappings(), location);
    }
}
