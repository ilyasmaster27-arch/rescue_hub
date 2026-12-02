package model;

public final class ReportPhoto {
    private final byte[] jpeg;

    public ReportPhoto(byte[] jpeg) {
        this.jpeg = jpeg.clone();
    }

    public byte[] jpeg() {
        return jpeg.clone();
    }
}
