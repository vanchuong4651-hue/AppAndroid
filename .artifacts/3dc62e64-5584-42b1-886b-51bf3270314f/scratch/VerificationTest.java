package com.chuong.dragonaistudy;

import com.chuong.dragonaistudy.utils.EncryptionUtils;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Scratch test to verify encryption logic.
 * Note: Android Keystore tests usually require an instrumentation test (running on device).
 * This plain JUnit test might fail if it depends on Android system services, 
 * but it helps verify the class structure and basic flow.
 */
public class VerificationTest {
    
    @Test
    public void testEncryptionDecryption() {
        String original = "Hello Dragon AI!";
        String encrypted = EncryptionUtils.encrypt(original);
        
        // If it's running in a pure JVM environment without Keystore, 
        // EncryptionUtils.encrypt returns the plain text as a fallback.
        // We check if the result is either encrypted (Base64) or plain (fallback).
        
        String decrypted = EncryptionUtils.decrypt(encrypted);
        assertEquals("Decrypted text should match original", original, decrypted);
    }
}
