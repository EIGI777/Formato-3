package com.fx;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Motor genérico de almacenamiento local offline (sin reglas de negocio).
 */
public class local {

    private static final String PF = "fx_local_db";
    private static final String K_DB = "db_json";
    private static final String K_Q = "queue_json";
    private static final String K_SES = "session_json";

    private final SharedPreferences sp;

    public local(Context ctx) {
        this.sp = ctx.getApplicationContext().getSharedPreferences(PF, Context.MODE_PRIVATE);
    }

    public synchronized JSONObject getDb() {
        try {
            return new JSONObject(sp.getString(K_DB, "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public synchronized void saveDb(JSONObject db) {
        sp.edit().putString(K_DB, db == null ? "{}" : db.toString()).apply();
    }

    public boolean buscarHoja(String name) {
        return name != null && getDb().has(name);
    }

    public void crearHoja(String name) {
        if (name == null || name.trim().isEmpty()) return;
        JSONObject db = getDb();
        if (!db.has(name)) {
            putObj(db, name, new JSONArray());
            saveDb(db);
        }
    }

    public String[][] leerSheet(String name) {
        JSONArray arr = getDb().optJSONArray(name);
        if (arr == null || arr.length() == 0) return new String[0][0];
        String[][] m = new String[arr.length()][];
        for (int i = 0; i < arr.length(); i++) {
            JSONArray r = arr.optJSONArray(i);
            if (r == null) {
                m[i] = new String[0];
                continue;
            }
            m[i] = new String[r.length()];
            for (int j = 0; j < r.length(); j++) {
                m[i][j] = r.optString(j, "");
            }
        }
        return m;
    }

    public void escribirSheet(String name, String[][] data) {
        JSONArray rows = new JSONArray();
        if (data != null) {
            for (String[] row : data) {
                JSONArray r = new JSONArray();
                if (row != null) {
                    for (String cell : row) r.put(cell == null ? "" : cell);
                }
                rows.put(r);
            }
        }
        JSONObject db = getDb();
        putObj(db, name, rows);
        saveDb(db);
    }

    public String leer(String name, int row, int col) {
        String[][] m = leerSheet(name);
        if (row < 0 || row >= m.length || col < 0 || col >= m[row].length) return "";
        return m[row][col];
    }

    public void escribir(String name, int row, int col, String val) {
        if (name == null || row < 0 || col < 0) return;
        JSONObject db = getDb();
        JSONArray rows = db.optJSONArray(name);
        if (rows == null) rows = new JSONArray();
        while (rows.length() <= row) rows.put(new JSONArray());
        JSONArray r = rows.optJSONArray(row);
        if (r == null) r = new JSONArray();
        while (r.length() <= col) r.put("");
        putArr(r, col, val == null ? "" : val);
        putArr(rows, row, r);
        putObj(db, name, rows);
        saveDb(db);
    }

    public int len(String name) {
        JSONArray arr = getDb().optJSONArray(name);
        return arr == null ? 0 : arr.length();
    }

    public List<String[]> buscar(String name, String query) {
        List<String[]> out = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase();
        String[][] m = leerSheet(name);
        for (int i = 0; i < m.length; i++) {
            for (int j = 0; j < m[i].length; j++) {
                String v = m[i][j] == null ? "" : m[i][j];
                if (v.toLowerCase().contains(q)) {
                    out.add(new String[]{"R" + (i + 1) + "C" + (j + 1), v});
                }
            }
        }
        return out;
    }

    public void setSesion(JSONObject ses) {
        if (ses == null) sp.edit().remove(K_SES).apply();
        else sp.edit().putString(K_SES, ses.toString()).apply();
    }

    public JSONObject getSesion() {
        try {
            String raw = sp.getString(K_SES, null);
            return raw == null ? null : new JSONObject(raw);
        } catch (Exception e) {
            return null;
        }
    }

    public synchronized void encolarOrden(JSONObject op) {
        if (op == null) return;
        JSONArray q = getCola();
        q.put(op);
        guardarCola(q);
    }

    public synchronized JSONArray getCola() {
        try {
            return new JSONArray(sp.getString(K_Q, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public synchronized void guardarCola(JSONArray q) {
        sp.edit().putString(K_Q, q == null ? "[]" : q.toString()).apply();
    }

    public synchronized JSONObject consumirPrimeraOrden() {
        JSONArray q = getCola();
        if (q.length() == 0) return null;
        JSONObject first = q.optJSONObject(0);
        JSONArray rest = new JSONArray();
        for (int i = 1; i < q.length(); i++) rest.put(q.opt(i));
        guardarCola(rest);
        return first;
    }

    public int countCola() {
        return getCola().length();
    }

    private static void putObj(JSONObject o, String k, Object v) {
        try { o.put(k, v); } catch (Exception ignored) {}
    }

    private static void putArr(JSONArray a, int i, Object v) {
        try { a.put(i, v); } catch (Exception ignored) {}
    }
}
