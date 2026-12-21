package com.gak.user.support;

import jakarta.servlet.http.HttpServletRequest;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

/** 仅使用内网反代转发的地址。IP 字面量校验不会触发 DNS 查询。 */
public final class ClientIpResolver {
    private ClientIpResolver() {
    }

    public static String resolve(HttpServletRequest request) {
        InetAddress peer = parse(request.getRemoteAddr());
        if (peer == null) {
            return "unknown";
        }
        if (peer.isLoopbackAddress() || (peer instanceof Inet4Address && peer.isSiteLocalAddress())) {
            InetAddress realIp = parse(request.getHeader("X-Real-IP"));
            if (realIp != null) {
                return realIp.getHostAddress();
            }
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null) {
                // 默认反代追加直连地址，取最右侧可避免采信调用方预填的条目。
                InetAddress fallback = parse(forwarded.substring(forwarded.lastIndexOf(',') + 1));
                if (fallback != null) {
                    return fallback.getHostAddress();
                }
            }
        }
        return peer.getHostAddress();
    }

    private static InetAddress parse(String value) {
        if (value == null || value.length() > 64) {
            return null;
        }
        String literal = value.trim();
        try {
            if (literal.matches("(?:[0-9]{1,3}\\.){3}[0-9]{1,3}")) {
                return parseIpv4(literal);
            }
            return literal.contains(":") && literal.matches("[0-9a-fA-F:.]+")
                    ? InetAddress.getByName(literal) : null;
        } catch (UnknownHostException exception) {
            return null;
        }
    }

    private static InetAddress parseIpv4(String literal) throws UnknownHostException {
        String[] octets = literal.split("\\.");
        byte[] address = new byte[octets.length];
        for (int index = 0; index < octets.length; index++) {
            int octet = Integer.parseInt(octets[index]);
            if (octet > 255) {
                return null;
            }
            address[index] = (byte) octet;
        }
        return InetAddress.getByAddress(address);
    }
}
