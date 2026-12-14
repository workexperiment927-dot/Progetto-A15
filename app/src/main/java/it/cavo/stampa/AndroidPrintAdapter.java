package it.cavo.stampa;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.pdf.PrintedPdfDocument;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Hands a PDF/image job to Android's installed print services (OEM or third-party). */
final class AndroidPrintAdapter extends PrintDocumentAdapter {
    private static final int RENDER_DPI = 300;
    private final Context context;
    private final ContentResolver resolver;
    private final Uri uri;
    private final String fileName;
    private final boolean pdf;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private int pageCount = 1;
    private PrintAttributes attributes;

    AndroidPrintAdapter(Context context, Uri uri, String fileName) {
        this.context = context.getApplicationContext();
        this.resolver = context.getContentResolver();
        this.uri = uri;
        this.fileName = fileName == null ? "Documento" : fileName;
        String mime = resolver.getType(uri);
        this.pdf = "application/pdf".equalsIgnoreCase(mime) || this.fileName.toLowerCase().endsWith(".pdf");
    }

    @Override public void onLayout(PrintAttributes oldAttributes, PrintAttributes newAttributes,
                                   CancellationSignal cancellationSignal,
                                   LayoutResultCallback callback, android.os.Bundle extras) {
        attributes = newAttributes;
        io.execute(() -> {
            if (cancellationSignal.isCanceled()) { callback.onLayoutCancelled(); return; }
            try {
                pageCount = pdf ? countPdfPages() : 1;
                PrintDocumentInfo info = new PrintDocumentInfo.Builder(fileName)
                        .setContentType(pdf ? PrintDocumentInfo.CONTENT_TYPE_DOCUMENT : PrintDocumentInfo.CONTENT_TYPE_PHOTO)
                        .setPageCount(pageCount)
                        .build();
                callback.onLayoutFinished(info, !newAttributes.equals(oldAttributes));
            } catch (Exception error) {
                callback.onLayoutFailed("Impossibile preparare il documento: " + readable(error));
            }
        });
    }

    @Override public void onWrite(PageRange[] pages, ParcelFileDescriptor destination,
                                  CancellationSignal cancellationSignal,
                                  WriteResultCallback callback) {
        io.execute(() -> {
            try (OutputStream output = new ParcelFileDescriptor.AutoCloseOutputStream(destination)) {
                if (cancellationSignal.isCanceled()) { callback.onWriteCancelled(); return; }
                if (pdf && isAllPages(pages)) {
                    copyPdf(output);
                    callback.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
                } else if (pdf) {
                    writeSelectedPdfPages(pages, output, cancellationSignal);
                    callback.onWriteFinished(nonEmptyRanges(pages));
                } else {
                    writeImagePage(output, cancellationSignal);
                    callback.onWriteFinished(new PageRange[]{new PageRange(0, 0)});
                }
            } catch (Exception error) {
                callback.onWriteFailed("Errore durante la preparazione della stampa: " + readable(error));
            }
        });
    }

    @Override public void onFinish() {
        io.shutdown();
        super.onFinish();
    }

    private int countPdfPages() throws Exception {
        try (ParcelFileDescriptor descriptor = resolver.openFileDescriptor(uri, "r")) {
            if (descriptor == null) throw new IOException("PDF non accessibile");
            try (PdfRenderer renderer = new PdfRenderer(descriptor)) { return renderer.getPageCount(); }
        }
    }

    private void copyPdf(OutputStream output) throws IOException {
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) throw new IOException("PDF non accessibile");
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            output.flush();
        }
    }

    private void writeSelectedPdfPages(PageRange[] ranges, OutputStream output,
                                       CancellationSignal cancellation) throws Exception {
        try (ParcelFileDescriptor descriptor = resolver.openFileDescriptor(uri, "r")) {
            if (descriptor == null) throw new IOException("PDF non accessibile");
            try (PdfRenderer renderer = new PdfRenderer(descriptor)) {
                PrintedPdfDocument document = new PrintedPdfDocument(context, attributes);
                try {
                    for (int index = 0; index < renderer.getPageCount(); index++) {
                        if (cancellation.isCanceled()) return;
                        if (!containsPage(ranges, index)) continue;
                        PdfRenderer.Page sourcePage = renderer.openPage(index);
                        Bitmap bitmap = null;
                        try {
                            int width = Math.max(1, (int) (sourcePage.getWidth() * RENDER_DPI / 72f));
                            int height = Math.max(1, (int) (sourcePage.getHeight() * RENDER_DPI / 72f));
                            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                            Matrix transform = new Matrix();
                            transform.setScale(width / (float) sourcePage.getWidth(), height / (float) sourcePage.getHeight());
                            sourcePage.render(bitmap, null, transform, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                            drawOnPrintPage(document, bitmap, index + 1);
                        } finally {
                            sourcePage.close();
                            if (bitmap != null) bitmap.recycle();
                        }
                    }
                    document.writeTo(output);
                } finally {
                    document.close();
                }
            }
        }
    }

    private void writeImagePage(OutputStream output, CancellationSignal cancellation) throws Exception {
        if (cancellation.isCanceled() || !containsPage(new PageRange[]{new PageRange(0, 0)}, 0)) return;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) throw new IOException("Immagine non accessibile");
            BitmapFactory.decodeStream(input, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw new IOException("Formato immagine non supportato");
        BitmapFactory.Options options = new BitmapFactory.Options();
        int sample = 1;
        while (bounds.outWidth / sample > 3000 || bounds.outHeight / sample > 4200) sample *= 2;
        options.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) throw new IOException("Immagine non accessibile");
            bitmap = BitmapFactory.decodeStream(input, null, options);
        }
        if (bitmap == null) throw new IOException("Impossibile decodificare l'immagine");
        PrintedPdfDocument document = new PrintedPdfDocument(context, attributes);
        try {
            drawOnPrintPage(document, bitmap, 1);
            document.writeTo(output);
        } finally {
            document.close();
            bitmap.recycle();
        }
    }

    private static void drawOnPrintPage(PrintedPdfDocument document, Bitmap bitmap, int pageNumber) {
        PdfDocument.Page page = document.startPage(pageNumber);
        Rect content = page.getInfo().getContentRect();
        float scale = Math.min((float) content.width() / bitmap.getWidth(),
                (float) content.height() / bitmap.getHeight());
        float width = bitmap.getWidth() * scale;
        float height = bitmap.getHeight() * scale;
        float left = content.left + (content.width() - width) / 2f;
        float top = content.top + (content.height() - height) / 2f;
        page.getCanvas().drawBitmap(bitmap, null,
                new RectF(left, top, left + width, top + height), null);
        document.finishPage(page);
    }

    private static boolean isAllPages(PageRange[] ranges) {
        return ranges != null && ranges.length == 1 && ranges[0].equals(PageRange.ALL_PAGES);
    }

    private static boolean containsPage(PageRange[] ranges, int page) {
        if (ranges == null) return false;
        for (PageRange range : ranges) if (page >= range.getStart() && page <= range.getEnd()) return true;
        return false;
    }

    private static PageRange[] nonEmptyRanges(PageRange[] ranges) {
        if (ranges == null || ranges.length == 0) return new PageRange[0];
        List<PageRange> valid = new ArrayList<>();
        for (PageRange range : ranges) if (range.getStart() <= range.getEnd()) valid.add(range);
        return valid.toArray(new PageRange[0]);
    }

    private static String readable(Exception error) {
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }
}
