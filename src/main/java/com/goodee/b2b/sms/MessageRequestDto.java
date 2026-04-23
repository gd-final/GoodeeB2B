package com.goodee.b2b.sms;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRequestDto {

    private String to;
    @Builder.Default
    private String from = "01088615753";
    private String text;
    private String type;



}
