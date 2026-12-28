package com.beautyplatform.salons.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.salons.application.SalonMemberService;
import com.beautyplatform.salons.presentation.dto.AddMemberRequest;
import com.beautyplatform.salons.presentation.dto.SalonMemberResponse;
import com.beautyplatform.salons.presentation.dto.UpdateMemberRoleRequest;
import com.beautyplatform.users.domain.User;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/salons/{salonId}/members")
public class SalonMemberController {

    private final SalonMemberService memberService;

    public SalonMemberController(SalonMemberService memberService) {
        this.memberService = memberService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SalonMemberResponse>> addMember(
            @CurrentUser User user, @PathVariable Long salonId,
            @Valid @RequestBody AddMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(memberService.addMember(user, salonId, request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SalonMemberResponse>>> getMembers(@PathVariable Long salonId) {
        return ResponseEntity.ok(ApiResponse.success(memberService.getMembers(salonId)));
    }

    @PatchMapping("/{memberId}/role")
    public ResponseEntity<ApiResponse<SalonMemberResponse>> updateRole(
            @CurrentUser User user, @PathVariable Long salonId, @PathVariable Long memberId,
            @Valid @RequestBody UpdateMemberRoleRequest request) {
        return ResponseEntity.ok(ApiResponse.success(memberService.updateRole(user, salonId, memberId, request)));
    }

    @DeleteMapping("/{memberId}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @CurrentUser User user, @PathVariable Long salonId, @PathVariable Long memberId) {
        memberService.removeMember(user, salonId, memberId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/accept")
    public ResponseEntity<ApiResponse<SalonMemberResponse>> acceptInvitation(
            @CurrentUser User user, @PathVariable Long salonId) {
        return ResponseEntity.ok(ApiResponse.success(memberService.acceptInvitation(user, salonId)));
    }
}
