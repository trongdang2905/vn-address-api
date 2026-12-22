package vn.address.dto;

import java.util.List;

/** ambiguous = true nghĩa là chỉ biết phường cũ thì chưa đủ, cần thêm tên đường. */
public record ConversionResponse(LegacyWardResponse old, List<WardSuccessorResponse> successors, boolean ambiguous) {
}
