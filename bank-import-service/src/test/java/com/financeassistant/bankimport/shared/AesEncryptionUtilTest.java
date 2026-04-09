package com.financeassistant.bankimport.shared;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AesEncryptionUtilTest {

    // 32-byte base64 test key
    private static final String TEST_KEY = "dGVzdC1rZXktZm9yLWFlcy0yNTYtZW5jcnlwdGlvbi10ZXN0";

    private AesEncryptionUtil util;

    @BeforeEach
    void setUp() {
        util = new AesEncryptionUtil(TEST_KEY);
    }

    @Test
    void encryptThenDecryptReturnsOriginalString() {
        String original = "my-secret-password";
        String decrypted = util.decrypt(util.encrypt(original));
        assertThat(decrypted).isEqualTo(original);
    }

    @Test
    void differentEncryptionsOfSamePlaintextProduceDifferentCiphertexts() {
        String plaintext = "same-password";
        String cipher1 = util.encrypt(plaintext);
        String cipher2 = util.encrypt(plaintext);
        // Random IV means each encryption produces a different ciphertext
        assertThat(cipher1).isNotEqualTo(cipher2);
    }

    @Test
    void decryptingTamperedCiphertextThrowsRuntimeException() {
        String ciphertext = util.encrypt("original");
        // Flip the last character to corrupt the GCM tag
        String tampered = ciphertext.substring(0, ciphertext.length() - 2) + "AA";
        assertThatThrownBy(() -> util.decrypt(tampered))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void emptyStringEncryptsAndDecryptsCorrectly() {
        String original = "";
        String decrypted = util.decrypt(util.encrypt(original));
        assertThat(decrypted).isEqualTo(original);
    }

    @Test
    void unicodeVietnameseStringEncryptsAndDecryptsCorrectly() {
        String original = "Nguy\u1ec5n Ng\u1ecdc \u0110\u1ee9c";
        String decrypted = util.decrypt(util.encrypt(original));
        assertThat(decrypted).isEqualTo(original);
    }
}
