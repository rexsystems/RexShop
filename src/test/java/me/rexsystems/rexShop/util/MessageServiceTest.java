package me.rexsystems.rexShop.util;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageServiceTest {

    @Test
    void configValuesKeepTheirTags() {
        String out = MessageService.fill("{item} {trend}", Map.of("item", "<aqua>Diamond", "trend", "<red>▲ 3%"));
        assertEquals("<aqua>Diamond <red>▲ 3%", out);
    }

    @Test
    void playerTextIsEscaped() {
        String out = MessageService.fill("{player} {input}", Map.of("player", "<red>Bob", "input", "<bold>x"));
        // MiniMessage escapes a tag with a backslash, so it prints as text instead of coloring.
        assertTrue(out.contains("\\<red>Bob"));
        assertTrue(out.contains("\\<bold>x"));
    }
}
