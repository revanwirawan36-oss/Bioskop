package com.mycompany.bioskop;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.StringConverter;

public class TransaksiController {
    @FXML private TextField idPelanggan;
    @FXML private ComboBox<Film> pilihanFilm;
    @FXML private TextField jumlahTiket;
    @FXML private CheckBox pakaiPromo;
    @FXML private TextField diskon;
    @FXML private RadioButton tunai;
    @FXML private TextArea catatan;
    @FXML private TextArea struk;
    @FXML private Label status;
    @FXML private Button tombolBeli;
    @FXML private Button tombolBaru;

    private SmartCinema cinema;

    @FXML
    private void initialize() {
        diskon.disableProperty().bind(pakaiPromo.selectedProperty().not());
        tombolBaru.setDisable(true);
        tunai.setSelected(true);
        pilihanFilm.setMaxWidth(Double.MAX_VALUE);

        pilihanFilm.setConverter(new StringConverter<>() {
            @Override
            public String toString(Film film) {
                if (film == null) {
                    return "";
                }
                return film.getJudul() + " | " + film.getTipe() + " | " + film.getJamTayang();
            }

            @Override
            public Film fromString(String teks) {
                throw new UnsupportedOperationException("Pilih film dari daftar.");
            }
        });
    }

    public void pasangData(SmartCinema cinema) {
    this.cinema = cinema;

    List<Film> film = new ArrayList<>();
    for (int i = 0; i < cinema.getJumlahFilm(); i++) {
        film.add(cinema.getFilm(i));
    }
    pilihanFilm.getItems().setAll(film);
    }

    @FXML
    private void pilihPelanggan() {
        List<Pelanggan> pelanggan = cinema.getDaftarPelanggan();
        if (pelanggan.isEmpty()) {
            beriPesan(
                    Alert.AlertType.WARNING,
                    "Daftar pelanggan kosong",
                    "Tambahkan pelanggan dulu melalui menu Manajemen Pelanggan."
            );
            return;
        }

        List<String> labelPelanggan = pelanggan.stream()
                .map(p -> p.getId() + " | " + p.getNama())
                .toList();

        ChoiceDialog<String> dialog =
                new ChoiceDialog<>(labelPelanggan.get(0), labelPelanggan);
        dialog.initOwner(idPelanggan.getScene().getWindow());
        dialog.setTitle("Pilih Pelanggan");
        dialog.setHeaderText("Pelanggan terdaftar");
        dialog.setContentText("Pilih pelanggan");

        dialog.showAndWait().ifPresent(pilihan -> {
            int indeks = labelPelanggan.indexOf(pilihan);
            idPelanggan.setText(pelanggan.get(indeks).getId());
        });
    }

    @FXML
    private void tanganiTombol(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER && !tombolBeli.isDisabled()) {
            event.consume();
            catatPembelian();
        }
    }

    @FXML
    private void catatPembelian() {
        if (tombolBeli.isDisabled()) {
            return;
        }

        try {
            Pelanggan pelanggan = ambilPelanggan();
            Film film = pilihanFilm.getValue();
            if (film == null) {
                throw new IllegalArgumentException("Pilih film dan jam tayang.");
            }

            int jumlah = bacaJumlah();
            double potongan = bacaDiskon();
            String pembayaran = tunai.isSelected() ? "Tunai" : "Nontunai";

            if (!konfirmasi(pelanggan, film, jumlah, potongan, pembayaran)) {
                status.setText("Transaksi dibatalkan.");
                return;
            }

            String hasil = TransaksiPembelian.beliDanCatat(
                    pelanggan, film, jumlah, potongan, pembayaran, catatan.getText()
            );

            struk.setText(hasil);
            struk.positionCaret(0);
            status.setText("Transaksi berhasil dicatat.");
            tombolBeli.setDisable(true);
            tombolBaru.setDisable(false);

            beriPesan(
                    Alert.AlertType.INFORMATION,
                    "Transaksi berhasil",
                    "Struk sudah tampil dan pembelian tercatat di log transaksi."
            );
        } catch (IllegalArgumentException e) {
            status.setText(e.getMessage());
            beriPesan(Alert.AlertType.WARNING, "Periksa input", e.getMessage());
        } catch (IOException e) {
            status.setText("Transaksi gagal dicatat.");
            beriPesan(Alert.AlertType.ERROR, "Gagal menulis log transaksi", e.getMessage());
        }
    }

    private Pelanggan ambilPelanggan() {
        String id = idPelanggan.getText().strip();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("Isi atau pilih ID pelanggan.");
        }

        Pelanggan pelanggan = cinema.getPelanggan(id);
        if (pelanggan == null) {
            throw new IllegalArgumentException("ID pelanggan belum terdaftar.");
        }
        return pelanggan;
    }

    private int bacaJumlah() {
        int jumlah;
        try {
            jumlah = Integer.parseInt(jumlahTiket.getText().strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Jumlah tiket harus berupa bilangan bulat.");
        }

        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah tiket harus lebih dari nol.");
        }
        return jumlah;
    }

    private double bacaDiskon() {
        if (!pakaiPromo.isSelected()) {
            return 0;
        }

        double nilai;
        try {
            nilai = Double.parseDouble(diskon.getText().strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Masukkan diskon dalam angka.");
        }

        if (!Double.isFinite(nilai) || nilai < 1 || nilai > 50) {
            throw new IllegalArgumentException("Diskon promo harus antara 1 dan 50 persen.");
        }
        return nilai;
    }

    private boolean konfirmasi(Pelanggan pelanggan, Film film, int jumlah,
                               double potongan, String pembayaran) {
        ButtonType catat = new ButtonType(
                "Catat Pembelian", ButtonBar.ButtonData.OK_DONE
        );
        String ringkasan = String.format(
                "%s (%s)%n%s | %s | %s%n%d tiket | Diskon %s%% | %s",
                pelanggan.getNama(), pelanggan.getId(), film.getJudul(), film.getStudio(),
                film.getJamTayang(), jumlah, Double.toString(potongan), pembayaran
        );

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION, ringkasan, catat, ButtonType.CANCEL
        );
        alert.initOwner(idPelanggan.getScene().getWindow());
        alert.setTitle("Konfirmasi Transaksi");
        alert.setHeaderText("Catat pembelian ini?");
        return alert.showAndWait().filter(catat::equals).isPresent();
    }

    private void beriPesan(Alert.AlertType jenis, String judul, String pesan) {
        Alert alert = new Alert(jenis);
        alert.initOwner(idPelanggan.getScene().getWindow());
        alert.setTitle("Smart Cinema");
        alert.setHeaderText(judul);
        alert.setContentText(pesan);
        alert.showAndWait();
    }

    @FXML
    private void mulaiTransaksiBaru() {
        idPelanggan.clear();
        pilihanFilm.getSelectionModel().clearSelection();
        jumlahTiket.setText("1");
        pakaiPromo.setSelected(false);
        diskon.clear();
        tunai.setSelected(true);
        catatan.clear();
        struk.clear();
        status.setText("Isi data transaksi untuk membuat struk.");
        tombolBeli.setDisable(false);
        tombolBaru.setDisable(true);
        idPelanggan.requestFocus();
    }
}