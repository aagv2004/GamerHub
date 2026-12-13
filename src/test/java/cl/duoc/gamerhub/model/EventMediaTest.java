package cl.duoc.gamerhub.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventMediaTest {
    @Test
    void retainsMetadataAndBytes() {
        var event = new Event();
        byte[] data = {1, 2, 3};
        var media = new EventMedia(event, "Final", "image/png", data);

        assertSame(event, media.getEvent());
        assertEquals("Final", media.getCaption());
        assertEquals("image/png", media.getContentType());
        assertArrayEquals(data, media.getContent());
    }
}
