package vn.address.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import vn.address.admin.LegacyWard;
import vn.address.admin.WardRepository;
import vn.address.admin.WardSuccessor;

@RestController
@RequestMapping("/api/v1/legacy-wards")
public class LegacyWardController {
    private final WardRepository wards;

    public LegacyWardController(WardRepository wards) {
        this.wards = wards;
    }

    /** ambiguous = true nghĩa là chỉ biết phường cũ thì chưa đủ, cần thêm tên đường. */
    public record Conversion(LegacyWard old, List<WardSuccessor> successors, boolean ambiguous) {
    }

    @GetMapping
    public List<LegacyWard> search(@RequestParam String name) {
        return wards.findLegacyByName(name);
    }

    @GetMapping("/{code}/successors")
    public Conversion successors(@PathVariable String code) {
        LegacyWard ward = wards.findLegacyByCode(code).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không có xã/phường cũ mang mã " + code));
        List<WardSuccessor> successors = wards.findSuccessors(code);
        return new Conversion(ward, successors, successors.size() > 1);
    }
}
