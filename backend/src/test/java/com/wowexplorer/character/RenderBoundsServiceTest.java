package com.wowexplorer.character;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

class RenderBoundsServiceTest {

    private final HttpClient http = mock(HttpClient.class);
    private final RenderBoundsService service = new RenderBoundsService(http);

    @Test
    void measuresVerticalExtentFromAlpha() throws Exception {
        // Opaque pixels on rows 25 through 74 of a 100px image, so top 0.25 and height 0.5.
        givenResponse(200, pngWithOpaqueRows(100, 25, 74));

        RenderBounds bounds = service.analyze("https://render/main-raw.png");

        assertThat(bounds).isNotNull();
        assertThat(bounds.top()).isEqualTo(0.25);
        assertThat(bounds.height()).isEqualTo(0.5);
    }

    @Test
    void skipsOversizedRenders() throws Exception {
        givenResponse(200, new byte[5 * 1024 * 1024 + 1]);

        assertThat(service.analyze("https://render/huge.png")).isNull();
    }

    @Test
    void returnsNullWhenFetchFails() throws Exception {
        givenResponse(404, new byte[0]);

        assertThat(service.analyze("https://render/missing.png")).isNull();
    }

    @Test
    void returnsNullForMissingUrl() {
        assertThat(service.analyze(null)).isNull();
        assertThat(service.analyze("  ")).isNull();
    }

    @SuppressWarnings("unchecked")
    private void givenResponse(int status, byte[] body) throws Exception {
        HttpResponse<byte[]> response = mock(HttpResponse.class);
        given(response.statusCode()).willReturn(status);
        if (status == 200) {
            given(response.body()).willReturn(body);
        }
        given(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .willReturn(response);
    }

    private static byte[] pngWithOpaqueRows(int size, int firstRow, int lastRow) throws Exception {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = firstRow; y <= lastRow; y++) {
            img.setRGB(size / 2, y, 0xFF000000);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
