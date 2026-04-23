package com.goodee.b2b.estimate;

import com.goodee.b2b.orderment.OrderItemRequestDto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstimateDto {

    private Long estimateId;
    private Long productId;


    private String productName;
    private String productDisplayName;
    private String nation;
    private String productImg;

    private Integer unitPrice;
    private Integer supplyPrice;
    private Integer vat;
    private Integer totalPrice;
    private Integer finalTotalPrice;
    private Integer salePercent;
    private Integer salePrice;
    private Integer saleUnitPrice;
    private Integer sellerSalePrice;
    private Integer totalQuantity;

    @NotNull(message = "회사명을 입력해주세요.")
    private String companyName;
    @NotNull(message = "담당자명을 입력해주세요.")
    private String managerName;
    @NotNull(message = "이메일을 입력해주세요.")
    private String email;
    @NotBlank(message = "전화번호는 필수입니다.")
    @Pattern(
            regexp = "^\\d{2,3}-\\d{3,4}-\\d{4}$",
            message = "전화번호 형식이 올바르지 않습니다."
    )
    private String phone;
    private String requestNote;
    private String description;
    private String sellerNote;

    private EstimateStatus estimateStatus;

    private LocalDate createdAt;
    private LocalDate sellerRespondedAt;
    private LocalDate buyerConfirmedAt;
    private LocalDate updatedAt;
    private LocalDate scheduleAt;

    private List<EstimateItemDto> items;

    private Boolean multiDelivery;
    private Boolean resubmit;

    private EstimateProductRequestDto product;
}

