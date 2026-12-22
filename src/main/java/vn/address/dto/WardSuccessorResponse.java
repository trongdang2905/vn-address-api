package vn.address.dto;

import vn.address.domain.WardSuccessor;

public record WardSuccessorResponse(String code, String name, String province, boolean partial, String source) {
    public static WardSuccessorResponse from(WardSuccessor successor) {
        return new WardSuccessorResponse(successor.code(), successor.name(), successor.province(),
                successor.partial(), successor.source());
    }
}
