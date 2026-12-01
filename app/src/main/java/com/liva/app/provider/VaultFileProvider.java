package com.liva.app.provider;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import com.liva.app.data.LivaRepository;
import com.liva.app.model.ManagedFileItem;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Secure, read-only ContentProvider serving files stored in Liva's private offline vault.
 */
public class VaultFileProvider extends ContentProvider {

    public static final String AUTHORITY = "com.liva.app.fileprovider";

    public static Uri buildUriForFileId(long id) {
        return new Uri.Builder()
                .scheme("content")
                .authority(AUTHORITY)
                .appendPath("vault")
                .appendPath(String.valueOf(id))
                .build();
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    private ManagedFileItem resolveItem(Uri uri) {
        Context context = getContext();
        if (context == null || uri == null) {
            return null;
        }
        String last = uri.getLastPathSegment();
        if (last == null) {
            return null;
        }
        try {
            long id = Long.parseLong(last);
            return LivaRepository.getInstance(context).getManagedFileById(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        ManagedFileItem item = resolveItem(uri);
        if (item == null) {
            return null;
        }
        String[] cols = (projection != null && projection.length > 0)
                ? projection
                : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};

        MatrixCursor cursor = new MatrixCursor(cols, 1);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) {
                row[i] = item.displayName;
            } else if (OpenableColumns.SIZE.equals(cols[i])) {
                row[i] = item.sizeBytes;
            } else {
                row[i] = null;
            }
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        ManagedFileItem item = resolveItem(uri);
        if (item == null || item.mimeType == null || item.mimeType.isEmpty()) {
            return "application/octet-stream";
        }
        return item.mimeType;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        Context context = getContext();
        ManagedFileItem item = resolveItem(uri);
        if (context == null || item == null || item.localPath == null) {
            throw new FileNotFoundException("Managed file not found");
        }
        try {
            File vaultDir = LivaRepository.getInstance(context).getVaultDirectory().getCanonicalFile();
            File target = new File(item.localPath).getCanonicalFile();
            if (!target.getPath().startsWith(vaultDir.getPath()) || !target.exists()) {
                throw new FileNotFoundException("Invalid vault path");
            }
            return ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY);
        } catch (IOException e) {
            throw new FileNotFoundException("Unable to access vault file");
        }
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }
}
