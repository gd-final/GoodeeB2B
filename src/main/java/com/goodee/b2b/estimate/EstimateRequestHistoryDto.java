package com.goodee.b2b.estimate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstimateRequestHistoryDto {
    private String actorRole;
    private String requestType;
    private String note;
    private String actionType;
    private LocalDateTime createdAt;
}
