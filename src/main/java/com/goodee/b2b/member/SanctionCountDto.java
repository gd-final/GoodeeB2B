package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SanctionCountDto {

    private int warningCount;
    private int suspendDays;
    private int buyerFault;
    private int sellerFault;

    public static SanctionCountDto empty() {
        return new SanctionCountDto(0, 0, 0, 0);
    }

    public static SanctionCountDto from(MemberSanction s) {
        if (s == null) return empty();
        return SanctionCountDto.builder()
                .warningCount(s.getWarningCount())
                .suspendDays(s.getSuspendDays())
                .buyerFault(s.getBuyerFault())
                .sellerFault(s.getSellerFault())
                .build();
    }
}