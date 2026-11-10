package com.notgae.backend.studyroom;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;

class RoomPasswordEncoderTest {

    // 단위 테스트에서는 빠른 실행을 위해 강도 4 사용
    // 운영 Bean은 강도 12 사용
    private final PasswordEncoder encoder =
            new BCryptPasswordEncoder(4);

    @Test
    void encodeAndMatch() {

        String password = "MyRoom2026!";

        String encoded = encoder.encode(password);

        // 평문과 다르게 저장
        assertThat(encoded).isNotEqualTo(password);

        // 정확한 비밀번호는 통과
        assertThat(
                encoder.matches(password, encoded)
        ).isTrue();

        // 틀린 비밀번호는 실패
        assertThat(
                encoder.matches("WrongPassword!", encoded)
        ).isFalse();
    }

    @Test
    void samePasswordProducesDifferentHashes() {

        String password = "MyRoom2026!";

        String first = encoder.encode(password);
        String second = encoder.encode(password);

        // 랜덤 salt 때문에 서로 다른 해시가 생성
        assertThat(first).isNotEqualTo(second);

        assertThat(encoder.matches(password, first))
                .isTrue();

        assertThat(encoder.matches(password, second))
                .isTrue();
    }
}
