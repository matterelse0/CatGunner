package org.json;

import java.util.ArrayList;

/** Мини-шим org.json.JSONArray для десктоп-порта. */
public class JSONArray {

    private final ArrayList<Object> list = new ArrayList<>();

    public JSONArray() {
    }

    public JSONArray(String source) {
        Parser p = new Parser(source);
        p.expect('[');
        parseWith(p);
    }

    void parseWith(Parser p) {
        while (true) {
            char c = p.peek();
            if (c == ']' || c == '\0') return;
            list.add(p.parseValue());
            char n = p.peek();
            if (n == ',') {
                p.advance();
                continue;
            }
            if (n == ']') return;
        }
    }

    public JSONArray put(int value) {
        list.add(value);
        return this;
    }

    public JSONArray put(long value) {
        list.add(value);
        return this;
    }

    public int optInt(int index, int def) {
        Object o = (index >= 0 && index < list.size()) ? list.get(index) : null;
        return o instanceof Number ? ((Number) o).intValue() : def;
    }

    void appendTo(StringBuilder sb) {
        sb.append('[');
        boolean first = true;
        for (Object o : list) {
            if (!first) sb.append(',');
            first = false;
            JSONObject.appendValue(sb, o);
        }
        sb.append(']');
    }
}
