package com.goodee.b2b.chat;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.SanctionLevel;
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
public class ChatReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_id")
    private ChatRoom chat;

    // 신고자
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id")
    private Member reporter;

    // 신고 받은사람(피의자)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_id")
    private Member target;

    // 신고 유형
    @Enumerated(EnumType.STRING)
    private ReportType reportType;

    // 신고 내용
    @Column(columnDefinition = "TEXT")
    private String content;

    // 신고 결과
    @Builder.Default
    private boolean resolved = false;

    // 제재 처리한 관리자 추적용
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handled_by")
    private Member handledBy;

    // 실제 제재받은 사람 (target과 다를 수 있음)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sanction_target_id")
    private Member sanctionTarget;

    // 제재 수위
    @Enumerated(EnumType.STRING)
    private SanctionLevel sanctionLevel;  // WARNING, SUSPEND_7, SUSPEND_30, PERMANENT, NONE

    // 제재 사유 (관리자가 입력)
    @Column(columnDefinition = "TEXT")
    private String sanctionReason;

    // 생성 일자
    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    // 수정 일자
    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime modifiedAt;

}
