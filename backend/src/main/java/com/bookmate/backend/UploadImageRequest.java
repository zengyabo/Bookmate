package com.bookmate.backend;

public record UploadImageRequest(
        String fileName,
        String mimeType,
        String base64Data
) {}
