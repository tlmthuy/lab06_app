package com.example.lab06;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button faceDetectionButton = findViewById(R.id.buttonFaceDetection);
        Button shadowRemovalButton = findViewById(R.id.buttonShadowRemoval);

        faceDetectionButton.setOnClickListener(view ->
                startActivity(new Intent(MainActivity.this, FaceDetectionActivity.class))
        );

        shadowRemovalButton.setOnClickListener(view ->
                startActivity(new Intent(MainActivity.this, ShadowRemovalActivity.class))
        );
    }
}
