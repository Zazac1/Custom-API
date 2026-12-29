package fr.zazac1.customapi;

import java.util.regex.Pattern;

/** Strict portable identifier. Never interpret a key as a filesystem path. */
public record Key(String namespace, String path) {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_.-]+");

    public Key {
        if (!segment(namespace) || path == null || path.length() > 255 || namespace.length() > 64)
            throw new IllegalArgumentException("customapi.invalid_key");
        for (String part : path.split("/", -1))
            if (!segment(part)) throw new IllegalArgumentException("customapi.invalid_key");
    }

    private static boolean segment(String part) {
        return part != null && !part.equals(".") && !part.equals("..") && NAME.matcher(part).matches();
    }

    public static Key parse(String text) {
        int split = text == null ? -1 : text.indexOf(':');
        if (split <= 0) throw new IllegalArgumentException("customapi.invalid_key");
        return new Key(text.substring(0, split), text.substring(split + 1));
    }

    @Override public String toString() { return namespace + ":" + path; }
}
