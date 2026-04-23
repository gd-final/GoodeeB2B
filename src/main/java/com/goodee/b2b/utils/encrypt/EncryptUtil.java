package com.goodee.b2b.utils.encrypt;

import com.goodee.b2b.utils.exception.exs.EncryptException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * ID 및 민감 데이터 양방향 암호화 유틸리티
 * 알고리즘: AES-256-GCM (인증된 암호화 방식, 위변조 방지 포함)
 */
@Component
public class EncryptUtil {
    // AES-256을 위해 32바이트(256비트) 키가 필요합니다.
    // 실무 운영 시에는 application.yml이나 환경변수(OS Variable)로 관리하세요.
    private static final String ALGO = "AES/GCM/NoPadding";
    private static final int TAG_BIT_LENGTH = 128; // 인증 태그 길이 (보안 표준)
    private static final int IV_LENGTH_BYTE = 12;  // GCM 권장 IV 길이
    private static String SECRET_KEY;

    @Value("${enc.aes.secret.key}")
    public void setSecretKey(String secretKey) {
        SECRET_KEY = secretKey;
    }

    /**
     * 원본 문자열을 암호화하여 URL Safe Base64 문자열로 반환합니다.
     * @param plainText 암호화할 평문 (예: "1024")
     * @return 암호화된 문자열 (IV + CipherText 조합)
     */
    public static String encrypt(String plainText) {
        try{
            // 1. 매 암호화마다 고유한 IV(Initial Vector) 생성 -> 동일 데이터도 결과값이 매번 달라짐
            byte[] iv = new byte[IV_LENGTH_BYTE];
            new SecureRandom().nextBytes(iv);

            // 2. Cipher 초기화 (AES GCM 모드)
            Cipher cipher = Cipher.getInstance(ALGO);
            SecretKeySpec keySpec = new SecretKeySpec(SECRET_KEY.getBytes(), "AES");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(TAG_BIT_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec);

            // 3. 암호화 수행
            byte[] cipherText = cipher.doFinal(plainText.getBytes());

            // 4. 복호화에 필요한 IV를 암호문 앞에 붙임 (IV는 공개되어도 안전함)
            // [ IV(12byte) | CipherText(...) ] 구조로 결합
            byte[] combined = ByteBuffer.allocate(iv.length + cipherText.length)
                    .put(iv)
                    .put(cipherText)
                    .array();

            // 5. HTML/URL에서 특수문자(+ / =) 문제가 없는 URL Safe Base64로 인코딩
            return Base64.getUrlEncoder().withoutPadding().encodeToString(combined);
        } catch (Exception e) {
            throw new EncryptException("암호화 실패...", e);
        }
    }

    /**
     * 암호화된 문자열을 받아 원래의 평문으로 복호화합니다.
     * @param encryptedText 암호화된 Base64 문자열
     * @return 복호화된 원본 문자열
     * @throws Exception 키가 틀리거나 데이터가 변조되었을 경우 발생
     */
    public static String decrypt(String encryptedText) {
        try{
            // 1. Base64 디코딩
            byte[] decoded = Base64.getUrlDecoder().decode(encryptedText);

            // 2. 결합된 데이터에서 IV와 실제 암호문(CipherText) 분리
            ByteBuffer bb = ByteBuffer.wrap(decoded);
            byte[] iv = new byte[IV_LENGTH_BYTE];
            bb.get(iv); // 앞의 12바이트 읽기
            byte[] cipherText = new byte[bb.remaining()];
            bb.get(cipherText); // 나머지 암호문 읽기

            // 3. Cipher 복호화 모드 초기화
            Cipher cipher = Cipher.getInstance(ALGO);
            SecretKeySpec keySpec = new SecretKeySpec(SECRET_KEY.getBytes(), "AES");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(TAG_BIT_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);

            // 4. 복호화 수행 (GCM 모드 특성상 데이터 변조 시 여기서 예외 발생)
            return new String(cipher.doFinal(cipherText));
        } catch (Exception e) {
            throw new EncryptException("복호화 실패 또는 데이터 변조됨", e);
        }
    }
}
