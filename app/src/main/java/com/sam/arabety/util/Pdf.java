package com.sam.arabety.util;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;

import java.io.OutputStream;
import java.util.List;

public class Pdf {

    private static final int W = 595, H = 842, M = 40;

    public static void write(OutputStream os, String title, List<String> lines) throws Exception {
        PdfDocument doc = new PdfDocument();
        TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setTextSize(18);
        titlePaint.setColor(0xFF0E6B5C);
        titlePaint.setTypeface(Typeface.DEFAULT_BOLD);

        TextPaint body = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        body.setTextSize(11);
        body.setColor(Color.BLACK);

        int pageNo = 1;
        int y = M;
        PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(W, H, pageNo).create());
        Canvas c = page.getCanvas();

        c.drawText(title, W - M - titlePaint.measureText(title), M + 12, titlePaint);
        y = M + 40;

        for (String line : lines) {
            StaticLayout sl = StaticLayout.Builder
                    .obtain(line, 0, line.length(), body, W - 2 * M)
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(3f, 1f)
                    .build();
            if (y + sl.getHeight() > H - M) {
                doc.finishPage(page);
                pageNo++;
                page = doc.startPage(new PdfDocument.PageInfo.Builder(W, H, pageNo).create());
                c = page.getCanvas();
                y = M;
            }
            c.save();
            c.translate(0, y);
            sl.draw(c);
            c.restore();
            y += sl.getHeight() + 4;
        }
        doc.finishPage(page);
        doc.writeTo(os);
        doc.close();
    }
}
