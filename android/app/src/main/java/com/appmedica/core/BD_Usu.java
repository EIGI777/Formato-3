package com.appmedica.core;

import android.content.Context;

import com.fx.local;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Esquema propio de la app (junto a MainActivity): Usuarios, Permisos y Matriz de acceso.
 */
public class BD_Usu {

    public static final String T_U = "Usuarios";
    public static final String T_P = "Permisos";
    public static final String T_M = "Matriz";

    public static final String R_G = "Gerente";
    public static final String R_U = "Usuario";

    private final local db;

    public BD_Usu(Context cx) {
        this.db = new local(cx);
        in();
    }

    public local rw() {
        return db;
    }

    private void in() {
        if (!db.buscarHoja(T_U) || db.len(T_U) == 0) {
            String[] h = {
                    "Fila", "Nombres", "Apellidos", "Documento",
                    "Usuario", "Contrasena", "FechaNacimiento", "Telefono", "Permisos"
            };
            for (int c = 0; c < h.length; c++) db.escribir(T_U, 0, c, h[c]);
        }
        if (!db.buscarHoja(T_P) || db.len(T_P) == 0) {
            db.escribir(T_P, 0, 0, R_G);
            db.escribir(T_P, 1, 0, R_U);
        }
        JSONObject j = db.getDb();
        if (!j.has(T_M)) {
            JSONObject mt = new JSONObject();
            po(mt, R_G, mr(true, true, true));
            po(mt, R_U, mr(true, false, false));
            po(j, T_M, mt);
            db.saveDb(j);
        }
    }

    private JSONObject mr(boolean p1, boolean a1, boolean a2) {
        JSONObject m = new JSONObject();
        po(m, "Principal:page", p1);
        po(m, "Administracion:page", a1);
        po(m, "Administracion:rangos", a2);
        return m;
    }

    public List<String> pr() {
        List<String> ls = new ArrayList<>();
        String[][] m = db.leerSheet(T_P);
        for (String[] rw : m) {
            if (rw.length > 0) {
                String p = sf(rw[0]).trim();
                if (!p.isEmpty() && !ls.contains(p)) ls.add(p);
            }
        }
        if (!ls.contains(R_G)) ls.add(0, R_G);
        if (!ls.contains(R_U)) ls.add(R_U);
        return ls;
    }

    public boolean ap(String p) {
        String r = sf(p).trim();
        if (r.isEmpty()) return false;
        List<String> cu = pr();
        if (cu.contains(r)) return false;

        int id = db.len(T_P);
        db.escribir(T_P, id, 0, r);

        JSONObject j = db.getDb();
        JSONObject mt = j.optJSONObject(T_M);
        if (mt == null) mt = new JSONObject();
        if (!mt.has(r)) po(mt, r, mr(true, false, false));
        po(j, T_M, mt);
        db.saveDb(j);
        return true;
    }

    public boolean ac(String rl, String cl) {
        if (R_G.equalsIgnoreCase(rl)) return true;
        JSONObject mt = db.getDb().optJSONObject(T_M);
        if (mt == null) return "Principal:page".equals(cl);
        JSONObject rm = mt.optJSONObject(rl);
        if (rm == null) return "Principal:page".equals(cl);
        return rm.optBoolean(cl, "Principal:page".equals(cl));
    }

    public void sa(String rl, String cl, boolean on) {
        if (R_G.equalsIgnoreCase(rl)) on = true;
        JSONObject j = db.getDb();
        JSONObject mt = j.optJSONObject(T_M);
        if (mt == null) mt = new JSONObject();
        JSONObject rm = mt.optJSONObject(rl);
        if (rm == null) rm = new JSONObject();
        po(rm, cl, on);
        po(mt, rl, rm);
        po(j, T_M, mt);
        db.saveDb(j);
    }

    public boolean eg() {
        String[][] m = db.leerSheet(T_U);
        for (int i = 1; i < m.length; i++) {
            String rs = m[i].length > 8 ? m[i][8] : "";
            for (String r : rs.split(",")) {
                if (R_G.equalsIgnoreCase(r.trim())) return true;
            }
        }
        return false;
    }

