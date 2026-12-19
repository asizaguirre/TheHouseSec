package com.thehousesec.discovery.service;
import org.slf4j.*; import org.springframework.stereotype.Component;
import java.io.*; import java.net.*; import java.nio.charset.StandardCharsets; import java.util.Base64;
/**
 * Speaks just enough RTSP to tell whether a path exists:
 * DESCRIBE with Basic auth. 200 + SDP {@code m=video} = real stream,
 * 401 = path likely exists but credentials/digest are required,
 * 404 = path does not exist on this camera.
 */
@Component public class RtspProbe {
    private static final Logger log = LoggerFactory.getLogger(RtspProbe.class);
    public record ProbeResult(int status, boolean hasVideoSdp) {}
    public ProbeResult probe(String ip, int port, String path, String user, String pass, int timeoutMs) {
        String url = "rtsp://" + ip + ":" + port + path;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(ip, port), timeoutMs);
            socket.setSoTimeout(timeoutMs);
            String auth = Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
            String req = "DESCRIBE " + url + " RTSP/1.0\r\nCSeq: 1\r\nAccept: application/sdp\r\n"
                    + "Authorization: Basic " + auth + "\r\nUser-Agent: TheHouseSec-Discovery\r\n\r\n";
            socket.getOutputStream().write(req.getBytes(StandardCharsets.UTF_8));
            socket.getOutputStream().flush();
            String response = readAvailable(socket.getInputStream(), 8192);
            int status = parseStatus(response);
            boolean video = response.contains("m=video");
            log.debug("RTSP probe {} -> {} (video SDP: {})", url, status, video);
            return new ProbeResult(status, video);
        } catch (SocketTimeoutException e) {
            log.debug("RTSP probe {} timed out after {}ms", url, timeoutMs); return new ProbeResult(-1, false);
        } catch (IOException e) {
            log.debug("RTSP probe {} failed: {}", url, e.getMessage()); return new ProbeResult(-1, false);
        }
    }
    private static String readAvailable(InputStream in, int max) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[2048]; int n;
        try { while (buf.size() < max && (n = in.read(chunk)) != -1) {
                buf.write(chunk, 0, n);
                if (buf.toString(StandardCharsets.UTF_8).contains("\r\n\r\n") && buf.size() > 200) break;
              } } catch (SocketTimeoutException ignored) { /* use what arrived */ }
        return buf.toString(StandardCharsets.UTF_8);
    }
    private static int parseStatus(String response) {
        try { String first = response.lines().findFirst().orElse("");
              String[] parts = first.split(" "); return parts.length > 1 ? Integer.parseInt(parts[1]) : -1; }
        catch (Exception e) { return -1; }
    }
}
