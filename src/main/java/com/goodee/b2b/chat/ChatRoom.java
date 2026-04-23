package com.goodee.b2b.chat;

import com.goodee.b2b.orderment.Orderment;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class ChatRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private RoomType roomType;

    @Enumerated(EnumType.STRING)
    private InquiryType inquiryType;

    @Builder.Default
    private boolean assignedAdmin = false;

    @Builder.Default
    private boolean assignedReport = false;

    // 관리자와의 채팅이면 없음
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orderment_id")
    private Orderment orderment;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    private boolean closed;
}
