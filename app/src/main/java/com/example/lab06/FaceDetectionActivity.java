package com.example.lab06;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.SurfaceView;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.opencv.android.CameraActivity;
import org.opencv.android.CameraBridgeViewBase;
import org.opencv.android.JavaCameraView;
import org.opencv.android.OpenCVLoader;
import org.opencv.core.Mat;
import org.opencv.core.MatOfRect;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;

public class FaceDetectionActivity extends CameraActivity implements CameraBridgeViewBase.CvCameraViewListener2 {

    private static final int REQUEST_CAMERA_PERMISSION = 2001;

    private JavaCameraView cameraView;
    private CascadeClassifier cascadeClassifier;
    private TextView textViewFaceCount;
    private int absoluteFaceSize;
    private int lastFaceCount = -1;
    private boolean isOpenCvReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!OpenCVLoader.initLocal()) {
            Toast.makeText(this, R.string.opencv_load_failed, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        isOpenCvReady = true;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_face_detection);

        textViewFaceCount = findViewById(R.id.textViewFaceCount);
        cameraView = findViewById(R.id.javaCameraView);
        cameraView.setVisibility(SurfaceView.VISIBLE);
        cameraView.setCvCameraViewListener(this);
        configurePreferredCamera();

        loadCascadeClassifier();
    }

    private void configurePreferredCamera() {
        PackageManager packageManager = getPackageManager();
        if (packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)) {
            cameraView.setCameraIndex(CameraBridgeViewBase.CAMERA_ID_FRONT);
            return;
        }

        cameraView.setCameraIndex(CameraBridgeViewBase.CAMERA_ID_BACK);
        textViewFaceCount.setText(R.string.face_using_back_camera);
    }

    private void loadCascadeClassifier() {
        InputStream inputStream = null;
        FileOutputStream outputStream = null;

        try {
            inputStream = getResources().openRawResource(R.raw.haarcascade_frontalface_alt);
            File cascadeDirectory = getDir("cascade", MODE_PRIVATE);
            File cascadeFile = new File(cascadeDirectory, "haarcascade_frontalface_alt.xml");
            outputStream = new FileOutputStream(cascadeFile);

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.flush();

            cascadeClassifier = new CascadeClassifier(cascadeFile.getAbsolutePath());
            if (cascadeClassifier.empty()) {
                cascadeClassifier = null;
            }
        } catch (IOException exception) {
            cascadeClassifier = null;
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException ignored) {
                }
            }

            if (outputStream != null) {
                try {
                    outputStream.close();
                } catch (IOException ignored) {
                }
            }
        }

        if (cascadeClassifier == null) {
            Toast.makeText(this, R.string.cascade_load_failed, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isOpenCvReady && cameraView != null && cascadeClassifier != null) {
            ensureCameraPermissionAndStart();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (cameraView != null) {
            cameraView.disableView();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraView != null) {
            cameraView.disableView();
        }
    }

    @Override
    protected List<? extends CameraBridgeViewBase> getCameraViewList() {
        return Collections.singletonList(cameraView);
    }

    private void ensureCameraPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            cameraView.setCameraPermissionGranted();
            cameraView.enableView();
            return;
        }

        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.CAMERA},
                REQUEST_CAMERA_PERMISSION
        );
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode != REQUEST_CAMERA_PERMISSION) {
            return;
        }

        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            cameraView.setCameraPermissionGranted();
            cameraView.enableView();
            return;
        }

        Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override
    public void onCameraViewStarted(int width, int height) {
        absoluteFaceSize = Math.round(height * 0.2f);
    }

    @Override
    public void onCameraViewStopped() {
        lastFaceCount = -1;
    }

    @Override
    public Mat onCameraFrame(CameraBridgeViewBase.CvCameraViewFrame inputFrame) {
        Mat rgbaFrame = inputFrame.rgba();
        Mat grayFrame = inputFrame.gray();

        Imgproc.equalizeHist(grayFrame, grayFrame);

        MatOfRect faces = new MatOfRect();
        cascadeClassifier.detectMultiScale(
                grayFrame,
                faces,
                1.1,
                3,
                2,
                new Size(absoluteFaceSize, absoluteFaceSize),
                new Size()
        );

        Rect[] faceArray = faces.toArray();
        for (Rect face : faceArray) {
            Imgproc.rectangle(rgbaFrame, face.tl(), face.br(), new Scalar(0, 255, 0, 255), 3);
        }

        updateFaceCounter(faceArray.length);
        faces.release();
        return rgbaFrame;
    }

    private void updateFaceCounter(int faceCount) {
        if (faceCount == lastFaceCount) {
            return;
        }

        lastFaceCount = faceCount;
        runOnUiThread(() ->
                textViewFaceCount.setText(getString(R.string.face_count_template, faceCount))
        );
    }
}
