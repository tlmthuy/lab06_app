package com.example.lab06;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.opencv.android.OpenCVLoader;

import java.io.IOException;

public class ShadowRemovalActivity extends AppCompatActivity {

    private static final int REQUEST_IMAGE_PICK = 1001;

    private ImageView imageViewDocument;
    private ProgressBar progressBar;
    private Bitmap selectedBitmap;
    private final ShadowRemovelFilter shadowRemovelFilter = new ShadowRemovelFilter();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!OpenCVLoader.initLocal()) {
            Toast.makeText(this, R.string.opencv_load_failed, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_shadow_removal);

        imageViewDocument = findViewById(R.id.imageViewDocument);
        progressBar = findViewById(R.id.progressBarFilter);
        Button loadImageButton = findViewById(R.id.buttonLoadImage);
        Button applyFilterButton = findViewById(R.id.buttonApplyFilter);

        loadImageButton.setOnClickListener(view -> openImagePicker());
        applyFilterButton.setOnClickListener(view -> applyShadowFilter());
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, getString(R.string.load_image)), REQUEST_IMAGE_PICK);
    }

    private void applyShadowFilter() {
        if (selectedBitmap == null) {
            Toast.makeText(this, R.string.no_image_loaded, Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        Toast.makeText(this, R.string.image_filter_running, Toast.LENGTH_SHORT).show();

        shadowRemovelFilter.getShadowFilteredImage(selectedBitmap, filteredBitmap -> {
            progressBar.setVisibility(View.GONE);
            if (filteredBitmap == null) {
                Toast.makeText(this, R.string.image_filter_failed, Toast.LENGTH_LONG).show();
                return;
            }

            selectedBitmap = filteredBitmap;
            imageViewDocument.setImageBitmap(filteredBitmap);
            Toast.makeText(this, R.string.image_filter_ready, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != REQUEST_IMAGE_PICK || resultCode != RESULT_OK || data == null) {
            return;
        }

        Uri imageUri = data.getData();
        if (imageUri == null) {
            return;
        }

        try {
            selectedBitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
            imageViewDocument.setImageBitmap(selectedBitmap);
            Toast.makeText(this, R.string.image_loaded, Toast.LENGTH_SHORT).show();
        } catch (IOException exception) {
            selectedBitmap = null;
            Toast.makeText(this, R.string.image_load_failed, Toast.LENGTH_LONG).show();
        }
    }
}
