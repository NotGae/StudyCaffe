package com.notgae.backend.member.domain;

import com.notgae.backend.global.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "members",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_members_provider",
                columnNames = {"provider", "provider_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class Member extends BaseTimeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false, length = 255)
  private String email;

  @Column(nullable = false, length = 100)
  private String name;

  @Column(name = "profile_image", length = 1000)
  private String profileImage;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private OAuthProvider provider;

  @Column(name = "provider_id", nullable = false, length = 255)
  private String providerId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private MemberRole role = MemberRole.ROLE_USER;

  private Member(String email, String name, String profileImage,
                 MemberRole role, OAuthProvider provider, String providerId) {
    this.email = email;
    this.name = name;
    this.profileImage = profileImage;
    this.role = role;
    this.provider = provider;
    this.providerId = providerId;
  }

  public static Member createOAuthMember(String email, String name,
                                         String profileImage, MemberRole role,
                                         OAuthProvider provider, String providerId) {
    return new Member(email, name, profileImage, role, provider, providerId);
  }

  public static Member createOAuthMember(String email, String name,
                                         String profileImage, OAuthProvider provider,
                                         String providerId) {
    return new Member(email, name, profileImage,
            MemberRole.ROLE_USER, provider, providerId);
  }


  public void updateOAuthProfile(String email, String name, String profileImage) {
    this.email = email;
    this.name = name;
    this.profileImage = profileImage;
  }
}
