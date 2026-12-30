package com.zhiji.gradeflow.controller;

import com.zhiji.gradeflow.common.ApiResponse;
import com.zhiji.gradeflow.service.MetaService;
import com.zhiji.gradeflow.vo.MetaOptions;
import com.zhiji.gradeflow.vo.RegistrationOptions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MetaController {
    private final MetaService metaService;

    public MetaController(MetaService metaService) {
        this.metaService = metaService;
    }

    @GetMapping("/public/registration-options")
    public ApiResponse<RegistrationOptions> registrationOptions() {
        return ApiResponse.ok(metaService.registrationOptions());
    }

    @GetMapping("/meta/options")
    public ApiResponse<MetaOptions> options() {
        return ApiResponse.ok(metaService.options());
    }
}
