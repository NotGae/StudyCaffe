package com.notgae.backend.post.repository;

import com.notgae.backend.post.domain.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, Long> {
    Page<Post> findByMemberId(
            UUID memberId,
            Pageable pageable
    );
}
