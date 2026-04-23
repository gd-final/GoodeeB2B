package com.goodee.b2b.utils.notification;

import com.goodee.b2b.member.Member;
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
@NoArgsConstructor
@AllArgsConstructor
public class NotificationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String type;
    private String title;
    @Column(columnDefinition = "TEXT")
    private String content;
    private String linkUrl;

    private String scope;

    private boolean isImportant;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime created;

}
