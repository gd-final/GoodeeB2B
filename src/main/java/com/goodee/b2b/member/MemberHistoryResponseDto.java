package com.goodee.b2b.member;

import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MemberHistoryResponseDto {

    // 변경 대상 이메일
    private String memberEmail;
    // 변경 대상 컬럼(이력)
    private String target;
    private String beforeValue;
    private String afterValue;
    private String propose;
    private String description;


    private LocalDateTime created;

}
