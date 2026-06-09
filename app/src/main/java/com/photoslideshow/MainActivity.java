package com.photoslideshow;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;

import com.photoslideshow.databinding.ActivityMainBinding;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private List<Uri> selectedPhotos = new ArrayList<>();
    private Uri selectedMusic = null;
    private PhotoThumbnailAdapter photoAdapter;

    private final ActivityResultLauncher<Intent> pickPhotosLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedPhotos.clear();
                    Intent data = result.getData();
                    if (data.getClipData() != null) {
                        int count = data.getClipData().getItemCount();
                        for (int i = 0; i < count; i++) {
                            Uri uri = data.getClipData().getItemAt(i).getUri();
                            try {
                                getContentResolver().takePersistableUriPermission(uri,
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            } catch (Exception ignored) {}
                            selectedPhotos.add(uri);
                        }
                    } else if (data.getData() != null) {
                        Uri uri = data.getData();
                        try {
                            getContentResolver().takePersistableUriPermission(uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {}
                        selectedPhotos.add(uri);
                    }
                    updatePhotoCount();
                    photoAdapter.setPhotos(selectedPhotos);
                }
            });

    private final ActivityResultLauncher<Intent> pickMusicLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedMusic = result.getData().getData();
                    if (selectedMusic != null) {
                        try {
                            getContentResolver().takePersistableUriPermission(selectedMusic,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {}
                        String fileName = UriHelper.getFileName(this, selectedMusic);
                        binding.tvMusicName.setText(fileName != null ? fileName : "已选择音乐");
                        binding.tvMusicName.setVisibility(View.VISIBLE);
                        binding.btnClearMusic.setVisibility(View.VISIBLE);
                    }
                }
            });

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean allGranted = true;
                for (Boolean granted : result.values()) {
                    if (!granted) { allGranted = false; break; }
                }
                if (allGranted) {
                    openPhotoPicker();
                } else {
                    Toast.makeText(this, "需要存储权限才能选择图片", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        photoAdapter = new PhotoThumbnailAdapter(this);
        binding.rvPhotos.setLayoutManager(new GridLayoutManager(this, 4));
        binding.rvPhotos.setAdapter(photoAdapter);

        binding.btnSelectPhotos.setOnClickListener(v -> requestPermissionsAndPick());
        binding.btnClearPhotos.setOnClickListener(v -> {
            selectedPhotos.clear();
            photoAdapter.setPhotos(selectedPhotos);
            updatePhotoCount();
        });
        binding.btnSelectMusic.setOnClickListener(v -> pickMusic());
        binding.btnClearMusic.setOnClickListener(v -> {
            selectedMusic = null;
            binding.tvMusicName.setVisibility(View.GONE);
            binding.btnClearMusic.setVisibility(View.GONE);
        });
        binding.btnStartSlideshow.setOnClickListener(v -> startSlideshow());

        binding.seekbarInterval.setMax(29);
        binding.seekbarInterval.setProgress(2);
        binding.tvIntervalValue.setText("3 秒");

        binding.seekbarInterval.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                binding.tvIntervalValue.setText((progress + 1) + " 秒");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void requestPermissionsAndPick() {
        List<String> permissions = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_IMAGES);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
        }
        if (permissions.isEmpty()) openPhotoPicker();
        else permissionLauncher.launch(permissions.toArray(new String[0]));
    }

    private void openPhotoPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        pickPhotosLauncher.launch(Intent.createChooser(intent, "选择照片（支持多选）"));
    }

    private void pickMusic() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("audio/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        pickMusicLauncher.launch(Intent.createChooser(intent, "选择背景音乐"));
    }

    private void updatePhotoCount() {
        int count = selectedPhotos.size();
        binding.tvPhotoCount.setText(count == 0 ? "未选择照片" : "已选 " + count + " 张照片");
    }

    private void startSlideshow() {
        if (selectedPhotos.isEmpty()) {
            Toast.makeText(this, "请先选择照片", Toast.LENGTH_SHORT).show();
            return;
        }
        int interval = binding.seekbarInterval.getProgress() + 1;
        boolean randomOrder = binding.switchRandom.isChecked();
        boolean loopPlay = binding.switchLoop.isChecked();
        int transitionType = binding.rgTransition.getCheckedRadioButtonId() == R.id.rb_fade ? 0 : 1;

        Intent intent = new Intent(this, SlideshowActivity.class);
        intent.putParcelableArrayListExtra(SlideshowActivity.KEY_PHOTOS, new ArrayList<>(selectedPhotos));
        if (selectedMusic != null) intent.putExtra(SlideshowActivity.KEY_MUSIC, selectedMusic);
        intent.putExtra(SlideshowActivity.KEY_INTERVAL, interval);
        intent.putExtra(SlideshowActivity.KEY_RANDOM, randomOrder);
        intent.putExtra(SlideshowActivity.KEY_LOOP, loopPlay);
        intent.putExtra(SlideshowActivity.KEY_TRANSITION, transitionType);
        startActivity(intent);
    }
}
