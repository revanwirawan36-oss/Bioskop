package com.mycompany.bioskop.model;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectStreamClass;

final class DataCinemaInputStream extends ObjectInputStream {
    DataCinemaInputStream(InputStream input) throws IOException {
        super(input);
    }

    @Override
    protected Class<?> resolveClass(ObjectStreamClass descriptor)
            throws IOException, ClassNotFoundException {
        // File Modul 11–14 masih menunjuk class sebelum pemisahan package MVC.
        return switch (descriptor.getName()) {
            case "com.mycompany.bioskop.Film" -> Film.class;
            case "com.mycompany.bioskop.Film2D" -> Film2D.class;
            case "com.mycompany.bioskop.Film3D" -> Film3D.class;
            case "com.mycompany.bioskop.FilmIMAX" -> FilmIMAX.class;
            case "com.mycompany.bioskop.Film4DX" -> Film4DX.class;
            case "com.mycompany.bioskop.Pelanggan" -> Pelanggan.class;
            default -> super.resolveClass(descriptor);
        };
    }
}
