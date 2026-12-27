package com.sam.arabety.ui;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.sam.arabety.R;
import com.sam.arabety.util.Data;
import com.sam.arabety.util.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.UUID;
import java.util.function.Consumer;

public abstract class BaseActivity extends AppCompatActivity implements Data.Listener {

    protected LinearLayout content;
    protected MaterialToolbar toolbar;
    protected ExtendedFloatingActionButton fab;
    private FrameLayout frame;
    private ActivityResultLauncher<String> imagePicker;
    private Consumer<String> imageCb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        imagePicker = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri == null) {
                imageCb = null;
                return;
            }
            String path = saveImage(uri);
            if (imageCb != null && path != null) imageCb.accept(path);
            imageCb = null;
        });
    }

    protected void init(String title) {
        frame = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        toolbar = new MaterialToolbar(this);
        toolbar.setTitle(title);
        toolbar.setBackgroundColor(Ui.primary(this));
        toolbar.setTitleTextColor(Ui.color(this, com.google.android.material.R.attr.colorOnPrimary));
        Drawable back = AppCompatResources.getDrawable(this, R.drawable.ic_back);
        if (back != null) {
            back = DrawableCompat.wrap(back).mutate();
            DrawableCompat.setTint(back, Ui.color(this, com.google.android.material.R.attr.colorOnPrimary));
            toolbar.setNavigationIcon(back);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 96));
        sv.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        col.addView(toolbar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        frame.addView(col);
        frame.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        setContentView(frame);
        try {
            getWindow().getDecorView().setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        } catch (Exception ignored) {
        }
        Data.add(this);
    }

    protected void addFab(String text, View.OnClickListener click) {
        fab = new ExtendedFloatingActionButton(this);
        fab.setText(text);
        fab.setTextSize(14);
        fab.setOnClickListener(click);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM | Gravity.END;
        lp.setMargins(0, 0, Ui.dp(this, 16), Ui.dp(this, 20));
        frame.addView(fab, lp);
    }

    protected void add(View v) {
        if (content != null) content.addView(v);
    }

    protected void build() {
    }

    @Override
    public void onDataChanged() {
        if (content == null) return;
        content.removeAllViews();
        build();
    }

    @Override
    protected void onDestroy() {
        Data.remove(this);
        super.onDestroy();
    }

    protected void pickImage(Consumer<String> cb) {
        imageCb = cb;
        try {
            imagePicker.launch("image/*");
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أفتح صور الموبايل");
        }
    }

    protected String saveImage(Uri uri) {
        try {
            File dir = new File(getFilesDir(), "media");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, UUID.randomUUID().toString() + ".jpg");
            InputStream in = getContentResolver().openInputStream(uri);
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            in.close();
            fos.close();
            return "media/" + out.getName();
        } catch (Exception e) {
            Ui.toast(this, "الصورة ماتحفظتش");
            return null;
        }
    }

    protected void open(Class<?> cls) {
        startActivity(new Intent(this, cls));
    }
}
