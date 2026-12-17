package com.buddyapps.kokerqualizer;

import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class RadioNowPlayingTests {
    private static void eq(Object want, Object actual) {
        if (!want.equals(actual)) throw new AssertionError("expected " + want + ", got " + actual);
    }

    public static void main(String[] args) throws Exception {
        RadioNowPlaying named = RadioNowPlaying.parse("StreamTitle='The Cure - Just Like Heaven';StreamUrl='';");
        eq("The Cure", named.artist);
        eq("Just Like Heaven", named.title);
        RadioNowPlaying unattributed = RadioNowPlaying.parse("StreamTitle='News at 10';");
        eq("", unattributed.artist);
        eq("News at 10", unattributed.title);
        eq("Friday I'm In Love", RadioNowPlaying.parse("StreamTitle='The Cure - Friday I'm In Love';").title);
        eq("", RadioNowPlaying.parse("StreamTitle='';").title);
        RadioNowPlaying ad = RadioNowPlaying.parse(
                "StreamTitle='adlmain - Commercial Break - https://d3d86ek.example/ad.mp3';");
        eq("", ad.artist);
        eq("Commercial Break", ad.title);
        eq("Commercial Break", RadioNowPlaying.parse(
                "StreamTitle='Commercial Break: https://example.com/ad';").title);
        for (String raw : new String[]{"adlmain", "ADLMAIN - https://example.com/ad",
                "adlmain - opaque-ad-id", "https://example.com/live", "www.example.com/live"}) {
            RadioNowPlaying fallback = RadioNowPlaying.parse("StreamTitle='" + raw + "';");
            eq("", fallback.artist);
            eq("", fallback.title);
        }
        RadioNowPlaying songWithLink = RadioNowPlaying.parse(
                "StreamTitle='The Cure - Just Like Heaven - https://example.com/promo';");
        eq("The Cure", songWithLink.artist);
        eq("Just Like Heaven", songWithLink.title);
        eq("106.7", RadioNowPlaying.channel("KROQ 106.7"));
        eq("90.3", RadioNowPlaying.channel("KEXP 90.3"));
        eq("98.5", RadioNowPlaying.channel("Example 98.5 FM"));
        eq("33", RadioNowPlaying.channel("SiriusXM Channel 33"));
        eq("", RadioNowPlaying.channel("Jazz24"));
        HttpServer fixture = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        fixture.createContext("/radio", x -> {
            if (!"1".equals(x.getRequestHeaders().getFirst("Icy-MetaData"))) {
                x.sendResponseHeaders(400, -1);
                x.close();
                return;
            }
            x.getResponseHeaders().set("Icy-MetaInt", "16");
            byte[] title = "StreamTitle='Françoise Hardy - Voilà';".getBytes(StandardCharsets.UTF_8);
            int blocks = (title.length + 15) / 16;
            ByteArrayOutputStream response = new ByteArrayOutputStream();
            response.write(new byte[16]);
            response.write(0); // No update in the first metadata slot.
            response.write(new byte[16]);
            response.write(blocks);
            response.write(title);
            response.write(new byte[blocks * 16 - title.length]);
            byte[] data = response.toByteArray();
            x.sendResponseHeaders(200, data.length);
            try { x.getResponseBody().write(data); } finally { x.close(); }
        });
        fixture.createContext("/no-meta", x -> {
            x.sendResponseHeaders(200, -1);
            x.close();
        });
        fixture.createContext("/too-large", x -> {
            x.getResponseHeaders().set("Icy-MetaInt", "999999");
            x.sendResponseHeaders(200, -1);
            x.close();
        });
        fixture.createContext("/redirect", x -> {
            x.getResponseHeaders().set("Location", "/radio");
            x.sendResponseHeaders(302, -1);
            x.close();
        });
        fixture.start();
        try {
            String base = "http://127.0.0.1:" + fixture.getAddress().getPort();
            RadioNowPlaying.Probe result = RadioNowPlaying.fetch(base + "/redirect", "RadioFixture");
            eq(true, result.supported);
            eq("Françoise Hardy", result.metadata.artist);
            eq("Voilà", result.metadata.title);
            eq(false, RadioNowPlaying.fetch(base + "/no-meta", "RadioFixture").supported);
            eq(false, RadioNowPlaying.fetch(base + "/too-large", "RadioFixture").supported);
        } finally {
            fixture.stop(0);
        }
        System.out.println("RadioNowPlayingTests passed");
    }
}
