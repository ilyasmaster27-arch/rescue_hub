package service;

import model.ReportPhoto;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ReportImages {
    private static final int MAX_SIDE = 720;
    private static final long MAX_FILE_BYTES = 20L * 1024 * 1024;
    private static final long MAX_PIXELS = 100_000_000;

    private ReportImages() {}

    public static ReportPhoto read(Path path) throws IOException {
        if (Files.size(path) > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("Размер файла должен быть не больше 20 МБ.");
        }
        try (var input = ImageIO.createImageInputStream(path.toFile())) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw unsupportedFormat();
            }
            var reader = readers.next();
            try {
                if (!reader.getFormatName().equalsIgnoreCase("JPEG") && !reader.getFormatName().equalsIgnoreCase("PNG")) {
                    throw unsupportedFormat();
                }
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS) {
                    throw new IllegalArgumentException("Изображение слишком большое. Выберите фото до 100 мегапикселей.");
                }
                var parameters = reader.getDefaultReadParam();
                int step = Math.max(1, Math.max(width, height) / MAX_SIDE);
                parameters.setSourceSubsampling(step, step, 0, 0);
                BufferedImage photo = fit(reader.read(0, parameters), MAX_SIDE, MAX_SIDE);
                var output = new ByteArrayOutputStream();
                if (!ImageIO.write(photo, "JPEG", output)) {
                    throw new IOException("Кодировщик JPEG недоступен.");
                }
                return new ReportPhoto(output.toByteArray());
            } finally {
                reader.dispose();
            }
        }
    }

    public static BufferedImage preview(ReportPhoto photo, int width, int height) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(photo.jpeg()));
        return image == null ? null : fit(image, width, height);
    }

    private static IllegalArgumentException unsupportedFormat() {
        return new IllegalArgumentException("Выберите изображение в формате JPG или PNG.");
    }

    private static BufferedImage fit(BufferedImage image, int width, int height) {
        double scale = Math.min(1, Math.min((double) width / image.getWidth(), (double) height / image.getHeight()));
        int targetWidth = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int targetHeight = Math.max(1, (int) Math.round(image.getHeight() * scale));
        BufferedImage result = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        var graphics = result.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, targetWidth, targetHeight);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(image, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }
}
