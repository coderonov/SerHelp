package com.coderonov.serhelp.desktop.storage;

import com.sun.jna.platform.win32.Crypt32Util;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumSet;
import java.util.Set;

public class CryptoManager {
    private static final String DPAPI_PREFIX = "DPAPI:";
    private static final String AES_PREFIX = "AES:";
    private static final String PLAIN_PREFIX = "B64:";
    private static final boolean IS_WINDOWS = System.getProperty("os.name", "").toLowerCase().contains("win");

    public static String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) return "";
        if (IS_WINDOWS) {
            try {
                byte[] encrypted = Crypt32Util.cryptProtectData(plaintext.getBytes(StandardCharsets.UTF_8));
                return DPAPI_PREFIX + Base64.getEncoder().encodeToString(encrypted);
            } catch (Throwable ignored) {
            }
        }
        try {
            SecretKey key = getOrCreateAesKey();
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ct, 0, combined, iv.length, ct.length);
            return AES_PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (Throwable ignored) {
        }
        return PLAIN_PREFIX + Base64.getEncoder().encodeToString(plaintext.getBytes(StandardCharsets.UTF_8));
    }

    public static String decrypt(String stored) {
        if (stored == null || stored.isEmpty()) return "";
        if (stored.startsWith(DPAPI_PREFIX)) {
            if (!IS_WINDOWS) return "";
            try {
                byte[] raw = Base64.getDecoder().decode(stored.substring(DPAPI_PREFIX.length()));
                byte[] dec = Crypt32Util.cryptUnprotectData(raw);
                return new String(dec, StandardCharsets.UTF_8);
            } catch (Throwable e) {
                return "";
            }
        }
        if (stored.startsWith(AES_PREFIX)) {
            try {
                SecretKey key = getOrCreateAesKey();
                byte[] combined = Base64.getDecoder().decode(stored.substring(AES_PREFIX.length()));
                if (combined.length < 13) return "";
                byte[] iv = new byte[12];
                byte[] ct = new byte[combined.length - 12];
                System.arraycopy(combined, 0, iv, 0, 12);
                System.arraycopy(combined, 12, ct, 0, ct.length);
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
                return new String(cipher.doFinal(ct), StandardCharsets.UTF_8);
            } catch (Throwable e) {
                return "";
            }
        }
        if (stored.startsWith(PLAIN_PREFIX)) {
            try {
                byte[] raw = Base64.getDecoder().decode(stored.substring(PLAIN_PREFIX.length()));
                return new String(raw, StandardCharsets.UTF_8);
            } catch (Throwable e) {
                return "";
            }
        }
        return stored;
    }

    private static synchronized SecretKey getOrCreateAesKey() throws Exception {
        Path keyFile = ServerStorage.getDataDir().resolve(".key");
        if (Files.exists(keyFile)) {
            byte[] raw = Base64.getDecoder().decode(Files.readString(keyFile, StandardCharsets.UTF_8).trim());
            return new SecretKeySpec(raw, "AES");
        }
        KeyGenerator gen = KeyGenerator.getInstance("AES");
        gen.init(256);
        SecretKey key = gen.generateKey();
        Files.writeString(keyFile, Base64.getEncoder().encodeToString(key.getEncoded()), StandardCharsets.UTF_8);
        try {
            Set<PosixFilePermission> perms = EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(keyFile, perms);
        } catch (Throwable ignored) {}
        return key;
    }
}
