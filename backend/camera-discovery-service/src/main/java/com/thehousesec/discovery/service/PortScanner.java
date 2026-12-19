package com.thehousesec.discovery.service;
import org.springframework.stereotype.Component;
import java.net.*; import java.util.*;
/** Fast TCP connect scan with a hard per-port timeout. */
@Component public class PortScanner {
    public List<Integer> scan(String ip, List<Integer> ports, int timeoutMs) {
        List<Integer> open = new ArrayList<>();
        for (int port : ports) if (isOpen(ip, port, timeoutMs)) open.add(port);
        return open;
    }
    public boolean isOpen(String ip, int port, int timeoutMs) {
        try (Socket s = new Socket()) { s.connect(new InetSocketAddress(ip, port), timeoutMs); return true; }
        catch (Exception e) { return false; }
    }
}
