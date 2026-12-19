package com.thehousesec.common.util;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class RtspUrlsTest {
    @Test void buildsAndMasks() {
        String url = RtspUrls.build("192.168.1.50", 554, "/onvif1", "admin", "s3cret");
        assertEquals("rtsp://admin:s3cret@192.168.1.50:554/onvif1", url);
        assertEquals("rtsp://admin:****@192.168.1.50:554/onvif1", RtspUrls.mask(url));
    }
}
