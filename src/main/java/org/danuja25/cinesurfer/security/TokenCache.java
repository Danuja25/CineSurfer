package org.danuja25.cinesurfer.security;

import java.util.concurrent.ConcurrentHashMap;

public class TokenCache {
    private static ConcurrentHashMap<String, String> tokenCache = new ConcurrentHashMap<>();

    public static void addToken(String token, String username) {
        tokenCache.put(token, username);
    }

    public static String getUsername(String token) {
        return tokenCache.get(token);
    }

    public static void removeToken(String token) {
        tokenCache.remove(token);
    }

    public static boolean containsToken(String token) {
        return tokenCache.containsKey(token);
    }

    public static boolean containsUsername(String username) {
        return tokenCache.containsValue(username);
    }

    public static void clearCache() {
        tokenCache.clear();
    }

    public static int cacheSize() {
        return tokenCache.size();
    }

    public static boolean isEmpty() {
        return tokenCache.isEmpty();
    }
}
