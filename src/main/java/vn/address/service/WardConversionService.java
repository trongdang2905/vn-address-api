package vn.address.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.address.domain.LegacyWard;
import vn.address.dto.ConversionResponse;
import vn.address.dto.LegacyWardResponse;
import vn.address.dto.WardSuccessorResponse;
import vn.address.exception.NotFoundException;
import vn.address.repository.WardMappingRepository;
import vn.address.repository.WardRepository;
import vn.address.util.VietnameseText;

@Service
public class WardConversionService {
    private final WardRepository wards;
    private final WardMappingRepository mappings;

    public WardConversionService(WardRepository wards, WardMappingRepository mappings) {
        this.wards = wards;
        this.mappings = mappings;
    }

    public List<LegacyWardResponse> searchLegacy(String name) {
        return wards.findLegacyByNormalizedName(VietnameseText.normalize(name)).stream()
                .map(LegacyWardResponse::from)
                .toList();
    }

    /** Phường cũ bị chia cho nhiều phường mới thì trả về tất cả và đánh dấu ambiguous, không đoán. */
    @Transactional(readOnly = true)
    public ConversionResponse convert(String legacyCode) {
        LegacyWard ward = wards.findLegacyByCode(legacyCode).orElseThrow(() ->
                new NotFoundException("Không có xã/phường cũ mang mã " + legacyCode));
        List<WardSuccessorResponse> successors = mappings.findSuccessors(legacyCode).stream()
                .map(WardSuccessorResponse::from)
                .toList();
        return new ConversionResponse(LegacyWardResponse.from(ward), successors, successors.size() > 1);
    }
}
