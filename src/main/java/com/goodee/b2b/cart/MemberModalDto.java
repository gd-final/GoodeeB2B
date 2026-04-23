package com.goodee.b2b.cart;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class MemberModalDto {
    private String bizName;
    private String name;
    private String email;
    private String bizTel;

}
