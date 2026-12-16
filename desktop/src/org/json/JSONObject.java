package org.json;

/** Мини-шим org.json для десктоп-порта: только то, что использует SaveManager. */
public class JSONObject {

    private final java.util.LinkedHashMap<String, Object> map = new java.util.LinkedHashMap<>();

    public JSONObject() {
    }

    public JSONObject(String source) {
        Parser p = new Parser(source);
        p.expect('{');
        parseWith(p);
    }

    void parseWith(Parser p) {
        while (true) {
            char c = p.peek();
            if (c == '}' || c == '\0') return;
            String key = p.parseString();
            p.expect(':');
            map.put(key, p.parseValue());
            char n = p.peek();
            if (n == ',') {
                p.advance();
                continue;
            }
            if (n == '}') return;
        }
    }

    public JSONObject put(String key, double value) {
        map.put(key, value);
        return this;
    }

    public JSONObject put(String key, long value) {
        map.put(key, value);
        return this;
    }

    public JSONObject put(String key, int value) {
        map.put(key, value);
        return this;
    }

    public JSONObject put(String key, String value) {
        map.put(key, value);
        return this;
    }

    public JSONObject put(String key, JSONArray value) {
        map.put(key, value);
        return this;
    }

    public double optDouble(String key, double def) {
        Object o = map.get(key);
        return o instanceof Number ? ((Number) o).doubleValue() : def;
    }

    public long optLong(String key, long def) {
        Object o = map.get(key);
        return o instanceof Number ? ((Number) o).longValue() : def;
    }

    public int optInt(String key, int def) {
        Object o = map.get(key);
        return o instanceof Number ? ((Number) o).intValue() : def;
    }

    public String optString(String key, String def) {
        Object o = map.get(key);
        return o instanceof String ? (String) o : def;
    }

    public JSONArray optJSONArray(String key) {
        Object o = map.get(key);
        return o instanceof JSONArray ? (JSONArray) o : null;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (java.util.Map.Entry<String, Object> e : map.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            appendQuoted(sb, e.getKey());
            sb.append(':');
            appendValue(sb, e.getValue());
        }
        return sb.append('}').toString();
    }

    static void appendValue(StringBuilder sb, Object o) {
        if (o == null) {
            sb.append("null");
        } else if (o instanceof Double || o instanceof Float) {
            double d = ((Number) o).doubleValue();
            if (d == Math.rint(d) && !Double.isInfinite(d) && Math.abs(d) < 1e15) {
                sb.append((long) d);
            } else {
                sb.append(d);
            }
        } else if (o instanceof JSONArray) {
            ((JSONArray) o).appendTo(sb);
        } else if (o instanceof JSONObject) {
            sb.append(o.toString());
        } else if (o instanceof Number) {
            sb.append(o.toString());
        } else {
            appendQuoted(sb, o.toString());
        }
    }

    static void appendQuoted(StringBuilder sb, String s) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format(java.util.Locale.US, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }
}
