package com.goodee.b2b.member;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;
    private String password;
    @Builder.Default
    private Integer missMatchCount = 0;
    private String bizNo;
    private String bizName;
    private String bizSector;
    private String bizCeo;
    private String bizAddress;
    private String bizTel;

    private String managerName;
    private String managerPhone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "buyer_grade_id")
    private BuyerGrade buyerGrade;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_grade_id")
    private SellerGrade sellerGrade;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private MemberStatus status = MemberStatus.PENDING_EMAIL;
    @Builder.Default
    private String nation = "kr"; // ko, ch 등
    private String parentsEmail;
    private String verifyCode;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime created;

    @LastModifiedDate
    private LocalDateTime updated;

    public static Member create(MemberSignupRequestDto dto){
        return Member.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .password(dto.getPassword())
                .bizNo(dto.getBizNo())
                .bizName(dto.getBizName())
                .bizSector(dto.getBizSector())
                .bizCeo(dto.getBizCeo())
                .bizAddress(dto.getBizAddress())
                .bizTel(dto.getBizTel())
                .managerName(dto.getManagerName())
                .managerPhone(dto.getManagerPhone())
                .parentsEmail(dto.getParentsEmail() != null ? dto.getParentsEmail() : null)
                .build();
    }
}
