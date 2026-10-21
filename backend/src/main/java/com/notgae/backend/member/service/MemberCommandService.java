package com.notgae.backend.member.service;

import org.springframework.stereotype.Service;

import com.notgae.backend.member.repository.MemberRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberCommandService {
  private final MemberRepository memberRepository;

  public void registerMember() {
    return;
  }
}
