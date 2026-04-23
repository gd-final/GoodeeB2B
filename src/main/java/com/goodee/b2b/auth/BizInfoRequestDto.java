package com.goodee.b2b.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BizInfoRequestDto {
    @JsonProperty("b_no")
    private String bNo;

    @JsonProperty("start_dt")
    private String startDt;

    @JsonProperty("p_nm")
    private String pNm;

    @JsonProperty("b_nm")
    private String bNm;

    @JsonProperty("b_sector")
    private String bSector;
}
