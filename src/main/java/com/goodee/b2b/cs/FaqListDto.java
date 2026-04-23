package com.goodee.b2b.cs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
public class FaqListDto {

    private Long faqId;
    private FaqTagEnum tag;
    private String question;
    private String description;
}
