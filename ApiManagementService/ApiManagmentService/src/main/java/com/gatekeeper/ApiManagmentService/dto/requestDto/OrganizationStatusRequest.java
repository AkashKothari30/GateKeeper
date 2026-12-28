package com.gatekeeper.ApiManagmentService.dto.requestDto;


import com.gatekeeper.ApiManagmentService.entity.OrganizationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrganizationStatusRequest {

    @NotNull
    private OrganizationStatus status;
}