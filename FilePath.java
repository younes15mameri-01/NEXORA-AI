package com.nexora.ai;

import android.content.Context;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public final class FilePath {
    private FilePath() {}
    public static String copyUriToCache(Context context, Uri uri) throws Exception {
        File target = new File(context.getCacheDir(), "nexora-model.litertlm");
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(target)) {
            if (in == null) throw new IllegalStateException("تعذر فتح الملف");
            byte[] buffer = new byte[1024 * 1024];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        }
        return target.getAbsolutePath();
    }
}
