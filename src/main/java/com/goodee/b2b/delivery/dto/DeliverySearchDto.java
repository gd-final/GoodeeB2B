package com.goodee.b2b.delivery.dto;

import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.delivery.enums.DeliveryType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class DeliverySearchDto {
    private String ordermentId;         // 주문서 기준 필터
    private String productName;        // 상품명
    private String memberName;         // 유저 이름
    private String bizName;            // 회사명 (관리자용)

    private DeliveryStatus status;     // 배송 상태
    private String statusGroup;        // 화면 그룹 필터

    private DeliveryType deliveryType; // 운송장 등록 주체 (SELF/PLATFORM)
    private LocalDate createdFrom;     // 주문일 시작 = 배송 생성 날짜
    private LocalDate createdTo;       // 주문일 종료

    private String trackingNumber; // 운송장 번호

    private String role;


    public List<DeliveryStatus> getStatusGroupList() {
        if (statusGroup == null) return null;
        return switch (statusGroup) {
            case "READY"    -> List.of(DeliveryStatus.READY, DeliveryStatus.PREPARED);
            case "SHIPPING" -> List.of(DeliveryStatus.ACCEPTED);
            case "DONE"     -> List.of(DeliveryStatus.DELIVERED);
            case "RETURN" -> List.of(DeliveryStatus.RETURNED,
                    DeliveryStatus.REFUND_IN_PROGRESS,
                    DeliveryStatus.REFUNDED);
            default         -> null;
        };
    }


}
