package com.appmedica.core;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.fx.sheet;

import org.json.JSONArray;
import org.json.JSONObject;

public abstract class BaseDrawerActivity extends AppCompatActivity {

    protected static final String W_MSG =
            "Advertencia: Si un usuario está online y envía datos más actualizados a la app de los que usted está enviando en el momento que este online se modificaran los datos a los que usted está enviando ahora mismo.";

    protected static final int S_OFF = 0; // Rojo: sin red / error Apps Script o Sheet
    protected static final int S_ON  = 1; // Verde: conectado a Apps Script + Sheet
    protected static final int S_CFG = 2; // Naranja: falta configurar Sheet o Apps Script

    protected static final String K_CFG = "fx_cfg";
    private static final String DEF_GAS = "";
    private static final String DEF_TK = "PIWGil100%";

    protected BD_Usu bd;
    private DrawerLayout dl;
    private View dt;
    private TextView tq, tw;
    private ObjectAnimator an;
    private boolean fl = false;
    private int stE = S_CFG;
    private String le = "Sin intentos aún";

    protected void initChrome() {
        bd = new BD_Usu(this);
        JSONObject ses = bd.rw().getSesion();
        if (ses == null) {
            irLogin();
            return;
        }

        dl = findViewById(R.id.drawerLayout);
        dt = findViewById(R.id.vDot);
        tq = findViewById(R.id.tvQueue);
        tw = findViewById(R.id.tvWarn);

        if (tq != null) {
            tq.setOnClickListener(v -> mostrarColaYError());
        }
        if (dt != null) {
            dt.setOnClickListener(v -> mostrarColaYError());
        }

        Button bm = findViewById(R.id.btnMenu);
        if (bm != null && dl != null) {
            bm.setOnClickListener(v -> dl.openDrawer(GravityCompat.START));
        }

        TextView tn = findViewById(R.id.tvNavName);
        String rl = ses.optString("permisos", BD_Usu.R_U);
        String nm = (ses.optString("nombres", "") + " " + ses.optString("apellidos", "")).trim();
        if (nm.isEmpty()) nm = ses.optString("usuario", "Usuario");
        if (tn != null) tn.setText(nm + " (" + rl + ")");

        LinearLayout ni = findViewById(R.id.navItems);
        if (ni != null) {
            ni.removeAllViews();
            if (bd.ac(rl, "Principal:page")) ni.addView(navBtn("Principal", MainActivity.class));
            if (bd.ac(rl, "Administracion:page")) ni.addView(navBtn("Administración", AdminActivity.class));
        }

        Button lo = findViewById(R.id.btnLogout);
        if (lo != null) {
            lo.setOnClickListener(v -> {
                bd.rw().setSesion(null);
                irLogin();
            });
        }

        verificarEnlaceYSincronizar();
    }

    private void mostrarColaYError() {
        JSONArray q = bd.rw().getCola();
        StringBuilder sb = new StringBuilder();
        sb.append("Estado: ").append(stE == S_ON ? "VERDE" : (stE == S_CFG ? "NARANJA" : "ROJO")).append("\n");
        sb.append("Último error: ").append(le).append("\n");
        sb.append("Pendientes: ").append(q.length()).append("\n\n");
        int n = Math.min(q.length(), 10);
        for (int i = 0; i < n; i++) {
            sb.append(i + 1).append(". ").append(q.optString(i, "")).append("\n");
        }
        if (q.length() == 0) sb.append("(Cola vacía)");

        new AlertDialog.Builder(this)
                .setTitle("Cola offline y diagnóstico")
                .setMessage(sb.toString())
                .setPositiveButton("Reintentar", (d, w) -> verificarEnlaceYSincronizar())
                .setNegativeButton("Cerrar", null)
                .show();
    }

    protected String getSheetId() {
        String raw = getSharedPreferences(K_CFG, MODE_PRIVATE).getString("sheet_raw", "").trim();
        if (raw.isEmpty()) return "";
        int i = raw.indexOf("/d/");
        if (i >= 0) {
            String rest = raw.substring(i + 3);
            int s = rest.indexOf('/');
            return s >= 0 ? rest.substring(0, s) : rest;
        }
        return raw;
    }

    protected String getSheetRaw() {
        return getSharedPreferences(K_CFG, MODE_PRIVATE).getString("sheet_raw", "");
    }

    protected String getGasUrl() {
        String g = getSharedPreferences(K_CFG, MODE_PRIVATE).getString("gas_url", "").trim();
        return g.isEmpty() ? DEF_GAS : g;
    }

    protected void guardarEnlaces(String sheetRaw, String gasUrl) {
        guardarEnlaces(sheetRaw, gasUrl, getGasToken());
    }

    protected String getGasToken() {
        String t = getSharedPreferences(K_CFG, MODE_PRIVATE).getString("gas_tk", "").trim();
        return t.isEmpty() ? DEF_TK : t;
    }

