package vn.address.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.address.dto.ConversionResponse;
import vn.address.dto.LegacyWardResponse;
import vn.address.service.WardConversionService;

@RestController
@RequestMapping("/api/v1/legacy-wards")
public class LegacyWardController {
    private final WardConversionService conversionService;

    public LegacyWardController(WardConversionService conversionService) {
        this.conversionService = conversionService;
    }

    @GetMapping
    public List<LegacyWardResponse> search(@RequestParam String name) {
        return conversionService.searchLegacy(name);
    }

    @GetMapping("/{code}/successors")
    public ConversionResponse successors(@PathVariable String code) {
        return conversionService.convert(code);
    }
}
