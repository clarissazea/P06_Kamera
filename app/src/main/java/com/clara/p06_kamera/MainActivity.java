package com.clara.p06_kamera;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.card.MaterialCardView;

import java.io.File;
import java.util.Date;

public class MainActivity extends AppCompatActivity {

    // Request code khusus sesuai ketentuan materi PPT
    private static final int kodekamera = 222;
    private static final int PERMISSION_CAMERA_CODE = 100;

    // Komponen UI
    private ImageView imgHasilFoto;
    private Button btnAmbilFoto;
    private TextView tvPathFoto;
    private TextView tvPlaceholder;
    private LinearLayout layoutThumbnails;
    private TextView tvEmptyHistory;

    // Variabel Lokasi & File Foto
    private String nmFile;
    private Uri uriSavedImage;
    private File photoFile;

    // Handler & Runnable untuk Timer 3 Detik Preview
    private final Handler previewHandler = new Handler(Looper.getMainLooper());
    private Runnable clearPreviewRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Inisialisasi komponen UI dari XML
        imgHasilFoto = findViewById(R.id.imgHasilFoto);
        btnAmbilFoto = findViewById(R.id.btnAmbilFoto);
        tvPathFoto = findViewById(R.id.tvPathFoto);
        tvPlaceholder = findViewById(R.id.tvPlaceholder);
        layoutThumbnails = findViewById(R.id.layoutThumbnails);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);

        // Definisi tugas Runnable untuk mengosongkan preview setelah 3 detik
        clearPreviewRunnable = new Runnable() {
            @Override
            public void run() {
                tampilkanPreviewKosong();
            }
        };

        // Event click pada tombol "Ambil Foto"
        btnAmbilFoto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Memeriksa runtime permission kamera untuk Android 6.0+ (API 23+)
                if (checkCameraPermission()) {
                    bukaKamera();
                } else {
                    requestCameraPermission();
                }
            }
        });
    }

    // Fungsi untuk mengosongkan area preview utama (kembali ke tampilan default)
    private void tampilkanPreviewKosong() {
        imgHasilFoto.setImageDrawable(null);
        tvPlaceholder.setVisibility(View.VISIBLE);
        tvPathFoto.setText(R.string.info_path_default);
    }

    // Memeriksa izin kamera
    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    // Meminta izin kamera saat runtime
    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.CAMERA},
                PERMISSION_CAMERA_CODE
        );
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_CAMERA_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                bukaKamera();
            } else {
                Toast.makeText(this, "Izin kamera ditolak.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Membuka kamera bawaan menggunakan Intent implisit
    private void bukaKamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        // Format tanggal dan waktu sesuai materi PPT:
        // Date d = new Date();
        // CharSequence s = DateFormat.format("yyyyMMdd-hh-mm-ss", d.getTime());
        Date d = new Date();
        CharSequence s = DateFormat.format("yyyyMMdd-hh-mm-ss", d.getTime());

        // Membuat/memastikan direktori folder "HasilFoto"
        File imagesFolder = new File(getExternalFilesDir(null), "HasilFoto");
        if (!imagesFolder.exists()) {
            imagesFolder.mkdirs();
        }

        // Menyusun nama file lengkap (nmFile)
        nmFile = imagesFolder.getAbsolutePath() + File.separator + s.toString() + ".jpg";
        photoFile = new File(nmFile);

        // Mengubah File menjadi Uri (FileProvider untuk Android 7.0+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            uriSavedImage = FileProvider.getUriForFile(
                    this,
                    getApplicationContext().getPackageName() + ".fileprovider",
                    photoFile
            );
        } else {
            uriSavedImage = Uri.fromFile(photoFile);
        }

        // Menyimpan Uri lokasi output ke Intent kamera sesuai materi PPT
        intent.putExtra(MediaStore.EXTRA_OUTPUT, uriSavedImage);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

        // Menjalankan kamera dengan request code 'kodekamera' (222)
        startActivityForResult(intent, kodekamera);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == kodekamera) {
            if (resultCode == RESULT_OK) {
                Toast.makeText(this, "Foto berhasil diambil!", Toast.LENGTH_SHORT).show();

                // 1. Batalkan timer 3 detik yang mungkin sedang berjalan sebelumnya
                previewHandler.removeCallbacks(clearPreviewRunnable);

                if (photoFile != null && photoFile.exists()) {
                    // Membaca bitmap foto dari file yang baru saja disimpan
                    Bitmap fullBitmap = BitmapFactory.decodeFile(photoFile.getAbsolutePath());

                    // 2. Tampilkan foto pada area preview utama
                    imgHasilFoto.setImageBitmap(fullBitmap);
                    tvPlaceholder.setVisibility(View.GONE);
                    tvPathFoto.setText("Tersimpan di:\n" + nmFile);

                    // 3. Tambahkan foto baru ke daftar thumbnail riwayat
                    tambahThumbnailKeRiwayat(nmFile, fullBitmap);

                    // 4. Jalankan Timer 3 Detik: Otomatis kosongkan preview utama setelah 3000 ms
                    previewHandler.postDelayed(clearPreviewRunnable, 3000);
                }
            } else if (resultCode == RESULT_CANCELED) {
                Toast.makeText(this, "Pengambilan foto dibatalkan.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Gagal mengambil foto.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Fungsi untuk membuat dan menambahkan thumbnail ke panel riwayat sebelah kiri
    private void tambahThumbnailKeRiwayat(final String filePath, Bitmap originalBitmap) {
        // Sembunyikan pesan "Kosong" jika ini foto pertama
        if (tvEmptyHistory.getVisibility() == View.VISIBLE) {
            tvEmptyHistory.setVisibility(View.GONE);
        }

        // Membuat MaterialCardView pembungkus thumbnail
        MaterialCardView cardView = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                dpToPx(68),
                dpToPx(68)
        );
        cardParams.setMargins(0, 0, 0, dpToPx(8));
        cardView.setLayoutParams(cardParams);
        cardView.setRadius(dpToPx(10));
        cardView.setCardElevation(dpToPx(2));
        cardView.setStrokeColor(0xFFE5E7EB);
        cardView.setStrokeWidth(dpToPx(1));

        // Membuat ImageView untuk gambar thumbnail
        ImageView thumbnailImageView = new ImageView(this);
        thumbnailImageView.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        thumbnailImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

        // Membuat bitmap terpotong kecil (150x150 px) khusus untuk thumbnail agar hemat memori
        Bitmap thumbnailBitmap = ThumbnailUtils.extractThumbnail(originalBitmap, 150, 150);
        thumbnailImageView.setImageBitmap(thumbnailBitmap);

        cardView.addView(thumbnailImageView);

        // Event listener saat thumbnail ditekan untuk REVIEW foto
        cardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reviewFoto(filePath);
            }
        });

        // Tambahkan thumbnail di posisi paling atas (indeks 0) agar foto terbaru ada di atas
        layoutThumbnails.addView(cardView, 0);
    }

    // Fungsi untuk melakukan REVIEW foto ketika thumbnail diklik oleh pengguna
    private void reviewFoto(String filePath) {
        // 1. Batalkan timer 3 detik (karena pengguna sedang sengaja melakukan review foto)
        previewHandler.removeCallbacks(clearPreviewRunnable);

        File file = new File(filePath);
        if (file.exists()) {
            Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());

            // 2. Tampilkan foto pilihan ke area preview utama
            imgHasilFoto.setImageBitmap(bitmap);
            tvPlaceholder.setVisibility(View.GONE);
            tvPathFoto.setText("Review Foto:\n" + filePath);

            Toast.makeText(this, "Menampilkan foto dari riwayat", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "File foto tidak ditemukan.", Toast.LENGTH_SHORT).show();
        }
    }

    // Konversi nilai DP ke Pixel untuk ukuran tampilan dinamis
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round((float) dp * density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Hapus callback handler saat activity dihancurkan untuk mencegah memory leak
        previewHandler.removeCallbacks(clearPreviewRunnable);
    }
}