    protected void guardarEnlaces(String sheetRaw, String gasUrl, String gasToken) {
        getSharedPreferences(K_CFG, MODE_PRIVATE)
                .edit()
                .putString("sheet_raw", sheetRaw == null ? "" : sheetRaw.trim())
                .putString("gas_url", gasUrl == null ? "" : gasUrl.trim())
                .putString("gas_tk", gasToken == null ? "" : gasToken.trim())
                .apply();
        verificarEnlaceYSincronizar();
    }

    protected void verificarEnlaceYSincronizar() {
        if (tq != null) tq.setText(String.valueOf(bd.rw().countCola()));

        String sid = getSheetId();
        String gurl = getGasUrl();

        if (sid.isEmpty() || gurl.isEmpty()) {
            le = "Falta configurar Sheet o Apps Script";
            stE = S_CFG;
            pintarEstado(S_CFG);
            return;
        }

        if (!estaHayRed()) {
            le = "Sin conexión de red en el dispositivo";
            stE = S_OFF;
            pintarEstado(S_OFF);
            return;
        }

        sheet sh = new sheet(gurl, getGasToken());
        sh.len(sid, new sheet.Callback<String[]>() {
            @Override
            public void onSuccess(String[] r) {
                le = "OK";
                stE = S_ON;
                pintarEstado(S_ON);
                flushQueue(sh, sid);
            }

            @Override
            public void onError(String e) {
                le = "Ping/len: " + (e == null || e.isEmpty() ? "error desconocido" : e);
                stE = S_OFF;
                pintarEstado(S_OFF);
                Toast.makeText(BaseDrawerActivity.this, le, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void flushQueue(sheet sh, String sid) {
        if (fl) return;
        if (bd.rw().countCola() == 0) {
            if (tq != null) tq.setText("0");
            return;
        }
        fl = true;
        pasoCola(sh, sid);
    }

    private void pasoCola(sheet sh, String sid) {
        JSONArray q = bd.rw().getCola();
        if (q.length() == 0) {
            fl = false;
            if (tq != null) tq.setText("0");
            return;
        }
        JSONObject op = q.optJSONObject(0);
        if (op == null) {
            bd.rw().consumirPrimeraOrden();
            pasoCola(sh, sid);
            return;
        }

        String ac = op.optString("action", "");
        String dtOp = op.optString("data", op.toString());
        String ho = "ColaSync";
        int flIdx = bd.rw().len(ho) + 1;

        sh.escribir(sid, ho, "A", String.valueOf(flIdx), ac + " | " + dtOp, new sheet.Callback<String>() {
            @Override
            public void onSuccess(String r) {
                bd.rw().consumirPrimeraOrden();
                if (tq != null) tq.setText(String.valueOf(bd.rw().countCola()));
                pasoCola(sh, sid);
            }

            @Override
            public void onError(String e) {
                fl = false;
                le = "Sync: " + (e == null || e.isEmpty() ? "error desconocido" : e);
                stE = S_OFF;
                pintarEstado(S_OFF);
                Toast.makeText(BaseDrawerActivity.this, le, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void pintarEstado(int st) {
        if (tq != null) tq.setText(String.valueOf(bd.rw().countCola()));

        if (dt != null) {
            String hx = (st == S_ON) ? "#22C55E" : (st == S_CFG ? "#F59E0B" : "#EF4444");
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.parseColor(hx));
            dt.setBackground(g);

            if (an == null) {
                an = ObjectAnimator.ofPropertyValuesHolder(
                        dt,
                        PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.35f),
                        PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.35f),
                        PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0.35f)
                );
                an.setDuration(700);
                an.setRepeatCount(ValueAnimator.INFINITE);
                an.setRepeatMode(ValueAnimator.REVERSE);
                an.start();
            }
        }

        if (tw != null) {
            if (st == S_ON) {
                tw.setVisibility(View.GONE);
            } else if (st == S_CFG) {
                tw.setText("Configura el enlace de la Sheet (y Apps Script si aplica) en Administración para sincronizar.");
                tw.setVisibility(View.VISIBLE);
            } else {
                tw.setText(W_MSG);
                tw.setVisibility(View.VISIBLE);
            }
        }
    }

    protected boolean estaOnline() {
        return stE == S_ON;
    }

    private boolean estaHayRed() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkInfo ni = cm.getActiveNetworkInfo();
        return ni != null && ni.isConnected();
    }

    private Button navBtn(String tx, Class<?> cl) {
        Button b = new Button(this);
        b.setText(tx);
        b.setOnClickListener(v -> {
            if (dl != null) dl.closeDrawer(GravityCompat.START);
            if (!getClass().equals(cl)) startActivity(new Intent(this, cl));
        });
        return b;
    }

    private void irLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bd != null) verificarEnlaceYSincronizar();
    }

    @Override
    protected void onDestroy() {
        if (an != null) an.cancel();
        super.onDestroy();
    }
}
