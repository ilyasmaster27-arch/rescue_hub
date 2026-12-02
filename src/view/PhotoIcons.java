package view;

import model.ReportPhoto;
import service.ReportImages;

import javax.swing.ImageIcon;
import java.io.IOException;
import java.util.WeakHashMap;

final class PhotoIcons {
    private static final WeakHashMap<ReportPhoto, ImageIcon> THUMBNAILS = new WeakHashMap<>();

    private PhotoIcons() {}

    static ImageIcon thumbnail(ReportPhoto photo) {
        if (photo == null) {
            return null;
        }
        if (!THUMBNAILS.containsKey(photo)) {
            THUMBNAILS.put(photo, preview(photo, 36, 34));
        }
        return THUMBNAILS.get(photo);
    }

    static ImageIcon preview(ReportPhoto photo, int width, int height) {
        if (photo != null) {
            try {
                var image = ReportImages.preview(photo, width, height);
                if (image != null) {
                    return new ImageIcon(image, "Фото объявления");
                }
            } catch (IOException exception) {
                System.getLogger(PhotoIcons.class.getName()).log(System.Logger.Level.WARNING,
                        "Не удалось прочитать фото объявления", exception);
            }
        }
        return null;
    }
}
