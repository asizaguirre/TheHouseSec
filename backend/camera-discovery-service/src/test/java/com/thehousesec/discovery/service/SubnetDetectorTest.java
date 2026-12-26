package com.thehousesec.discovery.service;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class SubnetDetectorTest {
    private final SubnetDetector detector = new SubnetDetector();
    @Test void expandsSlash24() {
        var subnet = detector.parseCidr("192.168.1.0/24");
        assertEquals(254, subnet.hosts().size());
        assertEquals("192.168.1.1", subnet.hosts().get(0));
        assertEquals("192.168.1.254", subnet.hosts().get(253));
    }
    @Test void acceptsPlainIpAsSlash24() {
        var subnet = detector.parseCidr("192.168.0.22");
        assertEquals(254, subnet.hosts().size());
        assertEquals("192.168.0.1", subnet.hosts().get(0));
        assertEquals("192.168.0.254", subnet.hosts().get(253));
    }
    @Test void rejectsInvalidCidr() { assertThrows(IllegalArgumentException.class, () -> detector.parseCidr("192.168.1.0/31")); }
}
