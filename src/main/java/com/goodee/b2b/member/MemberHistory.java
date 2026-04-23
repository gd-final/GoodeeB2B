package com.goodee.b2b.member;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;

import java.time.LocalDateTime;

@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MemberHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_id")
    private Member target;

    private String targetColumn;
    private String beforeValue;
    private String afterValue;
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private MemberStatus propose = MemberStatus.AUTO_SUCCESSED;
    private String description;

    @CreatedDate
    @Column(updatable = false)
    @Builder.Default
    private LocalDateTime created = LocalDateTime.now();

}
