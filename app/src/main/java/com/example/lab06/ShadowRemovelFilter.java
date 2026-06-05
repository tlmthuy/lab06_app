package com.example.lab06;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import org.opencv.android.Utils;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ShadowRemovelFilter {

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public void getShadowFilteredImage(Bitmap bitMap, final MyCallBack<Bitmap> callBack) {
        executorService.execute(() -> {
            Bitmap resultBitmap = null;
            Mat sourceRgba = new Mat();
            Mat sourceBgr = new Mat();
            Mat hsvMat = new Mat();
            Mat kernel = new Mat();
            Mat dilated = new Mat();
            Mat background = new Mat();
            Mat difference = new Mat();
            Mat inverted = new Mat();
            Mat normalized = new Mat();
            Mat mergedHsv = new Mat();
            Mat resultBgr = new Mat();
            Mat resultRgba = new Mat();
            List<Mat> hsvChannels = new ArrayList<>();

            try {
                Bitmap workingBitmap = bitMap.copy(Bitmap.Config.ARGB_8888, true);
                Utils.bitmapToMat(workingBitmap, sourceRgba);

                // Step 1: convert the incoming Bitmap to BGR, then move into HSV.
                Imgproc.cvtColor(sourceRgba, sourceBgr, Imgproc.COLOR_RGBA2BGR);
                Imgproc.cvtColor(sourceBgr, hsvMat, Imgproc.COLOR_BGR2HSV);

                // Step 2: split H, S, V channels so we can clean shadows from the V channel only.
                Core.split(hsvMat, hsvChannels);
                Mat valueChannel = hsvChannels.get(2);

                // Step 3: estimate the shadow-heavy background with dilation + median blur.
                kernel = Mat.ones(new Size(7, 7), CvType.CV_32F);
                Imgproc.dilate(valueChannel, dilated, kernel);
                Imgproc.medianBlur(dilated, background, 21);

                // Step 4: isolate and invert the dark regions, then normalize the contrast.
                Core.absdiff(valueChannel, background, difference);
                Core.bitwise_not(difference, inverted);
                Core.normalize(inverted, normalized, 0, 255, Core.NORM_MINMAX);

                // Step 5: merge the cleaned V channel back with H and S, then export to Bitmap.
                hsvChannels.set(2, normalized);
                Core.merge(hsvChannels, mergedHsv);
                Imgproc.cvtColor(mergedHsv, resultBgr, Imgproc.COLOR_HSV2BGR);
                Imgproc.cvtColor(resultBgr, resultRgba, Imgproc.COLOR_BGR2RGBA);

                resultBitmap = Bitmap.createBitmap(
                        resultRgba.cols(),
                        resultRgba.rows(),
                        Bitmap.Config.ARGB_8888
                );
                Utils.matToBitmap(resultRgba, resultBitmap);
            } catch (Exception exception) {
                resultBitmap = null;
            } finally {
                for (Mat channel : hsvChannels) {
                    channel.release();
                }
                sourceRgba.release();
                sourceBgr.release();
                hsvMat.release();
                kernel.release();
                dilated.release();
                background.release();
                difference.release();
                inverted.release();
                normalized.release();
                mergedHsv.release();
                resultBgr.release();
                resultRgba.release();
            }

            Bitmap finalResultBitmap = resultBitmap;
            new Handler(Looper.getMainLooper()).post(() -> callBack.onComplete(finalResultBitmap));
        });
    }
}
