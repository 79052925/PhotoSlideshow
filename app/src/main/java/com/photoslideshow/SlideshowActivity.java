package com.photoslideshow;

import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.photoslideshow.databinding.ActivitySlideshowBinding;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SlideshowActivity extends AppCompatActivity {

    public static final String KEY_PHOTOS     = "photos";
    public static final String KEY_MUSIC      = "music";
    public static final String KEY_INTERVAL   = "interval";
    public static final String KEY_RANDOM     = "random";
    public static final String KEY_LOOP       = "loop";
    public static final String KEY_TRANSITION = "transition";

    private ActivitySlideshowBinding binding;
    private List<Uri> photos;
    private int currentIndex = 0;
    private int intervalSeconds = 3;
    private boolean loopPlay   = true;
    private boolean isPlaying  = true;
    private int transitionType = 0; // 0=淡入淡出, 1=直接切换

    private MediaPlayer mediaPlayer;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable slideRunnable;
    private GestureDetector gestureDetector;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 全屏沉浸式
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        binding = ActivitySlideshowBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 隐藏状态栏和导航栏
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), binding.getRoot());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

        // 获取参数
        photos = getIntent().getParcelableArrayListExtra(KEY_PHOTOS);
        Uri musicUri = getIntent().getParcelableExtra(KEY_MUSIC);
        intervalSeconds = getIntent().getIntExtra(KEY_INTERVAL, 3);
        boolean randomOrder = getIntent().getBooleanExtra(KEY_RANDOM, false);
        loopPlay = getIntent().getBooleanExtra(KEY_LOOP, true);
        transitionType = getIntent().getIntExtra(KEY_TRANSITION, 0);

        if (photos == null || photos.isEmpty()) {
            Toast.makeText(this, "没有照片可播放", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // 随机顺序
        if (randomOrder) Collections.shuffle(photos);

        // 初始化总数显示
        updateProgressIndicator();

        // 初始化手势：单击暂停/继续，左右滑动切换
        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            private static final int SWIPE_THRESHOLD = 80;
            private static final int SWIPE_VELOCITY_THRESHOLD = 100;

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                togglePlayPause();
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                float diffX = e2.getX() - e1.getX();
                float diffY = e2.getY() - e1.getY();
                if (Math.abs(diffX) > Math.abs(diffY)) {
                    if (Math.abs(diffX) > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                        if (diffX < 0) { nextPhoto(); } // 左滑→下一张
                        else { prevPhoto(); }            // 右滑→上一张
                        return true;
                    }
                }
                return false;
            }
        });

        binding.getRoot().setOnTouchListener((v, event) -> {
            gestureDetector.onTouchEvent(event);
            return true;
        });

        // 退出按钮
        binding.btnExit.setOnClickListener(v -> finish());

        // 暂停/播放按钮
        binding.btnPlayPause.setOnClickListener(v -> togglePlayPause());

        // 上一张/下一张按钮
        binding.btnPrev.setOnClickListener(v -> prevPhoto());
        binding.btnNext.setOnClickListener(v -> nextPhoto());

        // 启动背景音乐
        if (musicUri != null) initMediaPlayer(musicUri);

        // 显示第一张
        showPhoto(currentIndex);
        scheduleNextSlide();
    }

    // ==================== 核心逻辑 ====================

    private void showPhoto(int index) {
        if (photos == null || index < 0 || index >= photos.size()) return;
        Uri uri = photos.get(index);
        updateProgressIndicator();

        if (transitionType == 0) {
            // 淡入淡出：使用Glide的transition
            Glide.with(this)
                    .load(uri)
                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                    .centerCrop()
                    .transition(DrawableTransitionOptions.withCrossFade(600))
                    .into(binding.ivPhoto);
        } else {
            // 直接切换
            Glide.with(this)
                    .load(uri)
                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                    .centerCrop()
                    .into(binding.ivPhoto);
        }
    }

    private void scheduleNextSlide() {
        cancelSchedule();
        if (!isPlaying) return;
        slideRunnable = () -> {
            nextPhoto();
            scheduleNextSlide();
        };
        handler.postDelayed(slideRunnable, intervalSeconds * 1000L);
    }

    private void cancelSchedule() {
        if (slideRunnable != null) {
            handler.removeCallbacks(slideRunnable);
            slideRunnable = null;
        }
    }

    private void nextPhoto() {
        if (currentIndex < photos.size() - 1) {
            currentIndex++;
            showPhoto(currentIndex);
        } else if (loopPlay) {
            currentIndex = 0;
            showPhoto(currentIndex);
        } else {
            // 播放完毕
            isPlaying = false;
            binding.btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            Toast.makeText(this, "播放结束", Toast.LENGTH_SHORT).show();
        }
    }

    private void prevPhoto() {
        cancelSchedule();
        if (currentIndex > 0) {
            currentIndex--;
            showPhoto(currentIndex);
        }
        scheduleNextSlide();
    }

    private void togglePlayPause() {
        isPlaying = !isPlaying;
        if (isPlaying) {
            binding.btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            scheduleNextSlide();
            showControlsHint("继续播放");
        } else {
            binding.btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            cancelSchedule();
            showControlsHint("已暂停");
        }
    }

    private void updateProgressIndicator() {
        if (photos != null) {
            binding.tvProgress.setText((currentIndex + 1) + " / " + photos.size());
        }
    }

    private void showControlsHint(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    // ==================== 音乐 ====================

    private void initMediaPlayer(Uri musicUri) {
        try {
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(getApplicationContext(), musicUri);
            mediaPlayer.setLooping(true);
            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(MediaPlayer::start);
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Toast.makeText(this, "音乐加载失败", Toast.LENGTH_SHORT).show();
                return true;
            });
        } catch (IOException e) {
            Toast.makeText(this, "无法加载音乐: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ==================== 生命周期 ====================

    @Override
    protected void onPause() {
        super.onPause();
        cancelSchedule();
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isPlaying) scheduleNextSlide();
        if (mediaPlayer != null && !mediaPlayer.isPlaying()) {
            try { mediaPlayer.start(); } catch (Exception ignored) {}
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelSchedule();
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}
