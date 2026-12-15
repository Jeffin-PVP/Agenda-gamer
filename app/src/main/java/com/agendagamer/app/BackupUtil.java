package com.agendagamer.app;

import android.content.Context;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

class BackupUtil {
    static void write(Context c, OutputStream os, String json) throws IOException {
        try (ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(os))) {
            z.putNextEntry(new ZipEntry("dados.json"));
            z.write(json.getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
            byte[] buf = new byte[16384];
            for (String d : new String[]{"portfolio", "files"}) {
                File[] fs = new File(c.getFilesDir(), d).listFiles();
                if (fs == null) continue;
                for (File x : fs) {
                    if (!x.isFile()) continue;
                    z.putNextEntry(new ZipEntry(d + "/" + x.getName()));
                    try (InputStream in = new FileInputStream(x)) {
                        int n;
                        while ((n = in.read(buf)) > 0) z.write(buf, 0, n);
                    }
                    z.closeEntry();
                }
            }
        }
    }
}
