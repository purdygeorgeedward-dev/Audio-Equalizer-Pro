package org.json;

/** Test-only stand-in for Android's org.json.JSONTokener: a small JSON parser (2026-12-08). */
public class JSONTokener {
    private final String in;
    private int pos;

    public JSONTokener(String in) {
        if (in != null && in.startsWith("﻿")) in = in.substring(1);
        this.in = in == null ? "" : in;
    }

    public Object nextValue() throws JSONException {
        char c = nextClean();
        switch (c) {
            case 0: throw new JSONException("End of input at character " + pos);
            case '{': return readObject();
            case '[': return readArray();
            case '"': case '\'': return nextString(c);
            default: pos--; return readLiteral();
        }
    }

    private char nextClean() {
        while (pos < in.length()) {
            char c = in.charAt(pos++);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') continue;
            if (c == '/' && pos < in.length() && in.charAt(pos) == '/') {
                while (pos < in.length() && in.charAt(pos) != '\n' && in.charAt(pos) != '\r') pos++;
                continue;
            }
            if (c == '/' && pos < in.length() && in.charAt(pos) == '*') {
                int end = in.indexOf("*/", pos + 1);
                pos = end < 0 ? in.length() : end + 2;
                continue;
            }
            return c;
        }
        return 0;
    }

    private String nextString(char quote) throws JSONException {
        StringBuilder sb = new StringBuilder();
        while (pos < in.length()) {
            char c = in.charAt(pos++);
            if (c == quote) return sb.toString();
            if (c == '\\') {
                if (pos >= in.length()) break;
                char e = in.charAt(pos++);
                switch (e) {
                    case 'u':
                        if (pos + 4 > in.length()) throw new JSONException("Unterminated escape");
                        sb.append((char) Integer.parseInt(in.substring(pos, pos + 4), 16));
                        pos += 4;
                        break;
                    case 't': sb.append('\t'); break;
                    case 'b': sb.append('\b'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 'f': sb.append('\f'); break;
                    default: sb.append(e);
                }
            } else {
                sb.append(c);
            }
        }
        throw new JSONException("Unterminated string");
    }

    private Object readLiteral() throws JSONException {
        int start = pos;
        while (pos < in.length() && "{}[]/\\:,=;# \t\f\r\n".indexOf(in.charAt(pos)) < 0) pos++;
        String s = in.substring(start, pos);
        if (s.isEmpty()) throw new JSONException("Expected literal value at character " + pos);
        if ("null".equalsIgnoreCase(s)) return JSONObject.NULL;
        if ("true".equalsIgnoreCase(s)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(s)) return Boolean.FALSE;
        if (s.indexOf('.') < 0 && s.indexOf('e') < 0 && s.indexOf('E') < 0) {
            try {
                long l = Long.parseLong(s);
                if (l <= Integer.MAX_VALUE && l >= Integer.MIN_VALUE) return (int) l;
                return l;
            } catch (NumberFormatException ignored) {}
        }
        try { return Double.valueOf(s); } catch (NumberFormatException ignored) {}
        return s;
    }

    private JSONObject readObject() throws JSONException {
        JSONObject o = new JSONObject();
        char first = nextClean();
        if (first == '}') return o;
        if (first != 0) pos--;
        while (true) {
            Object name = nextValue();
            if (!(name instanceof String)) throw new JSONException("Names must be strings, got " + name);
            char sep = nextClean();
            if (sep != ':' && sep != '=') throw new JSONException("Expected ':' after " + name);
            if (sep == '=' && pos < in.length() && in.charAt(pos) == '>') pos++;
            o.put((String) name, nextValue());
            char c = nextClean();
            if (c == '}') return o;
            if (c != ',' && c != ';') throw new JSONException("Unterminated object at character " + pos);
        }
    }

    private JSONArray readArray() throws JSONException {
        JSONArray a = new JSONArray();
        boolean hasTrailingSeparator = false;
        while (true) {
            char c = nextClean();
            switch (c) {
                case 0: throw new JSONException("Unterminated array");
                case ']':
                    if (hasTrailingSeparator) a.put((Object) null);
                    return a;
                case ',': case ';':
                    a.put((Object) null);
                    hasTrailingSeparator = true;
                    continue;
                default:
                    pos--;
            }
            a.put(nextValue());
            c = nextClean();
            if (c == ']') return a;
            if (c != ',' && c != ';') throw new JSONException("Unterminated array");
            hasTrailingSeparator = true;
        }
    }
}
