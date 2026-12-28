package com.appmedica.core;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {

    private BD_Usu bd;
    private EditText eu, ep, en, ea, ed, ec, et;
    private LinearLayout br;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        bd = new BD_Usu(this);
        if (bd.rw().getSesion() != null) {
            irPrincipal();
            return;
        }

        setContentView(R.layout.activity_login);

        eu = findViewById(R.id.etUser);
        ep = findViewById(R.id.etPass);
        en = findViewById(R.id.etNom);
        ea = findViewById(R.id.etApe);
        ed = findViewById(R.id.etDoc);
        ec = findViewById(R.id.etNac);
        et = findViewById(R.id.etTel);
        br = findViewById(R.id.boxReg);

        Button bl = findViewById(R.id.btnLogin);
        Button rg = findViewById(R.id.btnRegister);
        Button sr = findViewById(R.id.btnSaveReg);

        bl.setOnClickListener(v -> hacerLogin());
        rg.setOnClickListener(v -> br.setVisibility(br.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        sr.setOnClickListener(v -> registrar());
    }

    private void hacerLogin() {
        String u = eu.getText().toString().trim();
        String p = ep.getText().toString();
        if (u.isEmpty() || p.isEmpty()) {
            Toast.makeText(this, "Ingresa usuario y contraseña.", Toast.LENGTH_SHORT).show();
            return;
        }
        JSONObject ses = bd.lg(u, p);
        if (ses == null) {
            Toast.makeText(this, "Credenciales inválidas.", Toast.LENGTH_SHORT).show();
            return;
        }
        bd.rw().setSesion(ses);
        irPrincipal();
    }

    private void registrar() {
        String u = eu.getText().toString().trim();
        String p = ep.getText().toString();
        if (u.isEmpty() || p.isEmpty()) {
            Toast.makeText(this, "Completa usuario y contraseña.", Toast.LENGTH_SHORT).show();
            return;
        }
        JSONObject creado = bd.rg(
                en.getText().toString().trim(),
                ea.getText().toString().trim(),
                ed.getText().toString().trim(),
                u, p,
                ec.getText().toString().trim(),
                et.getText().toString().trim()
        );
        JSONObject op = new JSONObject();
        try {
            op.put("action", "register_user");
            op.put("user", creado);
        } catch (Exception ignored) {}
        bd.rw().encolarOrden(op);
        bd.rw().setSesion(creado);
        Toast.makeText(this, "Registrado como: " + creado.optString("permisos", BD_Usu.R_U), Toast.LENGTH_LONG).show();
        irPrincipal();
    }

    private void irPrincipal() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }
}
