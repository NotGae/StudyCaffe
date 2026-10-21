package com.notgae.backend.comment.domain;

import com.notgae.backend.global.domain.BaseTimeEntity;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.post.domain.Post;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "comments",
        indexes = {
                @Index(
                        name = "idx_comments_post_created",
                        columnList = "post_id, created_at"
                ),
                @Index(
                        name = "idx_comments_member_id",
                        columnList = "member_id"
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Builder
    private Comment(Post post, Member member, String content) {
        this.post = post;
        this.member = member;
        this.content = content;
    }

    public void update(String content) {
        this.content = content;
    }
}
