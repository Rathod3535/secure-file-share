package com.example.securefileshare;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class CryptoUtils {

    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int ITERATIONS = 65536;
    private static final int KEY_LEN = 256;

    public static byte[] generateSalt() {
        byte[] salt = new byte[SALT_LEN];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    private static SecretKeySpec deriveKey(char[] password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LEN);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] keyBytes = skf.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, "AES");
    }

    public static byte[] encryptWithPassword(byte[] plaintext, String password) throws Exception {
        byte[] salt = generateSalt();
        SecretKeySpec key = deriveKey(password.toCharArray(), salt);
        byte[] iv = new byte[IV_LEN];
        new SecureRandom().nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
        byte[] ct = cipher.doFinal(plaintext);
        ByteBuffer bb = ByteBuffer.allocate(SALT_LEN + IV_LEN + ct.length);
        bb.put(salt);
        bb.put(iv);
        bb.put(ct);
        return bb.array();
    }

    public static byte[] decryptWithPassword(byte[] saltIvCt, String password) throws Exception {
        ByteBuffer bb = ByteBuffer.wrap(saltIvCt);
        byte[] salt = new byte[SALT_LEN];
        bb.get(salt);
        byte[] iv = new byte[IV_LEN];
        bb.get(iv);
        byte[] ct = new byte[bb.remaining()];
        bb.get(ct);
        SecretKeySpec key = deriveKey(password.toCharArray(), salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
        return cipher.doFinal(ct);
    }

    public static byte[] encrypt(byte[] data, String password) throws Exception {
        return encryptWithPassword(data, password);
    }

    public static byte[] decrypt(byte[] data, String password) throws Exception {
        return decryptWithPassword(data, password);
    }
}
