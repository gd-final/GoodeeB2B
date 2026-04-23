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
@AllArgsConstructor
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class SanctionHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "sanction_id")
    private MemberSanction sanction;

    @Enumerated(EnumType.STRING)
    private SanctionLevel sanctionLevel;

    private LocalDateTime releaseDate;

    private String revokeAuth;

    @Column(columnDefinition = "TEXT")
    private String reason;

    private String faultPosition;
    
    // false면 번복(적용 해제) 가능
    private boolean complained;
    
    @ManyToOne
    @JoinColumn(name = "decider_id")
    private Member decider;
    
    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;

}
