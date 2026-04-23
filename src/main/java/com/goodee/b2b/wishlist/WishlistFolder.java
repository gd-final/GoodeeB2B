package com.goodee.b2b.wishlist;

import com.goodee.b2b.member.Member;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
        name = "wishlist_folder",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_wishlist_folder_member_name",
                        columnNames = {"member_id", "folder_name"}
                )
        }
)
@EntityListeners(AuditingEntityListener.class)
public class WishlistFolder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "folder_name", nullable = false, length = 100)
    private String folderName;

    @Column(name = "default_folder", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    @Builder.Default
    private boolean defaultFolder = false;

    @CreatedDate
    @Column(name = "created", nullable = false, updatable = false)
    private LocalDateTime created;
}