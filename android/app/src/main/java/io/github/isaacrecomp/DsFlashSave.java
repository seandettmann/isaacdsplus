package io.github.isaacrecomp;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;

/** Bounded AMF0 SharedObject reader. Conversion rules mirror tools/save_converter.html.
 * No scripts, external references, AMF3 or class instances are accepted. */
final class DsFlashSave {
    static final int LIMIT = 2 * 1024 * 1024;
    private final ByteBuffer input;
    private int budget = 65536;

    private DsFlashSave(byte[] bytes) {
        require(bytes.length <= LIMIT);
        input = ByteBuffer.wrap(bytes);
    }
    private static void require(boolean ok) {
        if (!ok) throw new IllegalArgumentException("Unsupported or incomplete Flash save");
    }
    private int u8() { return input.get() & 255; }
    private int u16() { return input.getShort() & 65535; }
    private String text(int n) {
        require(n >= 0 && n <= input.remaining());
        ByteBuffer bytes = input.slice();
        bytes.limit(n);
        input.position(input.position() + n);
        try { return StandardCharsets.UTF_8.newDecoder().decode(bytes).toString(); }
        catch (CharacterCodingException e) { throw new IllegalArgumentException(e); }
    }
    private String key() { return text(u16()); }
    private static String encoded(String s) {
        return s.getBytes(StandardCharsets.UTF_8).length + ":" + s;
    }
    private static String number(double value) {
        if (value == (long)value && Math.abs(value) <= 9007199254740991L)
            return "n" + (long)value + ";";
        return "n" + Double.toString(value) + ";";
    }
    private String object(int depth) {
        StringBuilder out = new StringBuilder();
        HashSet<String> keys = new HashSet<>();
        int count = 0;
        while (depth != 0 || input.hasRemaining()) {
            String k = key();
            if (depth != 0 && k.isEmpty()) { require(u8() == 9); break; }
            require(!k.isEmpty() && k.length() <= 256 && keys.add(k) && keys.size() <= 4096);
            String v = value(depth + 1, k);
            if (depth == 0) {
                require(u8() == 0);
                if (k.equals("wind") || k.equals("res")) continue;
                if (k.equals("qqal") && (v.equals("s4:AUTO") || v.equals("u") || v.equals("z")))
                    v = "s6:MEDIUM";
            }
            out.append(encoded(k)).append(v);
            count++;
        }
        return "o" + count + ":" + out;
    }
    private String array(int depth, boolean sparse, String key) {
        int n = input.getInt();
        require(n >= 0 && n <= budget);
        budget -= n;
        String[] entries = new String[n];
        if (sparse) {
            while (true) {
                String k = key();
                if (k.isEmpty()) { require(u8() == 9); break; }
                require(k.length() <= 6);
                int i = Integer.parseInt(k);
                require(i >= 0 && i < n && k.equals(Integer.toString(i)) && entries[i] == null);
                entries[i] = value(depth + 1, "");
            }
        } else {
            for (int i = 0; i < n; i++) entries[i] = value(depth + 1, "");
        }
        boolean holes = key.equals("cols") || key.equals("boss");
        StringBuilder out = new StringBuilder("a").append(n).append(':');
        for (String v : entries) out.append(v == null || (holes && v.equals("n0;")) ? "u" : v);
        return out.toString();
    }
    private String value(int depth, String key) {
        require(depth <= 24 && --budget >= 0);
        switch (u8()) {
            case 0: return number(input.getDouble());
            case 1: int b = u8(); require(b < 2); return b == 1 ? "t" : "f";
            case 2: return "s" + encoded(key());
            case 3: return object(depth);
            case 5: return "z";
            case 6: return "u";
            case 8: return array(depth, true, key);
            case 10: return array(depth, false, key);
            case 11: double date = input.getDouble(); u16(); return number(date);
            case 12: return "s" + encoded(text(input.getInt()));
            default: throw new IllegalArgumentException("Unsupported Flash data type");
        }
    }
    static byte[] convert(byte[] bytes) {
        DsFlashSave r = new DsFlashSave(bytes);
        try {
            require(r.u16() == 0xbf && r.input.getInt() == bytes.length - 6 &&
                    r.text(4).equals("TCSO") && r.u16() == 4 && r.input.getInt() == 0 &&
                    r.key().equals("so") && r.input.getInt() == 0);
            byte[] result = ("ISAACSO1" + r.object(0)).getBytes(StandardCharsets.UTF_8);
            DsProgress.saved(result, 114);
            return result;
        } catch (java.nio.BufferUnderflowException e) { throw new IllegalArgumentException(e); }
    }
}
