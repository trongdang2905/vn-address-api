package vn.address.dto;

import vn.address.domain.LegacyWard;

public record LegacyWardResponse(String code, String name, String district, String province) {
    public static LegacyWardResponse from(LegacyWard ward) {
        return new LegacyWardResponse(ward.code(), ward.name(), ward.district(), ward.province());
    }
}
