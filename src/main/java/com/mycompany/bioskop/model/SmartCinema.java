package com.mycompany.bioskop.model;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.Charset;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

public class SmartCinema {
    private static final Path FILE_DATA = Path.of("data_bioskop.dat").toAbsolutePath();
    private static final Path FILE_LOG = Path.of("log_transaksi.txt");

    private final String namaBioskop;
    private final Lobi lobi = new Lobi("Lobi Utama", 40);
    private final LoketTiket loket = new LoketTiket(4);

    private ArrayList<Film> daftarFilm = new ArrayList<>();
    private HashMap<String, Pelanggan> dataPelanggan = new HashMap<>();

    public SmartCinema(String namaBioskop) {
        this.namaBioskop = namaBioskop;
    }

    public void bukaBioskop() {
        System.out.println("\n*** Menginisialisasi sistem " + namaBioskop + " ***");
        lobi.bukaLobi();
        loket.bukaLoket();
    }

    public void infoGedung() {
        System.out.println("\n--- Info Gedung " + namaBioskop + " ---");
        lobi.bukaLobi();
        loket.bukaLoket();
        System.out.println("Total film     : " + getJumlahFilm());
        System.out.println("Total pelanggan: " + getJumlahPelanggan());
    }

    public void tambahFilm(Film film) {
        daftarFilm.add(film);
        System.out.printf("Sukses! Film \"%s\" ditambahkan. (Total film: %d)%n",
                film.getJudul(), getJumlahFilm());
    }

    public void lihatSemuaFilm() {
        if (daftarFilm.isEmpty()) {
            System.out.println("Belum ada film yang tersimpan.");
            return;
        }
        cetakHeader();
        for (int i = 0; i < daftarFilm.size(); i++) {
            System.out.printf("%-3d", i + 1);
            daftarFilm.get(i).tampilkanInfo();
        }
        System.out.println("Total film dibuat (counter static): " + Film.getTotalFilmDibuat());
    }

    private void cetakHeader() {
        System.out.printf("%-3s%-22s | %-12s | %-7s | %-10s | %-5s | %-12s | %-4s | %s%n",
                "No", "Judul", "Genre", "Durasi", "Studio", "Jam", "Harga Tiket", "Tipe", "Info Khusus");
        System.out.println("-".repeat(128));
    }

    public void cariFilm(String judul) throws FilmTidakDitemukanException {
        String kataKunci = judul.trim().toLowerCase(Locale.ROOT);
        cetakHasilPencarian("judul \"" + judul + "\"",
                film -> judulCocok(film, kataKunci));
    }

    public void cariFilm(String genre, double hargaMaks) throws FilmTidakDitemukanException {
        String kriteria = String.format("genre \"%s\" dengan harga <= Rp%,.0f", genre, hargaMaks);
        cetakHasilPencarian(kriteria, film -> genreDanHargaCocok(film, genre, hargaMaks));
    }

    public void cariFilm(int durasiMaks) throws FilmTidakDitemukanException {
        cetakHasilPencarian("durasi <= " + durasiMaks + " menit",
                film -> film.getDurasiMenit() <= durasiMaks);
    }

    private void cetakHasilPencarian(String kriteria, Predicate<Film> cocok)
            throws FilmTidakDitemukanException {
        System.out.println("\nHasil pencarian " + kriteria + ":");
        cetakHeader();
        int jumlah = 0;
        for (int i = 0; i < daftarFilm.size(); i++) {
            Film film = daftarFilm.get(i);
            if (cocok.test(film)) {
                System.out.printf("%-3d", i + 1);
                film.tampilkanInfo();
                jumlah++;
            }
        }
        if (jumlah == 0) {
            throw new FilmTidakDitemukanException("Tidak ada film dengan " + kriteria + ".");
        }
        System.out.println("Ditemukan " + jumlah + " film.");
    }

    public void tambahPelanggan(Pelanggan pelanggan) throws Exception {
        Pelanggan lama = dataPelanggan.putIfAbsent(pelanggan.getId(), pelanggan);
        if (lama != null) {
            throw new Exception("ID " + pelanggan.getId()
                    + " sudah terdaftar atas nama " + lama.getNama() + ".");
        }
    }

