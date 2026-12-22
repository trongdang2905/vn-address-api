package vn.address.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.address.domain.LegacyWard;
import vn.address.domain.WardSuccessor;
import vn.address.dto.ConversionResponse;
import vn.address.dto.WardSuccessorResponse;
import vn.address.exception.NotFoundException;
import vn.address.repository.WardMappingRepository;
import vn.address.repository.WardRepository;

/** Test logic nghiệp vụ, không cần web hay database. */
@ExtendWith(MockitoExtension.class)
class WardConversionServiceTest {
    private static final String HCM = "Thành phố Hồ Chí Minh";
    private static final String SOURCE = "1685/NQ-UBTVQH15";

    @Mock
    WardRepository wards;
    @Mock
    WardMappingRepository mappings;
    @InjectMocks
    WardConversionService service;

    @Test
    void wardSplitIntoSeveralIsAmbiguous() {
        when(wards.findLegacyByCode("26737"))
                .thenReturn(Optional.of(new LegacyWard("26737", "Phường Đa Kao", "Quận 1", HCM)));
        when(mappings.findSuccessors("26737")).thenReturn(List.of(
                new WardSuccessor("26737", "Phường Tân Định", HCM, true, SOURCE),
                new WardSuccessor("26740", "Phường Sài Gòn", HCM, true, SOURCE)));

        ConversionResponse result = service.convert("26737");

        assertThat(result.ambiguous()).isTrue();
        assertThat(result.old().name()).isEqualTo("Phường Đa Kao");
        assertThat(result.successors()).extracting(WardSuccessorResponse::name)
                .containsExactly("Phường Tân Định", "Phường Sài Gòn");
    }

    @Test
    void wholeWardIsNotAmbiguous() {
        when(wards.findLegacyByCode("26740"))
                .thenReturn(Optional.of(new LegacyWard("26740", "Phường Bến Nghé", "Quận 1", HCM)));
        when(mappings.findSuccessors("26740"))
                .thenReturn(List.of(new WardSuccessor("26740", "Phường Sài Gòn", HCM, false, SOURCE)));

        ConversionResponse result = service.convert("26740");

        assertThat(result.ambiguous()).isFalse();
        assertThat(result.successors()).singleElement().extracting(WardSuccessorResponse::partial).isEqualTo(false);
    }

    @Test
    void unknownCodeThrowsNotFoundWithoutLookingUpMappings() {
        when(wards.findLegacyByCode("99999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.convert("99999"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99999");
        verifyNoInteractions(mappings);
    }

    @Test
    void searchNormalizesNameBeforeQuerying() {
        service.searchLegacy("P. Đa Kao");

        verify(wards).findLegacyByNormalizedName("phuong da kao");
    }
}
