package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChildMemberDto {

    private Long id;
    private String name;
    private String email;
    private String managerName;
    private String authorityName;
    private MemberStatus status;
    private LocalDateTime created;

    public static ChildMemberDto from(Member m, String authorityName) {
        return ChildMemberDto.builder()
                .id(m.getId())
                .name(m.getName())
                .email(m.getEmail())
                .managerName(m.getManagerName())
                .authorityName(authorityName)
                .status(m.getStatus())
                .created(m.getCreated())
                .build();
    }
}