package com.goodee.b2b.member;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberDestinationResponseDto {

    private Long id;
    private String title;
    private String zipCode;
    private String address;
    private String detail;
    private boolean primary;
    private String destinationOwnerEmail;
}
