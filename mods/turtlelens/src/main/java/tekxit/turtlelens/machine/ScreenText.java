package tekxit.turtlelens.machine;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A view turned into short lines of text, for Energy Control panels, the live feed's one-line
 * summaries and the server console. Each line starts with its section letter and a bar:
 * H| heading, S| slot, B| progress bar, E| energy or tank, N| saved number.
 */
public final class ScreenText {

    private static final NumberFormat NF = NumberFormat.getIntegerInstance(Locale.US);

    private ScreenText() {
    }

    @SuppressWarnings("unchecked")
    public static List<String> lines(Map<String, Object> v) {
        List<String> out = new ArrayList<>();
        out.add("H|" + v.get("name") + " at " + v.get("x") + " " + v.get("y") + " " + v.get("z"));
        Object res = v.get("result");
        if (res instanceof Map) {
            Map<String, Object> r = (Map<String, Object>) res;
            out.add("H|Last action: " + r.get("action") + ", moved " + r.get("moved"));
        }
        Object sc = v.get("screen");
        if (sc instanceof Map) {
            Map<String, Object> s = (Map<String, Object>) sc;
            if (Boolean.TRUE.equals(s.get("open"))) {
                Object p = s.get("progress");
                if (p != null) out.add("B|Progress " + p + "%");
                for (Object o : (List<Object>) s.get("slots")) {
                    Map<String, Object> e = (Map<String, Object>) o;
                    if (e.get("item") != null) out.add("S|Slot " + e.get("slot") + ": " + e.get("label") + " x" + e.get("count"));
                }
                for (Object o : (List<Object>) s.get("bars")) {
                    Map<String, Object> e = (Map<String, Object>) o;
                    Object n = e.get("name");
                    out.add("B|" + (n != null ? n : "Bar " + e.get("id")) + ": " + num(e.get("value")));
                }
            } else {
                out.add("H|No screen: " + s.get("why"));
            }
        }
        Object en = v.get("energy");
        if (en instanceof Map) {
            Map<String, Object> e = (Map<String, Object>) en;
            out.add("E|Energy " + num(e.get("stored")) + " / " + num(e.get("capacity")) + " FE");
        }
        Object tanks = v.get("tanks");
        if (tanks instanceof List) {
            for (Object o : (List<Object>) tanks) {
                Map<String, Object> t = (Map<String, Object>) o;
                Object label = t.get("label");
                out.add("E|" + (label != null ? label : "Empty tank") + " " + num(t.get("amount")) + " / " + num(t.get("capacity")) + " mB");
            }
        }
        Object nums = v.get("numbers");
        if (nums instanceof Map) {
            for (Map.Entry<String, Object> e : ((Map<String, Object>) nums).entrySet()) out.add("N|" + e.getKey() + " " + num(e.getValue()));
        }
        return out;
    }

    /** One line for the events log and the console. */
    @SuppressWarnings("unchecked")
    public static String summary(Map<String, Object> v) {
        StringBuilder b = new StringBuilder();
        b.append(v.get("name")).append(" @ ").append(v.get("x")).append(',').append(v.get("y")).append(',').append(v.get("z"));
        Object sc = v.get("screen");
        if (sc instanceof Map) {
            Map<String, Object> s = (Map<String, Object>) sc;
            if (Boolean.TRUE.equals(s.get("open"))) {
                if (s.get("progress") != null) b.append(" | ").append(s.get("progress")).append('%');
                int shown = 0;
                for (Object o : (List<Object>) s.get("slots")) {
                    Map<String, Object> e = (Map<String, Object>) o;
                    if (e.get("item") == null) continue;
                    if (shown++ == 4) {
                        b.append(" ...");
                        break;
                    }
                    b.append(" | ").append(e.get("label")).append(" x").append(e.get("count"));
                }
            } else {
                b.append(" | no screen");
            }
        }
        Object en = v.get("energy");
        if (en instanceof Map) b.append(" | ").append(num(((Map<String, Object>) en).get("stored"))).append(" FE");
        Object res = v.get("result");
        if (res instanceof Map) b.append(" | did ").append(((Map<String, Object>) res).get("action"));
        return b.toString();
    }

    static String num(Object o) {
        if (o instanceof Double || o instanceof Float) {
            double d = ((Number) o).doubleValue();
            return d == Math.rint(d) && Math.abs(d) < 1e15 ? NF.format((long) d) : String.format(Locale.US, "%.2f", d);
        }
        if (o instanceof Number) return NF.format(((Number) o).longValue());
        return String.valueOf(o);
    }
}
