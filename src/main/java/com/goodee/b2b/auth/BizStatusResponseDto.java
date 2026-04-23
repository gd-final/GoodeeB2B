package com.goodee.b2b.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class BizStatusResponseDto {

    private String statusCode;
    private String matchCnt;
    private String requestCnt;

    private List<BizStatusDataItem> data;

    @Data
    public static class BizStatusDataItem {
        @JsonProperty("b_no")               private String bNo;
        @JsonProperty("b_stt")              private String bStt;
        @JsonProperty("b_stt_cd")           private String bSttCd;
        @JsonProperty("tax_type")           private String taxType;
        @JsonProperty("tax_type_cd")        private String taxTypeCd;
        @JsonProperty("end_dt")             private String endDt;
        @JsonProperty("utcc_yn")            private String utccYn;
        @JsonProperty("tax_type_change_dt") private String taxTypeChangeDt;
        @JsonProperty("invoice_apply_dt")   private String invoiceApplyDt;
        @JsonProperty("rbf_tax_type")       private String rbfTaxType;
        @JsonProperty("rbf_tax_type_cd")    private String rbfTaxTypeCd;
    }

}