    public void cariPelanggan(String id) {
        Pelanggan pelanggan = getPelanggan(id);
        if (pelanggan == null) {
            System.out.println("Pelanggan dengan ID tersebut tidak terdaftar.");
            return;
        }
        System.out.println("Ditemukan! Nama: " + pelanggan.getNama());
    }

    public void lihatSemuaPelanggan() {
        System.out.println("Total Pelanggan Terdaftar: " + getJumlahPelanggan());
        for (Pelanggan pelanggan : dataPelanggan.values()) {
            System.out.println("- ID: " + pelanggan.getId() + " | Nama: " + pelanggan.getNama());
        }
    }

    public void bacaLogTransaksi() {
        System.out.println("\n--- Riwayat Log Transaksi ---");
        try {
            String teks = bacaLogTeks();
            System.out.print(teks.isBlank() ? "Belum ada log transaksi.\n" : teks);
        } catch (IOException e) {
            System.out.println("Gagal membuka file log: " + e.getMessage());
        }
    }

    public void simpanData() throws IOException {
        Path sementara = Files.createTempFile(FILE_DATA.getParent(), "data-bioskop-", ".tmp");
        try {
            try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(sementara))) {
                output.writeObject(daftarFilm);
                output.writeObject(dataPelanggan);
            }
            try {
                Files.move(sementara, FILE_DATA, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(sementara, FILE_DATA, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(sementara);
        }
    }

    @SuppressWarnings("unchecked")
    public boolean muatData() throws IOException {
        try (ObjectInputStream input = new DataCinemaInputStream(Files.newInputStream(FILE_DATA))) {
            Object film = input.readObject();
            Object pelanggan = input.readObject();

            if (!(film instanceof ArrayList<?> daftar) || !(pelanggan instanceof HashMap<?, ?> peta)
                    || daftar.stream().anyMatch(item -> !(item instanceof Film))
                    || peta.entrySet().stream().anyMatch(item ->
                            !(item.getKey() instanceof String) || !(item.getValue() instanceof Pelanggan))) {
                throw new IOException("Format data_bioskop.dat tidak valid.");
            }

            daftarFilm = (ArrayList<Film>) daftar;
            dataPelanggan = (HashMap<String, Pelanggan>) peta;
            Film.setTotalFilmDibuat(daftarFilm.size());
            return true;
        } catch (NoSuchFileException e) {
            return false;
        } catch (ClassNotFoundException e) {
            throw new IOException("Class untuk membaca data tidak ditemukan.", e);
        }
    }

    public void simpanDataKeFile() {
        try {
            simpanData();
            System.out.println("Data berhasil disimpan ke data_bioskop.dat.");
        } catch (IOException e) {
            System.out.println("Gagal menyimpan data: " + e.getMessage());
        }
    }

    public void muatDataDariFile() {
        try {
            System.out.println(muatData()
                    ? "Data berhasil dimuat dari data_bioskop.dat."
                    : "Belum ada file data_bioskop.dat.");
        } catch (IOException e) {
            System.out.println("Gagal memuat data: " + e.getMessage());
        }
    }

    public Pelanggan getPelanggan(String id) {
        return dataPelanggan.get(id.trim().toUpperCase());
    }

    public Film getFilm(int index) {
        return daftarFilm.get(index);
    }

    public int getJumlahFilm() {
        return daftarFilm.size();
    }

    public int getJumlahPelanggan() {
        return dataPelanggan.size();
    }

    public String bacaLogTeks() throws IOException {
        try {
            return Files.readString(FILE_LOG, Charset.defaultCharset());
        } catch (NoSuchFileException e) {
            return "";
        }
    }

    public java.util.List<Pelanggan> getDaftarPelanggan() {
        return dataPelanggan.values().stream()
                .sorted(java.util.Comparator.comparing(Pelanggan::getId))
                .toList();
    }

    public String infoGedungTeks() {
        return namaBioskop + "\n" + lobi.infoTeks() + "\n" + loket.infoTeks()
                + "\nJumlah film: " + getJumlahFilm()
                + "\nJumlah pelanggan: " + getJumlahPelanggan();
    }

    public List<Film> getDaftarFilm() {
        return List.copyOf(daftarFilm);
    }

    public List<Film> filterJudul(String judul) {
        String kata = judul.strip().toLowerCase(Locale.ROOT);
        return daftarFilm.stream().filter(film -> judulCocok(film, kata)).toList();
    }

    public List<Film> filterGenreDanHarga(String genre, double maksimum) {
        if (genre.isBlank()) {
            throw new IllegalArgumentException("Masukkan genre film.");
        }
        if (!Double.isFinite(maksimum) || maksimum < 0) {
            throw new IllegalArgumentException("Harga maksimum harus berupa angka nonnegatif.");
        }
        return daftarFilm.stream().filter(film -> genreDanHargaCocok(film, genre, maksimum))
                .toList();
    }

    public List<Film> filterDurasi(int maksimum) {
        if (maksimum <= 0) {
            throw new IllegalArgumentException("Durasi maksimum harus lebih dari nol.");
        }
        return daftarFilm.stream().filter(film -> film.getDurasiMenit() <= maksimum).toList();
    }

    private boolean judulCocok(Film film, String kataKunci) {
        return film.getJudul().toLowerCase(Locale.ROOT).contains(kataKunci);
    }

    private boolean genreDanHargaCocok(Film film, String genre, double hargaMaks) {
        return film.getGenre().equalsIgnoreCase(genre.trim())
                && film.hitungHargaTiket() <= hargaMaks;
    }

    public Film simpanFilm(Film filmLama, String tipe, String judul, String genre,
                          String durasiInput, String hargaInput, String studio, String jam,
                          String tambahan) throws Exception {
        int indeks = daftarFilm.indexOf(filmLama);
        if (filmLama != null && indeks < 0) {
            throw new IllegalArgumentException("Film yang akan diubah sudah tidak ada.");
        }

        int durasi = bacaBulat(durasiInput, "Durasi");
        double harga = bacaDesimal(hargaInput, "Harga dasar");
        Film film = switch (tipe) {
            case "2D" -> new Film2D(judul, genre, durasi, harga, studio, jam, tambahan);
            case "3D" -> new Film3D(judul, genre, durasi, harga, studio, jam,
                    bacaDesimal(tambahan, "Biaya kacamata"));
            case "IMAX" -> new FilmIMAX(judul, genre, durasi, harga, studio, jam,
                    bacaDesimal(tambahan, "Ukuran layar"));
            case "4DX" -> new Film4DX(judul, genre, durasi, harga, studio, jam,
                    bacaBulat(tambahan, "Jumlah efek"));
            default -> throw new IllegalArgumentException("Pilih format film yang valid.");
        };

        if (filmLama == null) {
            tambahFilm(film);
        } else {
            daftarFilm.set(indeks, film);
        }
        return film;
    }

    public void isiDataContoh() throws Exception {
        tambahFilm(new Film2D("Laskar Pelangi 2", "Drama", 110, 45000, "Studio 1", "13:00", "Indonesia"));
        tambahFilm(new Film2D("Pengabdi Setan 3", "Horor", 105, 45000, "Studio 2", "19:30", "Inggris"));
        tambahFilm(new Film3D("Avatar: Samudra", "Fiksi Ilmiah", 160, 50000, "Studio 3", "16:00", 10000));
        tambahFilm(new FilmIMAX("Dune: Kiamat", "Aksi", 150, 60000, "IMAX", "20:00", 26.5));
        tambahFilm(new Film4DX("Fast Racer X", "Aksi", 125, 55000, "Studio 4DX", "21:15", 6));

        tambahPelanggan(new Pelanggan("PLG001", "Budi Santoso"));
        tambahPelanggan(new Pelanggan("PLG002", "Siti Aminah"));
        tambahPelanggan(new Pelanggan("PLG003", "Rina Wijaya"));
    }

    private static int bacaBulat(String teks, String nama) {
        try {
            return Integer.parseInt(teks.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(nama + " harus berupa bilangan bulat.", e);
        }
    }

    private static double bacaDesimal(String teks, String nama) {
        double nilai;
        try {
            nilai = Double.parseDouble(teks.strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(nama + " harus berupa angka.", e);
        }
        if (!Double.isFinite(nilai)) {
            throw new IllegalArgumentException(nama + " harus berupa angka yang terbatas.");
        }
        return nilai;
    }
}
