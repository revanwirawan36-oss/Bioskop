package com.mycompany.bioskop.controller;

import com.mycompany.bioskop.model.Fasilitas;
import com.mycompany.bioskop.model.Film;
import com.mycompany.bioskop.model.Film2D;
import com.mycompany.bioskop.model.Film3D;
import com.mycompany.bioskop.model.Film4DX;
import com.mycompany.bioskop.model.FilmIMAX;
import com.mycompany.bioskop.model.SmartCinema;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class DashboardController {
    private static final String VIEW = "/com/mycompany/bioskop/view/";
    private final NumberFormat rupiah =
            NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));

    @FXML private TextField pencarian;
    @FXML private Label jumlahHasil;
    @FXML private ListView<Film> daftar;
    @FXML private Label judulDetail;
    @FXML private Label isiDetail;
    @FXML private Button tombolUbah;
    @FXML private Label judulForm;
    @FXML private TextField judul;
    @FXML private TextField genre;
    @FXML private ComboBox<String> tipe;
    @FXML private TextField studio;
    @FXML private TextField jam;
    @FXML private TextField durasi;
    @FXML private TextField harga;
    @FXML private Label labelTambahan;
    @FXML private TextField tambahan;
    @FXML private Button tombolForm;
    @FXML private Button tombolBatal;
    @FXML private Label status;

    private SmartCinema cinema;
    private Runnable keHalamanAwal;
    private Runnable keluar;
    private Film sedangDiubah;
    private boolean adaPerubahan;

    @FXML
    private void initialize() {
        tipe.getItems().setAll("2D", "3D", "IMAX", "4DX");
        tipe.setMaxWidth(Double.MAX_VALUE);
        tombolForm.setMaxWidth(Double.MAX_VALUE);
        status.setMaxWidth(Double.MAX_VALUE);

        daftar.setCellFactory(view -> buatBarisFilm());
        daftar.getSelectionModel().selectedItemProperty()
                .addListener((observable, lama, baru) -> tampilkanDetail(baru));
        pencarian.textProperty().addListener((observable, lama, baru) -> tampilkanFilm());

        resetForm();
        tampilkanDetail(null);
    }

    public void pasangData(SmartCinema cinema, boolean dataContoh,
                           Runnable keHalamanAwal, Runnable keluar) {
        this.cinema = cinema;
        this.keHalamanAwal = keHalamanAwal;
        this.keluar = keluar;
        adaPerubahan = dataContoh;

        tampilkanFilm();
        status(dataContoh ? "Data contoh siap. Klik Simpan Data untuk menyimpannya."
                : "Data bioskop berhasil dimuat.", false);
    }

    @FXML
    private void tanganiTombolCari(KeyEvent event) {
        if (event.getCode() == KeyCode.ESCAPE) {
            pencarian.clear();
        } else if (event.getCode() == KeyCode.ENTER && !daftar.getItems().isEmpty()) {
            daftar.getSelectionModel().selectFirst();
            daftar.scrollTo(0);
            daftar.requestFocus();
            event.consume();
        }
    }

    private void tampilkanFilm() {
        Film pilihan = daftar.getSelectionModel().getSelectedItem();
        List<Film> cocok = cinema.filterJudul(pencarian.getText());
        daftar.getItems().setAll(cocok);
        if (cocok.contains(pilihan)) {
            daftar.getSelectionModel().select(pilihan);
        } else {
            daftar.getSelectionModel().clearSelection();
        }

        jumlahHasil.setText(cocok.size() + " dari " + cinema.getJumlahFilm() + " film");
        tampilkanDetail(daftar.getSelectionModel().getSelectedItem());
    }

    private void tampilkanDetail(Film film) {
        tombolUbah.setDisable(film == null);
        if (film == null) {
            judulDetail.setText("Detail Film");
            isiDetail.setText("Pilih film dari katalog untuk melihat jadwal dan fasilitasnya.");
            return;
        }

        String rincian = "";
        if (film instanceof Film2D film2D) {
            rincian = "\nSubtitle: " + film2D.getBahasaSubtitle();
        } else if (film instanceof Fasilitas fasilitas) {
            rincian = "\n" + fasilitas.getDeskripsiFasilitas();
        }

        judulDetail.setText(film.getJudul());
        isiDetail.setText(film.getTipe() + "  /  " + film.getGenre() + "  /  "
                + film.getDurasiMenit() + " menit\n"
                + film.getStudio() + "  /  " + film.getJamTayang() + "  /  "
                + formatHarga(film.hitungHargaTiket()) + rincian);
    }

    @FXML
    private void ubahKolomTambahan() {
        String format = tipe.getValue();
        if (format == null) {
            return;
        }
        String label = switch (format) {
            case "3D" -> "Biaya kacamata (Rp)";
            case "IMAX" -> "Lebar layar (meter)";
            case "4DX" -> "Jumlah efek (1–10)";
            default -> "Bahasa subtitle";
        };
        labelTambahan.setText(label);
        tambahan.setAccessibleText(label);
        tambahan.setPromptText(switch (format) {
            case "3D" -> "Contoh: 10000";
            case "IMAX" -> "Contoh: 26,5";
            case "4DX" -> "Contoh: 6";
            default -> "Contoh: Indonesia";
        });
        tambahan.clear();
    }

    @FXML
    private void mulaiUbahFilm() {
        Film pilihan = daftar.getSelectionModel().getSelectedItem();
        if (pilihan == null) {
            return;
        }

        sedangDiubah = pilihan;
        judulForm.setText("Ubah Film");
        tombolForm.setText("Simpan Perubahan");
        tombolBatal.setVisible(true);
        tombolBatal.setManaged(true);

        judul.setText(pilihan.getJudul());
        genre.setText(pilihan.getGenre());
        tipe.setValue(pilihan.getTipe());
        studio.setText(pilihan.getStudio());
        jam.setText(pilihan.getJamTayang());
        durasi.setText(Integer.toString(pilihan.getDurasiMenit()));
        harga.setText(Double.toString(pilihan.getHargaDasar()));

        String nilaiTambahan = "";
        if (pilihan instanceof Film2D film) {
            nilaiTambahan = film.getBahasaSubtitle();
        } else if (pilihan instanceof Film3D film) {
            nilaiTambahan = Double.toString(film.getBiayaKacamata());
        } else if (pilihan instanceof FilmIMAX film) {
            nilaiTambahan = Double.toString(film.getUkuranLayar());
        } else if (pilihan instanceof Film4DX film) {
            nilaiTambahan = Integer.toString(film.getJumlahEfek());
        }
        tambahan.setText(nilaiTambahan);
        judul.requestFocus();
        status("Mengubah film " + pilihan.getJudul() + ".", false);
    }

    @FXML
    private void batalUbah() {
        resetForm();
        status("Perubahan film dibatalkan.", false);
    }

    @FXML
    private void simpanFilm() {
        boolean mengubah = sedangDiubah != null;
        try {
            Film film = cinema.simpanFilm(sedangDiubah, tipe.getValue(), judul.getText(),
                    genre.getText(), durasi.getText(), harga.getText(), studio.getText(),
                    jam.getText(), tambahan.getText());
            adaPerubahan = true;
            resetForm();
            pencarian.clear();
            tampilkanFilm();
            daftar.getSelectionModel().select(film);
            daftar.scrollTo(film);
            status(mengubah ? "Film berhasil diubah. Klik Simpan Data untuk menyimpannya."
                    : "Film ditambahkan. Klik Simpan Data untuk menyimpannya.", false);
        } catch (Exception e) {
            status(e.getMessage(), true);
            tampilkanAlert(Alert.AlertType.WARNING, "Periksa data film", e.getMessage());
        }
    }

    private void resetForm() {
        sedangDiubah = null;
        judulForm.setText("Tambah Film");
        tombolForm.setText("Tambah ke Katalog");
        tombolBatal.setVisible(false);
        tombolBatal.setManaged(false);
        List.of(judul, genre, studio, jam, durasi, harga, tambahan).forEach(TextField::clear);
        tipe.getSelectionModel().selectFirst();
    }

    @FXML
    private void bukaAwal() {
        keHalamanAwal.run();
    }

    @FXML
    private void simpanDanKeluar() {
        if (simpanData()) {
            keluar.run();
        }
    }

    public boolean siapDitutup() {
        return !adaPerubahan || simpanData();
    }

    @FXML
    private boolean simpanData() {
        try {
            cinema.simpanData();
            adaPerubahan = false;
            status("Data disimpan ke data_bioskop.dat.", false);
            return true;
        } catch (IOException e) {
            status("Gagal menyimpan data. " + e.getMessage(), true);
            return false;
        }
    }

    @FXML
    private void muatUlang() {
        if (adaPerubahan || sedangDiubah != null) {
            Alert alert = buatAlert(Alert.AlertType.CONFIRMATION, "Muat ulang data tersimpan?",
                    "Perubahan yang belum disimpan akan hilang jika pemuatan berhasil.");
            if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }

        try {
            if (!cinema.muatData()) {
                status("Belum ada file data_bioskop.dat untuk dimuat.", true);
                return;
            }
            adaPerubahan = false;
            resetForm();
            tampilkanFilm();
            status("Data tersimpan berhasil dimuat ulang.", false);
        } catch (IOException e) {
            status("Gagal memuat ulang data. " + e.getMessage(), true);
            tampilkanAlert(Alert.AlertType.ERROR, "Data gagal dimuat", e.getMessage());
        }
    }

    @FXML
    private void bukaTransaksi() {
        if (cinema.getJumlahFilm() == 0) {
            tampilkanAlert(Alert.AlertType.INFORMATION, "Katalog kosong",
                    "Tambahkan film ke katalog terlebih dahulu.");
            return;
        }
        bukaJendela("TransaksiView.fxml", "Transaksi Tiket", 820, 620, loader -> {
            TransaksiController controller = loader.getController();
            controller.pasangData(cinema);
        });
    }

    @FXML private void bukaPencarian() { bukaOperasional(OperasionalController.Bagian.PENCARIAN); }
    @FXML private void bukaSimulasi() { bukaOperasional(OperasionalController.Bagian.SIMULASI); }
    @FXML private void bukaPelanggan() { bukaOperasional(OperasionalController.Bagian.PELANGGAN); }
    @FXML private void bukaInfo() { bukaOperasional(OperasionalController.Bagian.GEDUNG); }
    @FXML private void bukaLog() { bukaOperasional(OperasionalController.Bagian.LOG); }

    private void bukaOperasional(OperasionalController.Bagian bagian) {
        bukaJendela("OperasionalView.fxml", "Operasional", 690, 560, loader -> {
            OperasionalController controller = loader.getController();
            controller.pasangData(cinema, bagian, () -> {
                adaPerubahan = true;
                status("Pelanggan ditambahkan. Klik Simpan Data untuk menyimpannya.", false);
            });
        });
    }

    private void bukaJendela(String view, String judul, int lebar, int tinggi,
                            Consumer<FXMLLoader> hubungkanController) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(VIEW + view));
            Scene scene = new Scene(loader.load(), lebar, tinggi);
            hubungkanController.accept(loader);
            scene.getStylesheets().addAll(status.getScene().getStylesheets());

            Stage jendela = new Stage();
            jendela.initOwner(status.getScene().getWindow());
            jendela.initModality(Modality.WINDOW_MODAL);
            jendela.setTitle("Smart Cinema | " + judul);
            jendela.setScene(scene);
            jendela.show();
        } catch (IOException e) {
            tampilkanAlert(Alert.AlertType.ERROR, "Tampilan gagal dibuka", e.getMessage());
        }
    }

    private void status(String pesan, boolean gagal) {
        status.setText(pesan);
        status.getStyleClass().remove("error");
        if (gagal) {
            status.getStyleClass().add("error");
        }
    }

    private Alert buatAlert(Alert.AlertType jenis, String judul, String pesan) {
        Alert alert = new Alert(jenis);
        alert.initOwner(status.getScene().getWindow());
        alert.setHeaderText(judul);
        alert.setContentText(pesan);
        return alert;
    }

    private void tampilkanAlert(Alert.AlertType jenis, String judul, String pesan) {
        buatAlert(jenis, judul, pesan).showAndWait();
    }

    private String formatHarga(double nilai) {
        return "Rp" + rupiah.format(nilai);
    }

    private ListCell<Film> buatBarisFilm() {
        Label waktu = new Label();
        waktu.getStyleClass().add("showtime");
        Label nama = new Label();
        nama.getStyleClass().add("film-title");
        Label meta = new Label();
        meta.getStyleClass().add("muted");
        Label format = new Label();
        format.getStyleClass().add("format");
        Label hargaTiket = new Label();
        hargaTiket.getStyleClass().add("price");

        VBox info = new VBox(3, nama, meta);
        info.setMinWidth(0);
        HBox.setHgrow(info, Priority.ALWAYS);
        VBox kanan = new VBox(5, format, hargaTiket);
        kanan.setAlignment(Pos.CENTER_RIGHT);
        HBox isi = new HBox(14, waktu, info, kanan);
        isi.setAlignment(Pos.CENTER_LEFT);

        ListCell<Film> baris = new ListCell<>() {
            @Override
            protected void updateItem(Film film, boolean kosong) {
                super.updateItem(film, kosong);
                if (kosong || film == null) {
                    setGraphic(null);
                    setAccessibleText(null);
                    return;
                }
                waktu.setText(film.getJamTayang());
                nama.setText(film.getJudul());
                meta.setText(film.getGenre() + "  /  " + film.getStudio());
                format.setText(film.getTipe());
                hargaTiket.setText(formatHarga(film.hitungHargaTiket()));
                setAccessibleText(film.getJudul() + ", " + film.getJamTayang());
                setGraphic(isi);
            }
        };

        baris.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        isi.prefWidthProperty().bind(baris.widthProperty().subtract(28));
        baris.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2
                    && !baris.isEmpty()) {
                tampilkanDetail(baris.getItem());
                status("Detail " + baris.getItem().getJudul() + " ditampilkan.", false);
            }
        });
        return baris;
    }
}
