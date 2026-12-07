package io.github.theodoremeyer.simplevoicegeyser.core.server.connection.auth;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/**
 * Stores opaque browser sessions for password-free return visits.
 * The raw bearer token is never written to disk; only its SHA-256 digest is kept.
 */
final class WebSessionStore {

    static final int SESSION_DAYS = 30;
    private static final long SESSION_TTL_MILLIS = Duration.ofDays(SESSION_DAYS).toMillis();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Path file;
    private final Map<String, Entry> sessions = new HashMap<>();

    WebSessionStore(File dataFolder) {
        this.file = dataFolder.toPath().resolve("web_sessions.properties");
        load();
    }

    synchronized String issue(UUID uuid) {
        if (uuid == null) throw new IllegalArgumentException("uuid cannot be null");
        cleanupExpired();

        byte[] random = new byte[32];
        String token;
        String digest;
        do {
            RANDOM.nextBytes(random);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
            digest = digest(token);
        } while (sessions.containsKey(digest));

        sessions.put(digest, new Entry(uuid, System.currentTimeMillis() + SESSION_TTL_MILLIS));
        save();
        return token;
    }

    synchronized UUID resolve(String token) {
        if (token == null || token.isBlank() || token.length() > 128) return null;
        cleanupExpired();

        Entry entry = sessions.get(digest(token));
        if (entry == null) return null;
        if (entry.expiresAt() <= System.currentTimeMillis()) {
            sessions.remove(digest(token));
            save();
            return null;
        }
        return entry.uuid();
    }

    private void load() {
        if (!Files.isRegularFile(file)) return;

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
            for (String key : properties.stringPropertyNames()) {
                if (!key.matches("[a-f0-9]{64}")) continue;
                String[] parts = properties.getProperty(key, "").split("\\|", 2);
                if (parts.length != 2) continue;
                try {
                    UUID uuid = UUID.fromString(parts[0]);
                    long expiresAt = Long.parseLong(parts[1]);
                    if (expiresAt > System.currentTimeMillis()) {
                        sessions.put(key, new Entry(uuid, expiresAt));
                    }
                } catch (IllegalArgumentException ignored) {
                    // Ignore malformed or expired entries rather than preventing startup.
                }
            }
            cleanupExpired();
        } catch (IOException exception) {
            System.err.println("[SimpleVoice-Geyser] Could not read saved browser sessions: " + exception.getMessage());
        }
    }

    private void cleanupExpired() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        Iterator<Map.Entry<String, Entry>> iterator = sessions.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().expiresAt() <= now) {
                iterator.remove();
                changed = true;
            }
        }
        if (changed) save();
    }

    private void save() {
        Properties properties = new Properties();
        for (Map.Entry<String, Entry> entry : sessions.entrySet()) {
            properties.setProperty(entry.getKey(),
                    entry.getValue().uuid() + "|" + entry.getValue().expiresAt());
        }

        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "Hashed SimpleVoice-Geyser browser sessions");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) {}
            throw new IllegalStateException("Could not securely save browser session data.", exception);
        }
    }

    private static String digest(String token) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable.", impossible);
        }
    }

    private record Entry(UUID uuid, long expiresAt) {}
}
