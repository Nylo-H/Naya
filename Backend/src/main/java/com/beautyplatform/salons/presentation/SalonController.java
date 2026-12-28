package com.beautyplatform.salons.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.salons.application.SalonService;
import com.beautyplatform.salons.presentation.dto.CreateSalonRequest;
import com.beautyplatform.salons.presentation.dto.SalonResponse;
import com.beautyplatform.salons.presentation.dto.UpdateSalonRequest;
import com.beautyplatform.users.domain.User;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/salons")
public class SalonController {

    private final SalonService salonService;

    public SalonController(SalonService salonService) {
        this.salonService = salonService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SalonResponse>> create(
            @CurrentUser User user, @Valid @RequestBody CreateSalonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(salonService.create(user, request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SalonResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(salonService.getById(id)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<SalonResponse>>> list(Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(salonService.list(pageable)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<SalonResponse>>> getMySalons(@CurrentUser User user) {
        return ResponseEntity.ok(ApiResponse.success(salonService.getByOwner(user)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SalonResponse>> update(
            @CurrentUser User user, @PathVariable Long id, @Valid @RequestBody UpdateSalonRequest request) {
        return ResponseEntity.ok(ApiResponse.success(salonService.update(user, id, request)));
    }
}
