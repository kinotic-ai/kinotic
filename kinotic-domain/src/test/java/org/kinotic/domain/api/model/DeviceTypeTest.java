package org.kinotic.domain.api.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class DeviceTypeTest {

    @Test
    public void aPhoneIsMobile() {
        assertEquals(DeviceType.MOBILE, DeviceType.fromUserAgent(
                "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1"));
        assertEquals(DeviceType.MOBILE, DeviceType.fromUserAgent(
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"));
    }

    @Test
    public void aTabletIsTablet() {
        assertEquals(DeviceType.TABLET, DeviceType.fromUserAgent(
                "Mozilla/5.0 (iPad; CPU OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1"));
        assertEquals(DeviceType.TABLET, DeviceType.fromUserAgent(
                "Mozilla/5.0 (Linux; Android 14; SM-X710) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"));
    }

    @Test
    public void aDesktopBrowserIsDesktop() {
        assertEquals(DeviceType.DESKTOP, DeviceType.fromUserAgent(
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"));
        assertEquals(DeviceType.DESKTOP, DeviceType.fromUserAgent(
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:127.0) Gecko/20100101 Firefox/127.0"));
    }

    @Test
    public void noAgentIsUnknown() {
        assertEquals(DeviceType.UNKNOWN, DeviceType.fromUserAgent(null));
        assertEquals(DeviceType.UNKNOWN, DeviceType.fromUserAgent("  "));
    }
}
