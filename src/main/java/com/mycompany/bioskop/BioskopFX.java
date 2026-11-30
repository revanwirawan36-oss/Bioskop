package com.mycompany.bioskop;

import java.io.IOException;
import java.net.URL;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class BioskopFX extends Application {
    private static final String JUDUL_AWAL = "Smart Cinema | Halaman Awal";
    private static final String JUDUL_DASHBOARD = "Smart Cinema | Katalog Film";

    private final SmartCinema cinema = new SmartCinema("Smart Cinema");
    private final NumberFormat rupiah =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"));

    private Label status;
    private Label jumlahHasil;
    private Label judulDetail;
    private Label isiDetail;
    private TextField pencarian;
    private ListView<Film> daftar;
    private boolean adaPerubahan;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            if (!cinema.muatData()) {
                isiDataAwal();
                adaPerubahan = true;
            }
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Data bioskop gagal dimuat");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
            Platform.exit();
            return;
        }

        Button buka = tombol("Buka Dashboard", "primary");
        Button kembali = tombol("Halaman Awal", "secondary");
        Scene halamanAwal = buatHalamanAwal(buka);
        Scene dashboard = buatDashboard(kembali);

        buka.setOnAction(event -> bukaScene(stage, dashboard, JUDUL_DASHBOARD));
        kembali.setOnAction(event -> bukaScene(stage, halamanAwal, JUDUL_AWAL));

        stage.setMinWidth(1040);
        stage.setMinHeight(700);
        stage.setOnCloseRequest(event -> {
            if (adaPerubahan && !simpanData()) {
                event.consume();
                bukaScene(stage, dashboard, JUDUL_DASHBOARD);
            }
        });

        bukaScene(stage, halamanAwal, JUDUL_AWAL);
        stage.show();
        stage.centerOnScreen();
    }

    private Scene buatHalamanAwal(Button buka) {
        Label nama = label("Smart Cinema", "hero-title");
        Label deskripsi = label(
                "Kelola katalog dan jadwal tayang dalam satu dashboard.", "hero-copy");
        deskripsi.setWrapText(true);

        VBox hero = new VBox(16, nama, deskripsi, buka);
        hero.getStyleClass().add("hero");
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setMaxWidth(740);
        hero.setMaxHeight(Region.USE_PREF_SIZE);

        BorderPane halaman = new BorderPane(hero);
        halaman.getStyleClass().add("welcome");
        return buatScene(halaman);
    }

        private Scene buatDashboard(Button kembali) {
        Button simpan = tombol("Simpan Data", "primary");
        simpan.setOnAction(event -> simpanData());

        MenuOperasionalFX operasional = new MenuOperasionalFX(cinema, kembali, () -> {
            adaPerubahan = true;
            tampilkanStatus(
                    "Pelanggan ditambahkan. Klik Simpan Data untuk menyimpannya.", false);
        });

        Runnable muatUlang = () -> {
            if (adaPerubahan) {
                Alert konfirmasi = new Alert(
                        Alert.AlertType.CONFIRMATION,
                        "Perubahan yang belum disimpan akan hilang jika data lama berhasil dimuat."
                );
                konfirmasi.initOwner(kembali.getScene().getWindow());
                konfirmasi.setHeaderText("Muat ulang data tersimpan?");

                if (konfirmasi.showAndWait()
                        .filter(javafx.scene.control.ButtonType.OK::equals)
                        .isEmpty()) {
                    return;
                }
            }

            try {
                if (!cinema.muatData()) {
                    tampilkanStatus("Belum ada file data_bioskop.dat untuk dimuat.", true);
                    return;
                }

                adaPerubahan = false;
                tampilkanFilm();
                tampilkanStatus("Data tersimpan berhasil dimuat ulang.", false);
            } catch (IOException e) {
                tampilkanStatus("Gagal memuat ulang data. " + e.getMessage(), true);
            }
        };

        Runnable simpanDanKeluar = () -> {
            if (simpanData()) {
                Stage stage = (Stage) kembali.getScene().getWindow();
                stage.close();
            }
        };

        Region jarak = new Region();
        HBox.setHgrow(jarak, Priority.ALWAYS);

        HBox navigasi = new HBox(
                12,
                label("Smart Cinema", "brand"),
                jarak,
                operasional.buatMenu(muatUlang, simpanDanKeluar),
                kembali,
                simpan
        );
        navigasi.getStyleClass().add("top-bar");
        navigasi.setAlignment(Pos.CENTER_LEFT);

        VBox katalog = buatKatalog();

        ScrollPane form = new ScrollPane(buatFormFilm());
        form.setFitToWidth(true);
        form.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        form.setPrefWidth(348);
        form.setMinWidth(348);
        form.getStyleClass().add("form-scroll");

        HBox isi = new HBox(20, katalog, form);
        isi.getStyleClass().add("dashboard-content");

        status = label("", "status");
        status.setMaxWidth(Double.MAX_VALUE);
        status.setWrapText(true);
        tampilkanStatus(adaPerubahan
                ? "Data contoh siap. Klik Simpan Data untuk menyimpannya."
                : "Data bioskop berhasil dimuat.", false);

        BorderPane dashboard = new BorderPane();
        dashboard.setTop(navigasi);
        dashboard.setCenter(isi);
        dashboard.setBottom(status);
        return buatScene(dashboard);
    }

    private VBox buatKatalog() {
        pencarian = new TextField();
        pencarian.setPromptText("Cari judul film");
        pencarian.setAccessibleText("Cari judul film");
        HBox.setHgrow(pencarian, Priority.ALWAYS);

        jumlahHasil = label("", "muted");
        HBox pencarianBar = new HBox(12, pencarian, jumlahHasil);
        pencarianBar.setAlignment(Pos.CENTER_LEFT);

        daftar = new ListView<>();
        daftar.setFixedCellSize(70);
        daftar.setAccessibleText("Daftar jadwal film");
        daftar.setPlaceholder(label("Tidak ada film yang cocok.", "muted"));
        daftar.setCellFactory(list -> buatBarisFilm());
        VBox.setVgrow(daftar, Priority.ALWAYS);

        judulDetail = label("", "film-title");
        judulDetail.setWrapText(true);
        isiDetail = label("", "muted");
        isiDetail.setWrapText(true);
        VBox detail = new VBox(6, judulDetail, isiDetail);
        detail.getStyleClass().add("film-detail");

        VBox katalog = new VBox(
                14, label("Katalog Film", "section-title"), pencarianBar, daftar, detail);
        katalog.getStyleClass().add("panel");
        HBox.setHgrow(katalog, Priority.ALWAYS);

        // KeyEvent: Esc menghapus pencarian. Enter memilih hasil pertama.
        pencarian.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                pencarian.clear();
            } else if (event.getCode() == KeyCode.ENTER && !daftar.getItems().isEmpty()) {
                daftar.getSelectionModel().selectFirst();
                daftar.scrollTo(0);
                daftar.requestFocus();
            }
        });

        daftar.getSelectionModel().selectedItemProperty().addListener(
                (observable, sebelumnya, film) -> tampilkanDetail(film));
        pencarian.textProperty().addListener(
                (observable, sebelumnya, kata) -> tampilkanFilm());

        tampilkanFilm();
        return katalog;
    }

    private ListCell<Film> buatBarisFilm() {
        Label jam = label("", "showtime");
        Label judul = label("", "film-title");
        Label meta = label("", "muted");
        Label format = label("", "format");
        Label harga = label("", "price");

        VBox info = new VBox(3, judul, meta);
        info.setMinWidth(0);
        HBox.setHgrow(info, Priority.ALWAYS);

        VBox kanan = new VBox(5, format, harga);
        kanan.setAlignment(Pos.CENTER_RIGHT);
        HBox isi = new HBox(14, jam, info, kanan);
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

                jam.setText(film.getJamTayang());
                judul.setText(film.getJudul());
                meta.setText(film.getGenre() + "  /  " + film.getStudio());
                format.setText(film.getTipe());
                harga.setText(formatHarga(film.hitungHargaTiket()));
                setAccessibleText(film.getJudul() + ", " + film.getJamTayang());
                setGraphic(isi);
            }
        };

        baris.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        isi.prefWidthProperty().bind(baris.widthProperty().subtract(28));

        // MouseEvent: klik ganda menampilkan detail jadwal dan memberi umpan balik.
        baris.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY
                    && event.getClickCount() == 2 && !baris.isEmpty()) {
                Film film = baris.getItem();
                tampilkanDetail(film);
                tampilkanStatus("Detail " + film.getJudul() + " ditampilkan.", false);
            }
        });
        return baris;
    }

    private VBox buatFormFilm() {
        TextField judul = input("Contoh: Laskar Pelangi");
        TextField genre = input("Contoh: Drama");
        TextField studio = input("Contoh: Studio 1");
        TextField durasi = input("Contoh: 110");
        TextField jam = input("Contoh: 19:30");
        TextField harga = input("Contoh: 45000");
        TextField tambahan = input("Contoh: Indonesia");

        ComboBox<String> tipe = new ComboBox<>();
        tipe.getItems().addAll("2D", "3D", "IMAX", "4DX");
        tipe.getSelectionModel().selectFirst();
        tipe.setMaxWidth(Double.MAX_VALUE);

        Label namaTambahan = label("Bahasa subtitle", "field-label");
        tipe.setOnAction(event -> {
            namaTambahan.setText(switch (tipe.getValue()) {
                case "3D" -> "Biaya kacamata (Rp)";
                case "IMAX" -> "Lebar layar (meter)";
                case "4DX" -> "Jumlah efek (1–10)";
                default -> "Bahasa subtitle";
            });
            tambahan.setPromptText(switch (tipe.getValue()) {
                case "3D" -> "Contoh: 10000";
                case "IMAX" -> "Contoh: 26,5";
                case "4DX" -> "Contoh: 6";
                default -> "Contoh: Indonesia";
            });
            tambahan.clear();
        });

        ColumnConstraints kolomKiri = new ColumnConstraints();
        kolomKiri.setPercentWidth(50);
        ColumnConstraints kolomKanan = new ColumnConstraints();
        kolomKanan.setPercentWidth(50);

        GridPane kolom = new GridPane();
        kolom.getColumnConstraints().addAll(kolomKiri, kolomKanan);
        kolom.setHgap(12);
        kolom.setVgap(12);

        kolom.add(kolomInput(label("Judul film", "field-label"), judul), 0, 0, 2, 1);
        kolom.addRow(1, kolomInput(label("Genre", "field-label"), genre),
                kolomInput(label("Format", "field-label"), tipe));
        kolom.addRow(2, kolomInput(label("Studio", "field-label"), studio),
                kolomInput(label("Jam tayang", "field-label"), jam));
        kolom.addRow(3, kolomInput(label("Durasi (menit)", "field-label"), durasi),
                kolomInput(label("Harga dasar (Rp)", "field-label"), harga));
        kolom.add(kolomInput(namaTambahan, tambahan), 0, 4, 2, 1);

        Button tambah = tombol("Tambah ke Katalog", "primary");
        tambah.setMaxWidth(Double.MAX_VALUE);

        // ActionEvent: gunakan constructor model untuk membuat dan memvalidasi film.
        tambah.setOnAction(event -> {
            try {
                String nama = judul.getText();
                String kategori = genre.getText();
                int menit = bacaBulat(durasi.getText(), "Durasi");
                double hargaDasar = bacaDesimal(harga.getText(), "Harga dasar");
                String ruangan = studio.getText();
                String waktu = jam.getText();
                String nilai = tambahan.getText();

                Film film = switch (tipe.getValue()) {
                    case "2D" -> new Film2D(
                            nama, kategori, menit, hargaDasar, ruangan, waktu, nilai);
                    case "3D" -> new Film3D(nama, kategori, menit, hargaDasar, ruangan, waktu,
                            bacaDesimal(nilai, "Biaya kacamata"));
                    case "IMAX" -> new FilmIMAX(nama, kategori, menit, hargaDasar, ruangan, waktu,
                            bacaDesimal(nilai, "Lebar layar"));
                    case "4DX" -> new Film4DX(nama, kategori, menit, hargaDasar, ruangan, waktu,
                            bacaBulat(nilai, "Jumlah efek"));
                    default -> throw new IllegalArgumentException("Pilih format film.");
                };

                cinema.tambahFilm(film);
                adaPerubahan = true;

                List.of(judul, genre, studio, durasi, jam, harga, tambahan)
                        .forEach(TextField::clear);
                pencarian.clear();
                tampilkanFilm();
                daftar.getSelectionModel().select(film);
                daftar.scrollTo(film);

                tampilkanStatus("Film ditambahkan. Klik Simpan Data untuk menyimpannya.", false);
            } catch (Exception e) {
                tampilkanStatus("Gagal menambah film. " + e.getMessage(), true);
            }
        });

        VBox panel = new VBox(16, label("Tambah Film", "section-title"), kolom, tambah);
        panel.getStyleClass().add("panel");
        return panel;
    }

    private VBox kolomInput(Label nama, Region input) {
        nama.setLabelFor(input);
        return new VBox(6, nama, input);
    }

    private void tampilkanFilm() {
        String kata = pencarian.getText().strip().toLowerCase(Locale.ROOT);
        List<Film> cocok = new ArrayList<>();

        for (int i = 0; i < cinema.getJumlahFilm(); i++) {
            Film film = cinema.getFilm(i);
            if (film.getJudul().toLowerCase(Locale.ROOT).contains(kata)) {
                cocok.add(film);
            }
        }

        Film pilihan = daftar.getSelectionModel().getSelectedItem();
        daftar.getItems().setAll(cocok);
        jumlahHasil.setText(cocok.size() + " dari " + cinema.getJumlahFilm() + " film");

        if (cocok.contains(pilihan)) {
            daftar.getSelectionModel().select(pilihan);
        } else {
            daftar.getSelectionModel().clearSelection();
        }
        tampilkanDetail(daftar.getSelectionModel().getSelectedItem());
    }

    private void tampilkanDetail(Film film) {
        if (film == null) {
            judulDetail.setText("Detail Film");
            isiDetail.setText("Pilih film dari katalog untuk melihat jadwal dan fasilitasnya.");
            return;
        }

        String tambahan = "";
        if (film instanceof Film2D film2D) {
            tambahan = "\nSubtitle: " + film2D.getBahasaSubtitle();
        } else if (film instanceof Fasilitas fasilitas) {
            tambahan = "\n" + fasilitas.getDeskripsiFasilitas();
        }

        judulDetail.setText(film.getJudul());
        isiDetail.setText(film.getTipe() + "  /  " + film.getGenre() + "  /  "
                + film.getDurasiMenit() + " menit\n"
                + film.getStudio() + "  /  " + film.getJamTayang() + "  /  "
                + formatHarga(film.hitungHargaTiket()) + tambahan);
    }

    private boolean simpanData() {
        try {
            cinema.simpanData();
            adaPerubahan = false;
            tampilkanStatus("Data berhasil disimpan.", false);
            return true;
        } catch (IOException e) {
            tampilkanStatus("Gagal menyimpan data. " + e.getMessage(), true);
            return false;
        }
    }

    private void tampilkanStatus(String pesan, boolean gagal) {
        status.setText(pesan);
        status.getStyleClass().remove("error");
        if (gagal) {
            status.getStyleClass().add("error");
        }
    }

    private Scene buatScene(Parent root) {
        Scene scene = new Scene(root, 1160, 760);
        URL css = BioskopFX.class.getResource("/com/mycompany/bioskop/bioskop.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        return scene;
    }

    private void bukaScene(Stage stage, Scene scene, String judul) {
        stage.setTitle(judul);
        stage.setScene(scene);
    }

    private Label label(String teks, String gaya) {
        Label label = new Label(teks);
        label.getStyleClass().add(gaya);
        return label;
    }

    private Button tombol(String teks, String gaya) {
        Button tombol = new Button(teks);
        tombol.getStyleClass().add(gaya);
        return tombol;
    }

    private TextField input(String contoh) {
        TextField field = new TextField();
        field.setPromptText(contoh);
        field.setMaxWidth(Double.MAX_VALUE);
        return field;
    }

    private String formatHarga(double harga) {
        return "Rp" + rupiah.format(harga);
    }

    private int bacaBulat(String teks, String kolom) {
        try {
            return Integer.parseInt(teks.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(kolom + " harus berupa bilangan bulat.");
        }
    }

    private double bacaDesimal(String teks, String kolom) {
        try {
            double nilai = Double.parseDouble(teks.strip().replace(',', '.'));
            if (Double.isFinite(nilai)) {
                return nilai;
            }
        } catch (NumberFormatException e) {
            // Gunakan pesan yang sama untuk input nonangka dan angka tak hingga.
        }
        throw new IllegalArgumentException(kolom + " harus berupa angka tanpa pemisah ribuan.");
    }

    private void isiDataAwal() throws Exception {
        cinema.tambahFilm(new Film2D(
                "Laskar Pelangi 2", "Drama", 110, 45000, "Studio 1", "13:00", "Indonesia"));
        cinema.tambahFilm(new Film2D(
                "Pengabdi Setan 3", "Horor", 105, 45000, "Studio 2", "19:30", "Inggris"));
        cinema.tambahFilm(new Film3D(
                "Avatar: Samudra", "Fiksi Ilmiah", 160, 50000, "Studio 3", "16:00", 10000));
        cinema.tambahFilm(new FilmIMAX(
                "Dune: Kiamat", "Aksi", 150, 60000, "IMAX", "20:00", 26.5));
        cinema.tambahFilm(new Film4DX(
                "Fast Racer X", "Aksi", 125, 55000, "Studio 4DX", "21:15", 6));

        cinema.tambahPelanggan(new Pelanggan("PLG001", "Budi Santoso"));
        cinema.tambahPelanggan(new Pelanggan("PLG002", "Siti Aminah"));
        cinema.tambahPelanggan(new Pelanggan("PLG003", "Rina Wijaya"));
    }
}