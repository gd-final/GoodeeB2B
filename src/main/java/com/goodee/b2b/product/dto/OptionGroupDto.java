package com.goodee.b2b.product.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OptionGroupDto {

    private Long id;
    private String groupName;
    private Boolean isAvailable;
    private Integer sortNo;
    private List<OptionValueDto> values;
}