package org.json;

/** Простой JSON-парсер для мини-шима (объекты, массивы, строки, числа). */
final class Parser {

    private final String s;
    private int i;

    Parser(String source) {
        this.s = source;
    }

    char peek() {
        skipWs();
        return i < s.length() ? s.charAt(i) : '\0';
    }

    void advance() {
        i++;
    }

    void skipWs() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    void expect(char c) {
        skipWs();
        if (i >= s.length() || s.charAt(i) != c) {
            throw new IllegalStateException("JSON: expected '" + c + "' at " + i);
        }
        i++;
    }

    Object parseValue() {
        char c = peek();
        if (c == '{') {
            i++;
            JSONObject o = new JSONObject();
            o.parseWith(this);
            expect('}');
            return o;
        }
        if (c == '[') {
            i++;
            JSONArray a = new JSONArray();
            a.parseWith(this);
            expect(']');
            return a;
        }
        if (c == '"') return parseString();
        return parseNumber();
    }

    String parseString() {
        expect('"');
        StringBuilder sb = new StringBuilder();
        while (i < s.length()) {
            char ch = s.charAt(i++);
            if (ch == '\\') {
                char e = s.charAt(i++);
                switch (e) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'u':
                        sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        i += 4;
                        break;
                    default: sb.append(e);
                }
            } else if (ch == '"') {
                return sb.toString();
            } else {
                sb.append(ch);
            }
        }
        throw new IllegalStateException("JSON: unterminated string");
    }

    Double parseNumber() {
        skipWs();
        int start = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        return Double.parseDouble(s.substring(start, i));
    }
}
