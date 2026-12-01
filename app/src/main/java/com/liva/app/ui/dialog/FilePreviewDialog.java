package com.liva.app.ui.dialog;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.ManagedFileItem;
import com.liva.app.provider.VaultFileProvider;
import com.liva.app.ui.BaseActivity;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.FileUtils;
import com.liva.app.util.UiStyleUtils;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;

/**
 * Displays local managed file details, built-in image/text preview, external open, and delete.
 */
public final class FilePreviewDialog {

    private FilePreviewDialog() {
    }

    public static void show(
            BaseActivity activity,
            ManagedFileItem item,
            Runnable onDeleted) {

        View root = LayoutInflater.from(activity).inflate(R.layout.dialog_file_preview, null);
        TextView tvName = root.findViewById(R.id.tv_file_preview_name);
        TextView tvMeta = root.findViewById(R.id.tv_file_preview_meta);
        ImageView ivImage = root.findViewById(R.id.iv_file_preview_image);
        TextView tvText = root.findViewById(R.id.tv_file_preview_text);
        TextView btnOpenExternal = root.findViewById(R.id.btn_file_open_external);
        TextView btnDelete = root.findViewById(R.id.btn_file_delete);
        TextView btnClose = root.findViewById(R.id.btn_file_close);

        tvName.setText(item.displayName);
        String meta = activity.getString(R.string.file_meta_type, item.mimeType)
                + "\n" + activity.getString(R.string.file_meta_size, FileUtils.formatFileSize(activity, item.sizeBytes))
                + "\n" + activity.getString(R.string.file_meta_added, DateTimeUtils.formatTimestampDateTime(activity, item.addedAt));
        tvMeta.setText(meta);

        File localFile = new File(item.localPath);
        if (localFile.exists()) {
            if (FileUtils.isImagePreviewable(item.mimeType, item.displayName)) {
                Bitmap bmp = decodeSampledBitmap(localFile, 800, 800);
                if (bmp != null) {
                    ivImage.setImageBitmap(bmp);
                    ivImage.setVisibility(View.VISIBLE);
                }
            } else if (FileUtils.isTextPreviewable(item.mimeType, item.displayName)) {
                String snippet = readTextSnippet(localFile, 4096);
                tvText.setText(snippet);
                tvText.setVisibility(View.VISIBLE);
            } else {
                tvText.setText(R.string.file_preview_unavailable);
                tvText.setVisibility(View.VISIBLE);
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.Theme_Liva_Dialog)
                .setView(root)
                .create();

        btnOpenExternal.setOnClickListener(v -> {
            Uri uri = VaultFileProvider.buildUriForFileId(item.id);
            Intent open = new Intent(Intent.ACTION_VIEW);
            open.setDataAndType(uri, item.mimeType);
            open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                activity.startActivity(Intent.createChooser(open, item.displayName));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(activity, R.string.file_no_external_app, Toast.LENGTH_SHORT).show();
            }
        });

        btnDelete.setOnClickListener(v -> UiStyleUtils.confirmDeleteIfNeeded(activity, item.displayName, () -> {
            LivaRepository.getInstance(activity).deleteManagedFile(item.id);
            Toast.makeText(activity, R.string.file_deleted, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onDeleted != null) {
                onDeleted.run();
            }
        }));

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private static Bitmap decodeSampledBitmap(File file, int reqWidth, int reqHeight) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), opts);

            int sample = 1;
            if (opts.outHeight > reqHeight || opts.outWidth > reqWidth) {
                int halfH = opts.outHeight / 2;
                int halfW = opts.outWidth / 2;
                while ((halfH / sample) >= reqHeight && (halfW / sample) >= reqWidth) {
                    sample *= 2;
                }
            }
            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = sample;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), decodeOpts);
        } catch (Exception e) {
            return null;
        }
    }

    private static String readTextSnippet(File file, int maxBytes) {
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[1024];
            int total = 0;
            int n;
            while ((n = fis.read(buf)) != -1 && total < maxBytes) {
                int toWrite = Math.min(n, maxBytes - total);
                bos.write(buf, 0, toWrite);
                total += toWrite;
            }
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
