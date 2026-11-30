package com.mycompany.bioskop;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public class MenuOperasionalFX {
    private final SmartCinema cinema;
    private final Node pemilik;
    private final Runnable pelangganDitambah;

    public MenuOperasionalFX(SmartCinema cinema, Node pemilik,
                             Runnable pelangganDitambah) {
        this.cinema = cinema;
        this.pemilik = pemilik;
        this.pelangganDitambah = pelangganDitambah;
    }

    public MenuButton buatMenu(Runnable muatUlang, Runnable simpanDanKeluar) {
        MenuButton menu = new MenuButton("Operasional");
        menu.getStyleClass().add("operasional");
        menu.getItems().addAll(
                item("Cari genre / harga / durasi", this::bukaPencarian),
                item("Transaksi tiket", this::bukaTransaksi),
                item("Simulasi pemutaran", this::bukaSimulasi),
                item("Manajemen pelanggan", this::bukaPelanggan),
                item("Info gedung",
                        () -> tampilkan("Info Gedung", cinema.infoGedungTeks())),
                item("Log transaksi", this::bukaLog),
                new SeparatorMenuItem(),
                item("Muat ulang data", muatUlang),
                item("Simpan & keluar", simpanDanKeluar)
        );
        return menu;
    }

    private void bukaPencarian() {
        TextField genre = new TextField();
        TextField harga = new TextField();
        TextField durasi = new TextField();
        TextArea hasil = keluaran("Pilih salah satu cara pencarian.");

        Button cariGenre = aksi("Cari Genre & Harga", () -> {
            try {
                String kategori = genre.getText().strip();
                if (kategori.isEmpty()) {
                    throw new IllegalArgumentException("Masukkan genre film.");
                }

                double maksimum = angka(harga.getText(), "Harga maksimum");
                if (maksimum < 0) {
                    throw new IllegalArgumentException(
                            "Harga maksimum tidak boleh negatif.");
                }

                hasil.setText(cari(film -> film.getGenre().equalsIgnoreCase(kategori)
                        && film.hitungHargaTiket() <= maksimum));
            } catch (IllegalArgumentException e) {
                hasil.setText(e.getMessage());
            }
        });

        Button cariDurasi = aksi("Cari Durasi", () -> {
            try {
                int maksimum = bilanganPositif(durasi.getText(), "Durasi maksimum");
                hasil.setText(cari(film -> film.getDurasiMenit() <= maksimum));
            } catch (IllegalArgumentException e) {
                hasil.setText(e.getMessage());
            }
        });

        bukaDialog("Pencarian Lanjutan", new VBox(12,
                bidang("Genre", genre),
                bidang("Harga maksimum (Rp)", harga),
                cariGenre,
                bidang("Durasi maksimum (menit)", durasi),
                cariDurasi,
                hasil));
    }

    private void bukaTransaksi() {
        ComboBox<Film> film = pemilihFilm();
        if (film.getItems().isEmpty()) {
            tampilkan("Transaksi Tiket", "Tambahkan film ke katalog terlebih dahulu.");
            return;
        }

        TextField id = new TextField();
        id.setPromptText("Contoh: PLG001");

        TextField jumlah = new TextField("1");

        TextField diskon = new TextField();
        diskon.setPromptText("Kosong atau 0 untuk tanpa diskon");

        TextArea hasil = keluaran(
                "Masukkan ID pelanggan, pilih film, lalu catat pembelian.");

        Button beli = new Button("Catat Pembelian");
        beli.getStyleClass().add("primary");
        beli.setOnAction(event -> {
            try {
                Pelanggan pembeli = cinema.getPelanggan(id.getText());
                if (pembeli == null) {
                    throw new IllegalArgumentException("ID pelanggan belum terdaftar.");
                }

                int tiket = bilanganPositif(jumlah.getText(), "Jumlah tiket");
                double potongan = diskon.getText().isBlank()
                        ? 0 : angka(diskon.getText(), "Diskon");

                String struk = TransaksiPembelian.beliDanCatat(
                        pembeli, film.getValue(), tiket, potongan);
                hasil.setText(struk);

                // Satu transaksi per pembukaan form agar klik ulang tidak mencatat dua kali.
                beli.setDisable(true);
            } catch (IllegalArgumentException | IOException e) {
                hasil.setText("Transaksi gagal. " + e.getMessage());
            }
        });

        bukaDialog("Transaksi Tiket", new VBox(12,
                bidang("ID pelanggan", id),
                bidang("Film", film),
                bidang("Jumlah tiket", jumlah),
                bidang("Diskon (%)", diskon),
                beli,
                hasil));
    }

    private void bukaPelanggan() {
        TextField id = new TextField();
        TextField nama = new TextField();
        TextArea hasil = keluaran(daftarPelanggan());

        Button tambah = aksi("Tambah", () -> {
            try {
                Pelanggan pelanggan = new Pelanggan(id.getText(), nama.getText());
                cinema.tambahPelanggan(pelanggan);
                pelangganDitambah.run();

                id.clear();
                nama.clear();
                hasil.setText("Pelanggan ditambahkan.\n\n" + daftarPelanggan());
            } catch (Exception e) {
                hasil.setText(e.getMessage());
            }
        });

        Button cari = aksi("Cari ID", () -> {
            Pelanggan pelanggan = cinema.getPelanggan(id.getText());
            hasil.setText(pelanggan == null
                    ? "Pelanggan dengan ID tersebut belum terdaftar."
                    : pelanggan.getId() + " | " + pelanggan.getNama());
        });

        Button semua = aksi("Lihat Semua", () -> hasil.setText(daftarPelanggan()));

        bukaDialog("Manajemen Pelanggan", new VBox(12,
                bidang("ID pelanggan", id),
                bidang("Nama pelanggan", nama),
                new HBox(8, tambah, cari, semua),
                hasil));
    }

    private void bukaSimulasi() {
        ComboBox<Film> daftar = pemilihFilm();
        if (daftar.getItems().isEmpty()) {
            tampilkan("Simulasi Pemutaran", "Belum ada film yang bisa disimulasikan.");
            return;
        }

        TextArea hasil = keluaran("Pilih satu film atau simulasikan seluruh jadwal.");

        Button satu = aksi("Putar Film Terpilih",
                () -> hasil.setText(simulasi(daftar.getValue())));

        Button semua = aksi("Putar Semua Jadwal", () -> hasil.setText(
                daftar.getItems().stream()
                        .map(this::simulasi)
                        .collect(Collectors.joining("\n\n"))));

        bukaDialog("Simulasi Pemutaran", new VBox(12,
                bidang("Film", daftar),
                new HBox(8, satu, semua),
                hasil));
    }

    private String simulasi(Film film) {
        String proses = switch (film.getTipe()) {
            case "2D" -> "Proyektor standar menyala.";
            case "3D" -> "Kacamata 3D dibagikan dan proyektor dual-lens menyala.";
            case "IMAX" -> "Proyektor laser dan audio 12 kanal dinyalakan.";
            case "4DX" -> "Kursi bergerak dan efek khusus disinkronkan dengan adegan.";
            default -> "Pemutaran dimulai.";
        };

        String tambahan = "";
        if (film instanceof Film2D film2D) {
            tambahan = "\nSubtitle: " + film2D.getBahasaSubtitle();
        } else if (film instanceof Fasilitas fasilitas) {
            tambahan = "\nFasilitas: " + fasilitas.getDeskripsiFasilitas();
        }

        return String.format("Memutar %s (%s) di %s pukul %s selama %d menit.%n%s%s",
                film.getJudul(), film.getTipe(), film.getStudio(), film.getJamTayang(),
                film.getDurasiMenit(), proses, tambahan);
    }

    private void bukaLog() {
        try {
            String teks = cinema.bacaLogTeks();
            tampilkan("Log Transaksi", teks.isBlank() ? "Belum ada transaksi." : teks);
        } catch (IOException e) {
            tampilkan("Log Transaksi", "Gagal membuka log. " + e.getMessage());
        }
    }

    private List<Film> semuaFilm() {
        List<Film> hasil = new ArrayList<>();
        for (int i = 0; i < cinema.getJumlahFilm(); i++) {
            hasil.add(cinema.getFilm(i));
        }
        return hasil;
    }

    private String cari(Predicate<Film> kondisi) {
        String hasil = semuaFilm().stream()
                .filter(kondisi)
                .map(film -> String.format("%s | %s | %d menit | Rp%,.0f",
                        film.getJudul(), film.getGenre(),
                        film.getDurasiMenit(), film.hitungHargaTiket()))
                .collect(Collectors.joining("\n"));

        return hasil.isEmpty() ? "Tidak ada film yang cocok." : hasil;
    }

    private String daftarPelanggan() {
        List<Pelanggan> pelanggan = cinema.getDaftarPelanggan();
        return "Total pelanggan: " + pelanggan.size() + "\n\n" + pelanggan.stream()
                .map(p -> p.getId() + " | " + p.getNama())
                .collect(Collectors.joining("\n"));
    }

    private ComboBox<Film> pemilihFilm() {
        ComboBox<Film> pilihan = new ComboBox<>();
        pilihan.getItems().setAll(semuaFilm());
        pilihan.setConverter(new StringConverter<>() {
            @Override
            public String toString(Film film) {
                return film == null ? "" : film.getJudul() + " | "
                        + film.getTipe() + " | " + film.getJamTayang();
            }

            @Override
            public Film fromString(String teks) {
                throw new UnsupportedOperationException("Pilih film dari daftar.");
            }
        });
        pilihan.getSelectionModel().selectFirst();
        return pilihan;
    }

    private void tampilkan(String judul, String teks) {
        bukaDialog(judul, new VBox(keluaran(teks)));
    }

    private void bukaDialog(String judul, VBox isi) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(pemilik.getScene().getWindow());
        dialog.setTitle(judul);
        dialog.setHeaderText(judul);
        dialog.setResizable(true);
        dialog.getDialogPane().getStylesheets().addAll(
                pemilik.getScene().getStylesheets());

        isi.setPadding(new Insets(10, 6, 8, 6));
        isi.setPrefWidth(470);
        dialog.getDialogPane().setContent(isi);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private VBox bidang(String teks, Control input) {
        Label label = new Label(teks);
        label.setLabelFor(input);
        input.setMaxWidth(Double.MAX_VALUE);
        return new VBox(5, label, input);
    }

    private TextArea keluaran(String teks) {
        TextArea hasil = new TextArea(teks);
        hasil.setEditable(false);
        hasil.setWrapText(true);
        hasil.setPrefRowCount(6);
        VBox.setVgrow(hasil, Priority.ALWAYS);
        return hasil;
    }

    private MenuItem item(String teks, Runnable tindakan) {
        MenuItem item = new MenuItem(teks);
        item.setOnAction(event -> tindakan.run());
        return item;
    }

    private Button aksi(String teks, Runnable tindakan) {
        Button tombol = new Button(teks);
        tombol.getStyleClass().add("secondary");
        tombol.setOnAction(event -> tindakan.run());
        return tombol;
    }

    private static int bilanganPositif(String teks, String kolom) {
        try {
            int hasil = Integer.parseInt(teks.strip());
            if (hasil > 0) {
                return hasil;
            }
        } catch (NumberFormatException e) {
            // Pesan yang sama untuk format dan nilai yang tidak valid.
        }
        throw new IllegalArgumentException(kolom + " harus berupa bilangan bulat positif.");
    }

    private static double angka(String teks, String kolom) {
        try {
            double hasil = Double.parseDouble(teks.strip().replace(',', '.'));
            if (Double.isFinite(hasil)) {
                return hasil;
            }
        } catch (NumberFormatException e) {
            // Pesan yang sama untuk format dan nilai yang tidak valid.
        }
        throw new IllegalArgumentException(kolom + " harus berupa angka tanpa pemisah ribuan.");
    }
}