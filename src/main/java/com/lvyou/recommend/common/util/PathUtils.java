package com.lvyou.recommend.common.util;

import java.nio.file.Path;
import java.nio.file.Paths;

public final class PathUtils {

    private PathUtils() {
    }

    public static String toFileLocation(String relativeOrAbsolutePath) {
        Path resolved = resolvePath(relativeOrAbsolutePath);
        String location = resolved.toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        return location;
    }

    public static Path resolvePath(String relativeOrAbsolutePath) {
        Path path = Paths.get(relativeOrAbsolutePath == null ? "" : relativeOrAbsolutePath).normalize();
        if (path.isAbsolute()) {
            return path;
        }
        return Paths.get("").toAbsolutePath().normalize().resolve(path).normalize();
    }
}
