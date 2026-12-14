package com.filebox.explorer;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

public class ViewerActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_viewer);
        String path = getIntent().getStringExtra("path");
        File file = path == null ? null : new File(path);
        TextView title = findViewById(R.id.txtTitle);
        Button back = findViewById(R.id.btnBack);
        ImageView img = findViewById(R.id.imgView);
        ScrollView scroll = findViewById(R.id.scrollText);
        TextView content = findViewById(R.id.txtContent);
        if (file != null) title.setText(file.getName());
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        String mime = file == null ? "" : FileOps.mimeOf(file.getName());
        if (mime.startsWith("image/")) {
            img.setVisibility(View.VISIBLE);
            scroll.setVisibility(View.GONE);
            Bitmap b = BitmapFactory.decodeFile(file.getAbsolutePath());
            if (b != null) img.setImageBitmap(b); else content.setText("Não foi possível carregar a imagem.");
        } else {
            img.setVisibility(View.GONE);
            scroll.setVisibility(View.VISIBLE);
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                int n = 0;
                while ((line = br.readLine()) != null && n < 2000) { sb.append(line).append("\n"); n++; }
            } catch (Exception e) {
                sb.append("Erro ao ler: ").append(e.getMessage());
            }
            content.setText(sb.toString());
        }
    }
}
