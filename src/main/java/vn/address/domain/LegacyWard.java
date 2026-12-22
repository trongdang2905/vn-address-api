package vn.address.domain;

/** Xã/phường trước 1/7/2025, kèm quận/huyện và tỉnh của nó. */
public record LegacyWard(String code, String name, String district, String province) {
}
