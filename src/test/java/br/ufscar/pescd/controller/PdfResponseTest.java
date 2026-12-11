package br.ufscar.pescd.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import static org.assertj.core.api.Assertions.assertThat;

class PdfResponseTest {

    @Test
    void filenameUntrustedCannotInjectHeadersOrExposePath() {
        String fileName = "../../private\\report\r\nX-Injected: true.pdf";

        String disposition = PdfResponse.inline(fileName, new byte[0])
                .getHeaders()
                .getFirst(HttpHeaders.CONTENT_DISPOSITION);

        assertThat(disposition).doesNotContain("\r", "\n", "private");
        assertThat(disposition).contains("report");
    }

    @Test
    void usesFallbackWhenFilenameIsMissingOrOnlyControls() {
        String missingNameDisposition = PdfResponse.inline(null, new byte[0])
                .getHeaders()
                .getFirst(HttpHeaders.CONTENT_DISPOSITION);
        String controlNameDisposition = PdfResponse.inline("\r\n", new byte[0])
                .getHeaders()
                .getFirst(HttpHeaders.CONTENT_DISPOSITION);

        assertThat(missingNameDisposition).contains("arquivo.pdf");
        assertThat(controlNameDisposition).contains("arquivo.pdf");
    }
}
