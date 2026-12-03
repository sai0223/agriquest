package com.agriquest.agriquest_backend.service;

import com.agriquest.agriquest_backend.exception.BadRequestException;
import java.io.*;
import java.util.Base64;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.ai.content.Media;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.MimeTypeUtils;

public final class FarmImage {
    private FarmImage() {}

    public static Media validate(String data, int maxBytes, int maxEdge) {
        int comma = data.indexOf(',');
        String format = switch (comma < 0 ? "" : data.substring(0,comma)) {
            case "data:image/jpeg;base64" -> "JPEG";
            case "data:image/png;base64" -> "PNG";
            default -> throw invalid();
        };
        if (data.length()-comma-1 > 4*((maxBytes+2)/3)) throw invalid();
        try {
            byte[] bytes = Base64.getDecoder().decode(data.substring(comma+1));
            if (bytes.length < 16 || bytes.length > maxBytes) throw invalid();
            int n = bytes.length;
            if (format.equals("JPEG") && (bytes[n-2] != (byte)0xff || bytes[n-1] != (byte)0xd9)) throw invalid();
            if (format.equals("PNG") && !(bytes[n-8]=='I' && bytes[n-7]=='E' && bytes[n-6]=='N' && bytes[n-5]=='D')) throw invalid();
            try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) throw invalid();
                var reader = readers.next();
                try {
                    if (!format.equalsIgnoreCase(reader.getFormatName())) throw invalid();
                    reader.setInput(input,true,true);
                    int width = reader.getWidth(0), height = reader.getHeight(0);
                    if (width < 1 || height < 1 || width > maxEdge || height > maxEdge) throw invalid();
                    reader.addIIOReadWarningListener((source,warning) -> { throw invalid(); });
                    var pixels = reader.read(0);
                    var buffer = new ByteArrayOutputStream();
                    try (var output = new MemoryCacheImageOutputStream(buffer)) {
                        if (!ImageIO.write(pixels,format,output)) throw invalid();
                    } finally { pixels.flush(); }
                    if (buffer.size()>maxBytes) throw invalid();
                    return new Media(format.equals("JPEG") ? MimeTypeUtils.IMAGE_JPEG : MimeTypeUtils.IMAGE_PNG,
                            new ByteArrayResource(buffer.toByteArray()));
                } finally { reader.dispose(); }
            }
        } catch (IOException | IllegalArgumentException failure) { throw invalid(); }
    }
    private static BadRequestException invalid() {
        return new BadRequestException("Use a complete JPEG or PNG farm capture within the image limits.");
    }
}
