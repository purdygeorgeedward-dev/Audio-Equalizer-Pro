package org.json;

import java.util.ArrayList;
import java.util.List;

/** Test-only stand-in for Android's org.json.JSONArray (2026-12-08). See JSONException. */
public class JSONArray {
    final List<Object> values = new ArrayList<Object>();

    public JSONArray() {}

    public JSONArray(String json) throws JSONException {
        Object v = new JSONTokener(json).nextValue();
        if (!(v instanceof JSONArray)) throw new JSONException("Not a JSON array: " + json);
        values.addAll(((JSONArray) v).values);
    }

    public int length() { return values.size(); }

    public JSONArray put(boolean value) { values.add(value); return this; }
    public JSONArray put(double value) throws JSONException { values.add(JSON.checkDouble(value)); return this; }
    public JSONArray put(int value) { values.add(value); return this; }
    public JSONArray put(long value) { values.add(value); return this; }
    public JSONArray put(Object value) { values.add(value); return this; }

    public JSONArray put(int index, Object value) throws JSONException {
        if (index < 0) throw new JSONException("Index " + index + " out of range");
        if (value instanceof Number) JSON.checkDouble(((Number) value).doubleValue());
        while (values.size() <= index) values.add(null);
        values.set(index, value);
        return this;
    }

    public Object remove(int index) {
        return index >= 0 && index < values.size() ? values.remove(index) : null;
    }

    public boolean isNull(int index) { Object v = opt(index); return v == null || v == JSONObject.NULL; }

    public Object opt(int index) {
        return index >= 0 && index < values.size() ? values.get(index) : null;
    }

    public Object get(int index) throws JSONException {
        Object v = opt(index);
        if (v == null) throw new JSONException("Value at " + index + " is null or out of range");
        return v;
    }

    public boolean getBoolean(int index) throws JSONException {
        Boolean b = JSON.toBoolean(get(index));
        if (b == null) throw JSON.typeMismatch(index, get(index), "boolean");
        return b;
    }
    public boolean optBoolean(int index) { return optBoolean(index, false); }
    public boolean optBoolean(int index, boolean fallback) {
        Boolean b = JSON.toBoolean(opt(index));
        return b != null ? b : fallback;
    }

    public double getDouble(int index) throws JSONException {
        Double d = JSON.toDouble(get(index));
        if (d == null) throw JSON.typeMismatch(index, get(index), "double");
        return d;
    }
    public double optDouble(int index) { return optDouble(index, Double.NaN); }
    public double optDouble(int index, double fallback) {
        Double d = JSON.toDouble(opt(index));
        return d != null ? d : fallback;
    }

    public int getInt(int index) throws JSONException {
        Integer i = JSON.toInteger(get(index));
        if (i == null) throw JSON.typeMismatch(index, get(index), "int");
        return i;
    }
    public int optInt(int index) { return optInt(index, 0); }
    public int optInt(int index, int fallback) {
        Integer i = JSON.toInteger(opt(index));
        return i != null ? i : fallback;
    }

    public long getLong(int index) throws JSONException {
        Long l = JSON.toLong(get(index));
        if (l == null) throw JSON.typeMismatch(index, get(index), "long");
        return l;
    }
    public long optLong(int index) { return optLong(index, 0L); }
    public long optLong(int index, long fallback) {
        Long l = JSON.toLong(opt(index));
        return l != null ? l : fallback;
    }

    public String getString(int index) throws JSONException {
        String s = JSON.toString(get(index));
        if (s == null) throw JSON.typeMismatch(index, get(index), "String");
        return s;
    }
    public String optString(int index) { return optString(index, ""); }
    public String optString(int index, String fallback) {
        String s = JSON.toString(opt(index));
        return s != null ? s : fallback;
    }

    public JSONArray getJSONArray(int index) throws JSONException {
        Object v = get(index);
        if (v instanceof JSONArray) return (JSONArray) v;
        throw JSON.typeMismatch(index, v, "JSONArray");
    }
    public JSONArray optJSONArray(int index) {
        Object v = opt(index);
        return v instanceof JSONArray ? (JSONArray) v : null;
    }

    public JSONObject getJSONObject(int index) throws JSONException {
        Object v = get(index);
        if (v instanceof JSONObject) return (JSONObject) v;
        throw JSON.typeMismatch(index, v, "JSONObject");
    }
    public JSONObject optJSONObject(int index) {
        Object v = opt(index);
        return v instanceof JSONObject ? (JSONObject) v : null;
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
}
