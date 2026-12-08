package org.json;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Test-only stand-in for Android's org.json.JSONObject (2026-12-08). Same public signatures for
 * the calls the app uses; insertion order is kept, as on Android. See JSONException for why.
 */
public class JSONObject {
    public static final Object NULL = new Object() {
        @Override public boolean equals(Object o) { return o == this || o == null; }
        @Override public int hashCode() { return 0; }
        @Override public String toString() { return "null"; }
    };

    final LinkedHashMap<String, Object> map = new LinkedHashMap<String, Object>();

    public JSONObject() {}

    public JSONObject(String json) throws JSONException {
        Object v = new JSONTokener(json).nextValue();
        if (!(v instanceof JSONObject)) throw new JSONException("Not a JSON object: " + json);
        map.putAll(((JSONObject) v).map);
    }

    public int length() { return map.size(); }

    public JSONObject put(String name, boolean value) throws JSONException { return putChecked(name, value); }
    public JSONObject put(String name, double value) throws JSONException { return putChecked(name, JSON.checkDouble(value)); }
    public JSONObject put(String name, int value) throws JSONException { return putChecked(name, value); }
    public JSONObject put(String name, long value) throws JSONException { return putChecked(name, value); }
    public JSONObject put(String name, Object value) throws JSONException {
        if (value == null) { map.remove(checkName(name)); return this; }
        if (value instanceof Number) JSON.checkDouble(((Number) value).doubleValue());
        return putChecked(name, value);
    }

    private JSONObject putChecked(String name, Object value) throws JSONException {
        map.put(checkName(name), value);
        return this;
    }

    private static String checkName(String name) throws JSONException {
        if (name == null) throw new JSONException("Names must be non-null");
        return name;
    }

    public Object remove(String name) { return map.remove(name); }
    public boolean has(String name) { return map.containsKey(name); }
    public boolean isNull(String name) { Object v = map.get(name); return v == null || v == NULL; }
    public Object opt(String name) { return map.get(name); }

    public Object get(String name) throws JSONException {
        Object v = map.get(name);
        if (v == null) throw new JSONException("No value for " + name);
        return v;
    }

    public boolean getBoolean(String name) throws JSONException {
        Boolean b = JSON.toBoolean(get(name));
        if (b == null) throw JSON.typeMismatch(name, get(name), "boolean");
        return b;
    }
    public boolean optBoolean(String name) { return optBoolean(name, false); }
    public boolean optBoolean(String name, boolean fallback) {
        Boolean b = JSON.toBoolean(opt(name));
        return b != null ? b : fallback;
    }

    public double getDouble(String name) throws JSONException {
        Double d = JSON.toDouble(get(name));
        if (d == null) throw JSON.typeMismatch(name, get(name), "double");
        return d;
    }
    public double optDouble(String name) { return optDouble(name, Double.NaN); }
    public double optDouble(String name, double fallback) {
        Double d = JSON.toDouble(opt(name));
        return d != null ? d : fallback;
    }

    public int getInt(String name) throws JSONException {
        Integer i = JSON.toInteger(get(name));
        if (i == null) throw JSON.typeMismatch(name, get(name), "int");
        return i;
    }
    public int optInt(String name) { return optInt(name, 0); }
    public int optInt(String name, int fallback) {
        Integer i = JSON.toInteger(opt(name));
        return i != null ? i : fallback;
    }

    public long getLong(String name) throws JSONException {
        Long l = JSON.toLong(get(name));
        if (l == null) throw JSON.typeMismatch(name, get(name), "long");
        return l;
    }
    public long optLong(String name) { return optLong(name, 0L); }
    public long optLong(String name, long fallback) {
        Long l = JSON.toLong(opt(name));
        return l != null ? l : fallback;
    }

    public String getString(String name) throws JSONException {
        String s = JSON.toString(get(name));
        if (s == null) throw JSON.typeMismatch(name, get(name), "String");
        return s;
    }
    public String optString(String name) { return optString(name, ""); }
    public String optString(String name, String fallback) {
        String s = JSON.toString(opt(name));
        return s != null ? s : fallback;
    }

    public JSONArray getJSONArray(String name) throws JSONException {
        Object v = get(name);
        if (v instanceof JSONArray) return (JSONArray) v;
        throw JSON.typeMismatch(name, v, "JSONArray");
    }
    public JSONArray optJSONArray(String name) {
        Object v = opt(name);
        return v instanceof JSONArray ? (JSONArray) v : null;
    }

    public JSONObject getJSONObject(String name) throws JSONException {
        Object v = get(name);
        if (v instanceof JSONObject) return (JSONObject) v;
        throw JSON.typeMismatch(name, v, "JSONObject");
    }
    public JSONObject optJSONObject(String name) {
        Object v = opt(name);
        return v instanceof JSONObject ? (JSONObject) v : null;
    }

    public Iterator<String> keys() { return new ArrayList<String>(map.keySet()).iterator(); }

    public JSONArray names() {
        if (map.isEmpty()) return null;
        JSONArray a = new JSONArray();
        for (String k : map.keySet()) a.put(k);
        return a;
    }

    @Override public String toString() {
        StringBuilder sb = new StringBuilder();
        JSON.write(sb, this, 0, 0);
        return sb.toString();
    }

    public String toString(int indentSpaces) throws JSONException {
        StringBuilder sb = new StringBuilder();
        JSON.write(sb, this, indentSpaces, 0);
        return sb.toString();
    }

    public static String quote(String data) {
        StringBuilder sb = new StringBuilder();
        JSON.quote(sb, data);
        return sb.toString();
    }

    Map<String, Object> entries() { return map; }
}
