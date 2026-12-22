package vn.address.domain;

/** Một xã/phường mới nhận lại toàn bộ hoặc một phần (partial) của xã/phường cũ. */
public record WardSuccessor(String code, String name, String province, boolean partial, String source) {
}
