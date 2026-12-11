package br.ufscar.pescd.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

final class PdfResponse {

    private PdfResponse() {
    }

    static ResponseEntity<byte[]> inline(String fileName, byte[] content) {
        String safeFileName = sanitizeFileName(fileName);
        String disposition = ContentDisposition.inline()
                .filename(safeFileName, StandardCharsets.UTF_8)
                .build()
                .toString();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(content);
    }

    // Filenames originate in multipart uploads; keep paths and control characters out of headers.
    private static String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "arquivo.pdf";
        }

        String baseName = fileName.replace('\\', '/');
        baseName = baseName.substring(baseName.lastIndexOf('/') + 1);
        StringBuilder safeName = new StringBuilder(baseName.length());
        for (int index = 0; index < baseName.length(); index++) {
            char character = baseName.charAt(index);
            if (!Character.isISOControl(character)) {
                safeName.append(character);
            }
        }
        return safeName.length() == 0 ? "arquivo.pdf" : safeName.toString();
    }
}
