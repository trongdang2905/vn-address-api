package vn.address.controller;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import vn.address.EmbeddedPostgresConfig;

@SpringBootTest
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfig.class)
class LegacyWardApiTest {
    @Autowired
    MockMvc mvc;

    @Test
    void wholeWardHasOneSuccessor() throws Exception {
        mvc.perform(get("/api/v1/legacy-wards/26740/successors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.old.name").value("Phường Bến Nghé"))
                .andExpect(jsonPath("$.old.district").value("Quận 1"))
                .andExpect(jsonPath("$.ambiguous").value(false))
                .andExpect(jsonPath("$.successors[*].name").value(contains("Phường Sài Gòn")));
    }

    /** 26737 là Đa Kao ở thời kỳ cũ nhưng là Tân Định ở thời kỳ mới. */
    @Test
    void splitWardIsAmbiguousAndReusedCodeIsNotConfused() throws Exception {
        mvc.perform(get("/api/v1/legacy-wards/26737/successors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.old.name").value("Phường Đa Kao"))
                .andExpect(jsonPath("$.ambiguous").value(true))
                .andExpect(jsonPath("$.successors[*].name").value(contains("Phường Tân Định", "Phường Sài Gòn")));
    }

    @Test
    void searchIgnoresAccentsAndAbbreviations() throws Exception {
        mvc.perform(get("/api/v1/legacy-wards").param("name", "p. da kao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code").value(contains("26737")));
    }

    @Test
    void unknownCodeIs404() throws Exception {
        mvc.perform(get("/api/v1/legacy-wards/99999/successors")).andExpect(status().isNotFound());
    }
}
