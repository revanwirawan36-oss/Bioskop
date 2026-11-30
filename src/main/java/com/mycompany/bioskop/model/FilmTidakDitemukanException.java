package com.mycompany.bioskop.model;

public class FilmTidakDitemukanException extends Exception {
    public FilmTidakDitemukanException(String message) {
        super(message);
    }
}
