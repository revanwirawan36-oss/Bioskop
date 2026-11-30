package com.mycompany.bioskop.controller;

import com.mycompany.bioskop.model.Film;
import com.mycompany.bioskop.model.Pelanggan;
import com.mycompany.bioskop.model.SmartCinema;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

public class OperasionalController {
    public enum Bagian { PENCARIAN, SIMULASI, PELANGGAN, GEDUNG, LOG }

    @FXML private TabPane tabPane;
    @FXML private Tab tabPencarian;
    @FXML private Tab tabSimulasi;
    @FXML private Tab tabPelanggan;
    @FXML private Tab tabGedung;
    @FXML private Tab tabLog;
    @FXML private TextField genre;
    @FXML private TextField hargaMaksimum;
    @FXML private TextField durasiMaksimum;
    @FXML private TextArea hasilPencarian;
    @FXML private ComboBox<Film> pilihanFilm;
    @FXML private TextArea hasilSimulasi;
    @FXML private TextField idPelanggan;
    @FXML private TextField namaPelanggan;
    @FXML private TextArea hasilPelanggan;
    @FXML private TextArea infoGedung;
    @FXML private TextArea logTransaksi;

    private SmartCinema cinema;
    private Runnable pelangganDitambah;

    @FXML
    private void initialize() {
        pilihanFilm.setMaxWidth(Double.MAX_VALUE);
        pilihanFilm.setConverter(new StringConverter<>() {
            @Override
            public String toString(Film film) {
                return film == null ? ""
                        : film.getJudul() + " | " + film.getTipe() + " | " + film.getJamTayang();
            }

            @Override
            public Film fromString(String teks) {
                throw new UnsupportedOperationException("Pilih film dari daftar.");
            }
        });
    }

    public void pasangData(SmartCinema cinema, Bagian bagian, Runnable pelangganDitambah) {
        this.cinema = cinema;
        this.pelangganDitambah = pelangganDitambah;
        pilihanFilm.getItems().setAll(cinema.getDaftarFilm());
        pilihanFilm.getSelectionModel().selectFirst();
        lihatSemuaPelanggan();
        perbaruiInfoGedung();
        perbaruiLog();

        Tab tujuan = switch (bagian) {
            case PENCARIAN -> tabPencarian;
            case SIMULASI -> tabSimulasi;
            case PELANGGAN -> tabPelanggan;
            case GEDUNG -> tabGedung;
            case LOG -> tabLog;
        };
        tabPane.getSelectionModel().select(tujuan);
    }

    @FXML
    private void cariGenre() {
        try {
            double harga = Double.parseDouble(hargaMaksimum.getText().strip().replace(',', '.'));
            tampilkanHasilCari(cinema.filterGenreDanHarga(genre.getText(), harga));
        } catch (NumberFormatException e) {
            hasilPencarian.setText("Harga maksimum harus berupa angka tanpa pemisah ribuan.");
        } catch (IllegalArgumentException e) {
            hasilPencarian.setText(e.getMessage());
        }
    }

    @FXML
    private void cariDurasi() {
        try {
            int durasi = Integer.parseInt(durasiMaksimum.getText().strip());
            tampilkanHasilCari(cinema.filterDurasi(durasi));
        } catch (NumberFormatException e) {
            hasilPencarian.setText("Durasi maksimum harus berupa bilangan bulat.");
        } catch (IllegalArgumentException e) {
            hasilPencarian.setText(e.getMessage());
        }
    }

    private void tampilkanHasilCari(List<Film> film) {
        String hasil = film.stream()
                .map(f -> String.format("%s | %s | %d menit | Rp%,.0f",
                        f.getJudul(), f.getGenre(), f.getDurasiMenit(), f.hitungHargaTiket()))
                .collect(Collectors.joining("\n"));
        hasilPencarian.setText(hasil.isEmpty() ? "Tidak ada film yang cocok." : hasil);
    }

    @FXML
    private void simulasiSatu() {
        Film film = pilihanFilm.getValue();
        hasilSimulasi.setText(film == null ? "Belum ada film untuk disimulasikan." : film.simulasiTeks());
    }

    @FXML
    private void simulasiSemua() {
        String hasil = cinema.getDaftarFilm().stream()
                .map(Film::simulasiTeks).collect(Collectors.joining("\n\n"));
        hasilSimulasi.setText(hasil.isEmpty() ? "Belum ada film untuk disimulasikan." : hasil);
    }

    @FXML
    private void tambahPelanggan() {
        try {
            Pelanggan pelanggan = new Pelanggan(idPelanggan.getText(), namaPelanggan.getText());
            cinema.tambahPelanggan(pelanggan);
            pelangganDitambah.run();
            idPelanggan.clear();
            namaPelanggan.clear();
            hasilPelanggan.setText("Pelanggan ditambahkan.\n\n" + daftarPelanggan());
            perbaruiInfoGedung();
        } catch (Exception e) {
            hasilPelanggan.setText(e.getMessage());
        }
    }

    @FXML
    private void cariPelanggan() {
        Pelanggan pelanggan = cinema.getPelanggan(idPelanggan.getText());
        hasilPelanggan.setText(pelanggan == null
                ? "Pelanggan dengan ID tersebut belum terdaftar."
                : pelanggan.getId() + " | " + pelanggan.getNama());
    }

    @FXML
    private void lihatSemuaPelanggan() {
        hasilPelanggan.setText(daftarPelanggan());
    }

    private String daftarPelanggan() {
        List<Pelanggan> pelanggan = cinema.getDaftarPelanggan();
        return "Total pelanggan: " + pelanggan.size() + "\n\n" + pelanggan.stream()
                .map(p -> p.getId() + " | " + p.getNama())
                .collect(Collectors.joining("\n"));
    }

    private void perbaruiInfoGedung() {
        infoGedung.setText(cinema.infoGedungTeks());
    }

    @FXML
    private void perbaruiLog() {
        try {
            String teks = cinema.bacaLogTeks();
            logTransaksi.setText(teks.isBlank() ? "Belum ada transaksi." : teks);
        } catch (IOException e) {
            logTransaksi.setText("Gagal membuka log. " + e.getMessage());
        }
    }
}
