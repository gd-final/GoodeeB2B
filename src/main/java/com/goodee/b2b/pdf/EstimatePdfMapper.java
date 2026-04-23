package com.goodee.b2b.pdf;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class EstimatePdfMapper {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public EstimatePdfDto toPdfDto(EstimatePageLoadRequestDto request) {
        List<EstimatePdfRowDto> rows = request.getRows() == null
                ? List.of()
                : request.getRows().stream()
                .map(this::toPdfRowDto)
                .toList();

        return EstimatePdfDto.builder()
                .companyName(trimToEmpty(request.getCompanyName()))
                .managerName(trimToEmpty(request.getManagerName()))
                .email(trimToEmpty(request.getEmail()))
                .phone(trimToEmpty(request.getPhone()))
                .quoteDate(resolveQuoteDate(request.getQuoteDate()))
                .scheduleAt(trimToEmpty(request.getScheduleAt()))
                .requestNote(trimToEmpty(request.getRequestNote()))
                .multiDelivery(request.isMultiDelivery())
                .totalSupplyPrice(nullSafeNumber(request.getTotalSupplyPrice()))
                .totalVatPrice(nullSafeNumber(request.getTotalVatPrice()))
                .totalPrice(nullSafeNumber(request.getTotalPrice()))
                .finalTotalPrice(resolveFinalTotalPrice(request))

                .discountRate(nullSafeNumber(request.getDiscountRate()))
                .rows(rows)
                .build();
    }

    private EstimatePdfRowDto toPdfRowDto(EstimatePageLoadRowDto row) {
        return EstimatePdfRowDto.builder()
                .name(trimToEmpty(row.getName()))
                .quantity(nullSafeNumber(row.getQuantity()))
                .unitPrice(nullSafeNumber(row.getUnitPrice()))
                .supplyPrice(nullSafeNumber(row.getSupplyPrice()))
                .vatPrice(nullSafeNumber(row.getVatPrice()))
                .totalPrice(nullSafeNumber(row.getTotalPrice()))
                .build();
    }

    private String resolveQuoteDate(String quoteDate) {
        String value = trimToEmpty(quoteDate);
        return value.isBlank() ? LocalDate.now().format(DATE_FORMATTER) : value;
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private Integer nullSafeNumber(Integer value) {
        return value == null ? 0 : value;
    }

    private Integer resolveFinalTotalPrice(EstimatePageLoadRequestDto request) {
        return request.getFinalTotalPrice() != null
                ? request.getFinalTotalPrice()
                : nullSafeNumber(request.getTotalPrice());
    }
}
