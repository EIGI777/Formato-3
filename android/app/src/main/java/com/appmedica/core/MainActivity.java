package com.appmedica.core;

import android.os.Bundle;

public class MainActivity extends BaseDrawerActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        initChrome();
    }
}