    public JSONObject rg(
            String no, String ap, String dc, String us,
            String ps, String nc, String tl
    ) {
        int fl = Math.max(2, db.len(T_U) + 1);
        String rl = eg() ? R_U : R_G;
        String[] vl = {
                String.valueOf(fl), sf(no), sf(ap), sf(dc),
                sf(us), sf(ps), sf(nc), sf(tl), rl
        };
        for (int c = 0; c < vl.length; c++) db.escribir(T_U, fl - 1, c, vl[c]);

        JSONObject u = new JSONObject();
        po(u, "fila", fl);
        po(u, "nombres", vl[1]);
        po(u, "apellidos", vl[2]);
        po(u, "documento", vl[3]);
        po(u, "usuario", vl[4]);
        po(u, "fechaNacimiento", vl[6]);
        po(u, "telefono", vl[7]);
        po(u, "permisos", vl[8]);
        return u;
    }

    public JSONObject lg(String us, String ps) {
        String u = sf(us).trim();
        String p = sf(ps);
        String[][] m = db.leerSheet(T_U);
        for (int i = 1; i < m.length; i++) {
            String ru = m[i].length > 4 ? m[i][4] : "";
            String rp = m[i].length > 5 ? m[i][5] : "";
            if (u.equalsIgnoreCase(ru) && p.equals(rp)) {
                JSONObject o = new JSONObject();
                po(o, "fila", pi(m[i][0], i + 1));
                po(o, "nombres", m[i].length > 1 ? m[i][1] : "");
                po(o, "apellidos", m[i].length > 2 ? m[i][2] : "");
                po(o, "documento", m[i].length > 3 ? m[i][3] : "");
                po(o, "usuario", ru);
                po(o, "fechaNacimiento", m[i].length > 6 ? m[i][6] : "");
                po(o, "telefono", m[i].length > 7 ? m[i][7] : "");
                po(o, "permisos", m[i].length > 8 ? m[i][8] : R_U);
                return o;
            }
        }
        return null;
    }

    // --- Gestión de rangos por usuario (número de fila) ---
    public List<String[]> usuariosConRol(String rol) {
        List<String[]> out = new ArrayList<>();
        String[][] m = db.leerSheet(T_U);
        for (int i = 1; i < m.length; i++) {
            String fl = m[i].length > 0 ? m[i][0] : String.valueOf(i + 1);
            String nm = (m[i].length > 1 ? m[i][1] : "") + " " + (m[i].length > 2 ? m[i][2] : "");
            String us = m[i].length > 4 ? m[i][4] : "";
            String rs = m[i].length > 8 ? m[i][8] : R_U;
            boolean has = tieneRol(rs, rol);
            out.add(new String[]{fl, nm.trim(), us, has ? "1" : "0"});
        }
        return out;
    }

    public boolean setRolUsuario(int fila, String rol, boolean activar) {
        if (R_G.equalsIgnoreCase(rol) && !activar && contarGerentesEnFilaDistinta(fila) == 0) {
            return false; // Evita dejar el sistema sin Gerente
        }
        int idx = fila - 1;
        if (idx < 1 || idx >= db.len(T_U)) return false;
        String cur = db.leer(T_U, idx, 8);
        List<String> roles = new ArrayList<>();
        for (String r : cur.split(",")) {
            String t = r.trim();
            if (!t.isEmpty() && !roles.contains(t)) roles.add(t);
        }
        if (activar) {
            if (!roles.contains(rol)) roles.add(rol);
        } else {
            roles.remove(rol);
            if (roles.isEmpty()) roles.add(R_U);
        }
        db.escribir(T_U, idx, 8, String.join(",", roles));
        return true;
    }

    private int contarGerentesEnFilaDistinta(int filaExcluir) {
        int c = 0;
        String[][] m = db.leerSheet(T_U);
        for (int i = 1; i < m.length; i++) {
            int fl = pi(m[i].length > 0 ? m[i][0] : "", i + 1);
            if (fl == filaExcluir) continue;
            String rs = m[i].length > 8 ? m[i][8] : "";
            if (tieneRol(rs, R_G)) c++;
        }
        return c;
    }

    private boolean tieneRol(String csv, String rol) {
        for (String r : csv.split(",")) {
            if (rol.equalsIgnoreCase(r.trim())) return true;
        }
        return false;
    }

    private static void po(JSONObject o, String k, Object v) {
        try { o.put(k, v); } catch (Exception ignored) {}
    }

    private static String sf(String s) {
        return s == null ? "" : s;
    }

    private static int pi(String s, int d) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; }
    }
}
