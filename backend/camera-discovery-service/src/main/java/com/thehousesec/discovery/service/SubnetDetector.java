package com.thehousesec.discovery.service;
import org.slf4j.*; import org.springframework.stereotype.Component;
import java.net.*; import java.util.*;
/** Detects the local IPv4 subnet (or parses a configured CIDR) and expands host addresses. */
@Component public class SubnetDetector {
    private static final Logger log = LoggerFactory.getLogger(SubnetDetector.class);
    private static final int MAX_HOSTS = 1024; // safety cap: never scan more than a /22 worth of hosts
    public record Subnet(String cidr, List<String> hosts) {}

    public Subnet resolve(String configuredCidr) {
        if (configuredCidr != null && !configuredCidr.isBlank()) return parseCidr(configuredCidr.trim());
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    if (ia.getAddress() instanceof Inet4Address ip && ip.isSiteLocalAddress()) {
                        int prefix = ia.getNetworkPrefixLength();
                        long network = toLong(ip) & mask(prefix);
                        String cidr = toIp(network) + "/" + prefix;
                        log.info("Auto-detected subnet {} on interface {} (this host: {})", cidr, ni.getName(), ip.getHostAddress());
                        return expand(cidr, network, prefix);
                    }
                }
            }
        } catch (Exception e) { log.warn("Subnet auto-detection failed: {}", e.getMessage()); }
        throw new IllegalStateException("Could not auto-detect subnet. Set DISCOVERY_SUBNET=192.168.1.0/24");
    }
    public Subnet parseCidr(String cidr) {
        // Accept a plain IP (e.g. 192.168.0.22) or range start: scan its /24.
        if (!cidr.contains("/")) cidr = cidr + "/24";
        String[] parts = cidr.split("/");
        if (parts.length != 2) throw new IllegalArgumentException("Invalid CIDR: " + cidr);
        int prefix = Integer.parseInt(parts[1]);
        if (prefix < 16 || prefix > 30) throw new IllegalArgumentException("CIDR prefix must be /16../30: " + cidr);
        long network = toLong(parseIp(parts[0])) & mask(prefix);
        return expand(cidr, network, prefix);
    }
    private Subnet expand(String cidr, long network, int prefix) {
        long total = (1L << (32 - prefix)) - 2; // exclude network + broadcast
        long count = Math.min(total, MAX_HOSTS);
        if (total > MAX_HOSTS) log.warn("Subnet {} has {} hosts; capping scan at first {}", cidr, total, MAX_HOSTS);
        List<String> hosts = new ArrayList<>((int) count);
        for (long i = 1; i <= count; i++) hosts.add(toIp(network + i));
        return new Subnet(cidr, hosts);
    }
    static long mask(int prefix) { return prefix == 0 ? 0 : (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL; }
    static long toLong(InetAddress ip) { long v = 0; for (byte b : ip.getAddress()) v = (v << 8) | (b & 0xFF); return v; }
    static InetAddress parseIp(String ip) {
        try { return InetAddress.getByName(ip); } catch (Exception e) { throw new IllegalArgumentException("Invalid IP: " + ip); } }
    static String toIp(long v) { return ((v >> 24) & 255) + "." + ((v >> 16) & 255) + "." + ((v >> 8) & 255) + "." + (v & 255); }
}
