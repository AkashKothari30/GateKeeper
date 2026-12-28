
package com.gatekeeper.ApiManagmentService.dto.responseDto;

import com.gatekeeper.ApiManagmentService.entity.ManagementUser;
import com.gatekeeper.ApiManagmentService.entity.OrganizationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TenantAdminResponse {

    private Long id;
    private Long organizationId;
    private String username;
    private boolean enabled;
    private String organizationStatus;
    private String status;

    public static TenantAdminResponse from(ManagementUser user) {

        OrganizationStatus orgStatus = user.getOrganization().getStatus();

        String effectiveStatus;

        if (!user.isEnabled()) {
            effectiveStatus = "DISABLED";
        } else {
            effectiveStatus = orgStatus.name();
        }

        return new TenantAdminResponse(
                user.getId(),
                user.getOrganization().getId(),
                user.getUsername(),
                user.isEnabled(),
                orgStatus.name(),
                effectiveStatus
        );
    }
}
