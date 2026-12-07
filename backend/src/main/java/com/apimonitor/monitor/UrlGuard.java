package com.apimonitor.monitor;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import org.springframework.stereotype.Component;

@Component
public class UrlGuard {

    public void validate(String url) {
        URI uri = URI.create(url.trim());
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("Only http and https URLs are allowed");
        }
        if (uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("URL must have a valid host and no credentials");
        }
        try {
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                if (isBlocked(address)) {
                    throw new IllegalArgumentException("URL points to a private or reserved address");
                }
            }
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Host could not be resolved");
        }
    }

    private boolean isBlocked(InetAddress address) {
        if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] b = address.getAddress();
        int first = b[0] & 0xFF;   // Java bytes are signed, so convert to 0-255
        int second = b[1] & 0xFF;
        if (address instanceof Inet4Address) {
            return first == 0
                    || (first == 100 && second >= 64 && second <= 127)  // carrier-grade NAT
                    || (first == 198 && (second == 18 || second == 19)) // benchmarking
                    || first >= 240;                                    // reserved
        }
        boolean globalUnicast = (first & 0xE0) == 0x20;        // public IPv6 is 2000::/3
        boolean sixToFour = first == 0x20 && second == 0x02;   // can wrap a private IPv4
        return !globalUnicast || sixToFour;
    }
}