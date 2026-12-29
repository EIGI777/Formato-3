package com.appmedica.core;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

public class AdminActivity extends BaseDrawerActivity {

    private TableLayout tp, ta;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_admin);
        initChrome();

        JSONObject ses = bd.rw().getSesion();
        String rl = ses == null ? BD_Usu.R_U : ses.optString("permisos", BD_Usu.R_U);
        if (!bd.ac(rl, "Administracion:page")) {
            Toast.makeText(this, "No tienes acceso a Administración.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tp = findViewById(R.id.tblPrincipal);
        ta = findViewById(R.id.tblAdmin);

        Button ba = findViewById(R.id.btnAddPerm);
        ba.setOnClickListener(v -> dialogoAgregarPermiso());

        EditText es = findViewById(R.id.etSheetLink);
        EditText eg = findViewById(R.id.etGasUrl);
        EditText et = findViewById(R.id.etToken);
        Button bc = findViewById(R.id.btnSaveCfg);
        Button br = findViewById(R.id.btnRetrySync);

        if (es != null) es.setText(getSheetRaw());
        if (eg != null) eg.setText(getSharedPreferences(K_CFG, MODE_PRIVATE).getString("gas_url", ""));
        if (et != null) et.setText(getSharedPreferences(K_CFG, MODE_PRIVATE).getString("gas_tk", ""));

        if (bc != null) {
            bc.setOnClickListener(v -> {
                guardarEnlaces(
                        es == null ? "" : es.getText().toString(),
                        eg == null ? "" : eg.getText().toString(),
                        et == null ? "" : et.getText().toString()
                );
                Toast.makeText(this, "Enlaces y token guardados. Probando conexión...", Toast.LENGTH_SHORT).show();
            });
        }

        if (br != null) {
            br.setOnClickListener(v -> {
                Toast.makeText(this, "Reintentando sincronización...", Toast.LENGTH_SHORT).show();
                verificarEnlaceYSincronizar();
            });
        }

        renderTablas(rl);
    }

    private void dialogoAgregarPermiso() {
        EditText inp = new EditText(this);
        inp.setHint("Nombre del permiso (ej. Supervisor)");
        new AlertDialog.Builder(this)
                .setTitle("Agregar permiso")
                .setView(inp)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (d, w) -> {
                    String np = inp.getText().toString().trim();
                    if (bd.ap(np)) {
                        encolar("add_role", np);
                        JSONObject ses = bd.rw().getSesion();
                        renderTablas(ses == null ? BD_Usu.R_U : ses.optString("permisos", BD_Usu.R_U));
                        verificarEnlaceYSincronizar();
                    }
                })
                .show();
    }

    private void renderTablas(String rolActual) {
        List<String> perms = bd.pr();
        buildHeader(tp, "Principal");
        buildToggleRow(tp, "Activar página", "Principal:page", perms, rolActual, false);

        buildHeader(ta, "Administración");
        buildToggleRow(ta, "Activar página", "Administracion:page", perms, rolActual, false);
        buildToggleRow(ta, "Gestión de Rangos", "Administracion:rangos", perms, rolActual, true);
    }

    private void buildHeader(TableLayout tbl, String titulo) {
        tbl.removeAllViews();
        TableRow h = new TableRow(this);
        TextView t0 = new TextView(this);
        t0.setText(titulo);
        t0.setTextColor(0xFF0F2926);
        t0.setPadding(12, 8, 16, 8);
        h.addView(t0);
        for (String p : bd.pr()) {
            TextView tv = new TextView(this);
            tv.setText(p);
            tv.setTextColor(0xFF0F2926);
            tv.setPadding(12, 8, 12, 8);
            h.addView(tv);
        }
        tbl.addView(h);
    }

    private void buildToggleRow(
            TableLayout tbl, String label, String clave,
            List<String> perms, String rolActual, boolean esRangos
    ) {
        TableRow row = new TableRow(this);
        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(0xFF0F2926);
        lbl.setPadding(12, 8, 16, 8);
        row.addView(lbl);

        boolean puedeGestionarRangos = bd.ac(rolActual, "Administracion:rangos");

        for (String p : perms) {
            boolean esGerente = BD_Usu.R_G.equalsIgnoreCase(p);
            if (esRangos) {
                Button btn = new Button(this);
                btn.setText("Ver");
                btn.setEnabled(puedeGestionarRangos);
                btn.setOnClickListener(v -> dialogoRangos(p));
                row.addView(btn);
            } else {
                CheckBox cb = new CheckBox(this);
                cb.setChecked(bd.ac(p, clave));
                cb.setTextColor(0xFF0F2926);
                cb.setEnabled(!esGerente);
                cb.setOnCheckedChangeListener((bv, isChecked) -> {
                    if (esGerente) {
                        cb.setChecked(true);
                        return;
                    }
                    bd.sa(p, clave, isChecked);
                    encolar("set_matrix", p + ":" + clave + "=" + isChecked);
                    verificarEnlaceYSincronizar();
                });
                row.addView(cb);
            }
        }
        tbl.addView(row);
    }

    private void dialogoRangos(String rol) {
        List<String[]> us = bd.usuariosConRol(rol);
        String[] labels = new String[us.size()];
        boolean[] checked = new boolean[us.size()];
        int[] filas = new int[us.size()];

        for (int i = 0; i < us.size(); i++) {
            String[] r = us.get(i);
            filas[i] = Integer.parseInt(r[0]);
            labels[i] = "#" + r[0] + " " + r[1] + " (" + r[2] + ")";
            checked[i] = "1".equals(r[3]);
        }

        new AlertDialog.Builder(this)
                .setTitle("Rango: " + rol)
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> {
                    boolean ok = bd.setRolUsuario(filas[which], rol, isChecked);
                    if (!ok) {
                        Toast.makeText(this, "Debe quedar al menos un Gerente.", Toast.LENGTH_SHORT).show();
                    } else {
                        encolar("set_user_role", filas[which] + ":" + rol + "=" + isChecked);
                        verificarEnlaceYSincronizar();
                    }
                })
                .setPositiveButton("Listo", null)
                .show();
    }

    private void encolar(String ac, String dt) {
        JSONObject op = new JSONObject();
        try {
            op.put("action", ac);
            op.put("data", dt);
        } catch (Exception ignored) {}
        bd.rw().encolarOrden(op);
    }
}
