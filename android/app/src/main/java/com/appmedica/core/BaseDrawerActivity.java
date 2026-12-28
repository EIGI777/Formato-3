package com.appmedica.core;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import org.json.JSONObject;

public abstract class BaseDrawerActivity extends AppCompatActivity {

    protected static final String W_MSG =
            "Advertencia: Si un usuario está online y envía datos más actualizados a la app de los que usted está enviando en el momento que este online se modificaran los datos a los que usted está enviando ahora mismo.";

    protected BD_Usu bd;
    private DrawerLayout dl;
    private View dt;
    private TextView tq, tw;
    private ObjectAnimator an;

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
            if (bd.ac(rl, "Principal:page")) {
                ni.addView(navBtn("Principal", MainActivity.class));
            }
            if (bd.ac(rl, "Administracion:page")) {
                ni.addView(navBtn("Administración", AdminActivity.class));
            }
        }

        Button lo = findViewById(R.id.btnLogout);
        if (lo != null) {
            lo.setOnClickListener(v -> {
                bd.rw().setSesion(null);
                irLogin();
            });
        }

        refrescarEstadoRed();
    }

    private Button navBtn(String tx, Class<?> cl) {
        Button b = new Button(this);
        b.setText(tx);
        b.setOnClickListener(v -> {
            if (dl != null) dl.closeDrawer(GravityCompat.START);
            if (!getClass().equals(cl)) {
                startActivity(new Intent(this, cl));
            }
        });
        return b;
    }

    protected void refrescarEstadoRed() {
        boolean on = estaOnline();
        if (tq != null) tq.setText(String.valueOf(bd.rw().countCola()));

        if (dt != null) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.parseColor(on ? "#22C55E" : "#EF4444"));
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
            if (on) {
                tw.setVisibility(View.GONE);
            } else {
                tw.setText(W_MSG);
                tw.setVisibility(View.VISIBLE);
            }
        }
    }

    protected boolean estaOnline() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkInfo ni = cm.getActiveNetworkInfo();
        return ni != null && ni.isConnected();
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
        if (bd != null) refrescarEstadoRed();
    }

    @Override
    protected void onDestroy() {
        if (an != null) an.cancel();
        super.onDestroy();
    }
}
