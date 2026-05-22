package com.lvyou.recommend.common.util;

import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class FilenameUtils {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private FilenameUtils() {
    }

    public static String generateFilename(String originalFilename) {
        String basename = "";
        if (originalFilename != null) {
            basename = Paths.get(originalFilename).getFileName().toString();
        }

        String ext = "";
        int dot = basename.lastIndexOf('.');
        if (dot >= 0 && dot < basename.length() - 1) {
            ext = basename.substring(dot + 1).toLowerCase();
        }

        String timestamp = LocalDateTime.now().format(FORMATTER);
        String unique = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        return ext.isEmpty() ? timestamp + "_" + unique : timestamp + "_" + unique + "." + ext;
    }

    public static String safeBasename(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        return Paths.get(originalFilename).getFileName().toString();
    }

    public static String extension(String filename) {
        String basename = safeBasename(filename);
        int dot = basename.lastIndexOf('.');
        if (dot >= 0 && dot < basename.length() - 1) {
            return basename.substring(dot + 1).toLowerCase();
        }
        return "";
    }
}
