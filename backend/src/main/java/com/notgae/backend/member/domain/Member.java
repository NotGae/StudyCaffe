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

  @Column(name = "nickname_customized", nullable = false)
  private boolean nicknameCustomized = false;

  @Column(name = "deleted_at")
  private Instant deletedAt;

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

  public static Member createGuest(String nickname) {
    String normalized = nickname == null ? "" : nickname.trim();
    if (normalized.isEmpty() || normalized.length() > 20) {
      throw new IllegalArgumentException("게스트 닉네임은 1~20자여야 합니다.");
    }
    String token = UUID.randomUUID().toString();
    Member guest = new Member(
            "guest-" + token + "@guest.local",
            normalized,
            null,
            MemberRole.ROLE_GUEST,
            OAuthProvider.GUEST,
            "guest:" + token
    );
    guest.nicknameCustomized = true;
    return guest;
  }

  public boolean isGuest() {
    return this.role == MemberRole.ROLE_GUEST || this.provider == OAuthProvider.GUEST;
  }


  public void updateOAuthProfile(String email, String name, String profileImage) {
    this.email = email;
    if (!this.nicknameCustomized) {
      this.name = name;
    }
    this.profileImage = profileImage;
  }

  public void changeNickname(String nickname) {
    if (nickname == null || nickname.isBlank() || nickname.length() > 30) {
      throw new IllegalArgumentException("닉네임은 1~30자여야 합니다.");
    }
    this.name = nickname.trim();
    this.nicknameCustomized = true;
  }

  public boolean isDeleted() {
    return this.deletedAt != null;
  }

  public void withdraw(Instant now) {
    Objects.requireNonNull(now, "now");
    String suffix = this.id != null ? this.id.toString() : UUID.randomUUID().toString();
    this.email = "deleted-" + suffix + "@deleted.local";
    this.name = "탈퇴한 사용자";
    this.profileImage = null;
    this.providerId = "deleted:" + suffix;
    this.nicknameCustomized = false;
    this.deletedAt = now;
  }
}
