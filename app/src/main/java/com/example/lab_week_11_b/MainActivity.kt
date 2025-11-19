package com.example.lab_week_11_b

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat



class MainActivity : AppCompatActivity() {
    // Request code untuk permission request to external storage
    companion object {
        private const val REQUEST_EXTERNAL_STORAGE = 3
    }

    // Helper class to manage files in MediaStore
    private lateinit var providerFileManager: ProviderFileManager
    // Data model for the file
    private var photoInfo: FileInfo? = null
    private var videoInfo: FileInfo? = null

    // Flag untuk memberi tahu apakah user sedang mencoba menangkap gambar atau video
    private var isCapturingVideo = false

    // Activity result launcher to capture image and videos
    private lateinit var takePictureLauncher: ActivityResultLauncher<Uri>
    private lateinit var takeVideoLauncher: ActivityResultLauncher<Uri>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Initialize the ProviderFileManager
        providerFileManager =
            ProviderFileManager(
                applicationContext,
                FileHelper(applicationContext),
                contentResolver,
                java.util.concurrent.Executors.newSingleThreadExecutor(),

                MediaContentHelper()
            )

        // Initialize the ActivityResultLauncher
        // The result will be stored in the URI passed to the launcher
        // 1. Initialize Picture Launcher
        takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) {
            providerFileManager.insertImageToStore(photoInfo)
        }

        // 2. Initialize Video Launcher (Assign to takeVideoLauncher)
        takeVideoLauncher = registerForActivityResult(ActivityResultContracts.CaptureVideo()) {
            providerFileManager.insertVideoToStore(videoInfo)
        }

        findViewById<Button>(R.id.photo_button).setOnClickListener {
            // Set flag untuk menandai user mengambil gambar
            isCapturingVideo = false
            // Check storage permission, jika diizinkan buka kamera. Jika engga maka ask permission
            checkStoragePermission {
                openImageCapture()
            }
            findViewById<Button>(R.id.video_button).setOnClickListener {
                // Set flag untuk menandai user sedang mengambil video
                isCapturingVideo = true
                // Check storage permission, jika diizinkan buka kamera. Jika engga maka ask permission
                checkStoragePermission {
                    openVideoCapture()
                }
            }
        }
    }

    // Open the camera to capture an image
    private fun openImageCapture() {
        photoInfo =
            providerFileManager.generatePhotoUri(System.currentTimeMillis())
        photoInfo?.let { info ->
            takePictureLauncher.launch(info.uri)
        }
    }
    // Open the camera to capture a video
    private fun openVideoCapture() {
        videoInfo =
            providerFileManager.generateVideoUri(System.currentTimeMillis())
        videoInfo?.let { info ->
            takeVideoLauncher.launch(info.uri)
        }
    }

    // Check storage permission
    private fun checkStoragePermission(onPermissionGranted: () -> Unit) {
        if(android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
            // Check for the WRITE_EXTERNAL_STORAGE permission
            when (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )) {
                // Jika permission diizinkan
                PackageManager.PERMISSION_GRANTED -> {
                    onPermissionGranted()
                }
                // Jika permission tidak dizinkan, request
                else -> {
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                        REQUEST_EXTERNAL_STORAGE
                    )
                }
            }
        } else {
            onPermissionGranted()
        }
    }

    // Untuk android 9 kebawah
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            // Check apakah requestCode untuk external storage permission atau bukan
            REQUEST_EXTERNAL_STORAGE -> {
                // Jika diizinkan buka kamera
                if ((grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                    if (isCapturingVideo) {
                        openVideoCapture()
                    } else {
                        openImageCapture()
                    }
                }
                return
            }
            else -> {
            }
        }
    }
}

