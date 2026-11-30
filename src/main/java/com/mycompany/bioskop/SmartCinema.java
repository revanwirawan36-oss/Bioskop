package com.mycompany.bioskop;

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
                film -> film.getJudul().toLowerCase(Locale.ROOT).contains(kataKunci));
    }

    public void cariFilm(String genre, double hargaMaks) throws FilmTidakDitemukanException {
        String kriteria = String.format("genre \"%s\" dengan harga <= Rp%,.0f", genre, hargaMaks);
        cetakHasilPencarian(kriteria, film -> film.getGenre().equalsIgnoreCase(genre.trim())
                && film.hitungHargaTiket() <= hargaMaks);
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
            try (ObjectOutputStream output =
                    new ObjectOutputStream(Files.newOutputStream(sementara))) {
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
        try (ObjectInputStream input =
                new ObjectInputStream(Files.newInputStream(FILE_DATA))) {
            Object film = input.readObject();
            Object pelanggan = input.readObject();

            if (!(film instanceof ArrayList<?> daftar)
                    || !(pelanggan instanceof HashMap<?, ?> peta)
                    || daftar.stream().anyMatch(item -> !(item instanceof Film))
                    || peta.entrySet().stream().anyMatch(item ->
                            !(item.getKey() instanceof String)
                                    || !(item.getValue() instanceof Pelanggan))) {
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
        public java.util.List<Pelanggan> getDaftarPelanggan() {
        return dataPelanggan.values().stream()
                .sorted(java.util.Comparator.comparing(Pelanggan::getId))
                .toList();
    }

    public String infoGedungTeks() {
        return namaBioskop + "\n"
                + lobi.infoTeks() + "\n"
                + loket.infoTeks() + "\n"
                + "Jumlah film: " + getJumlahFilm() + "\n"
                + "Jumlah pelanggan: " + getJumlahPelanggan();
    }

    public String bacaLogTeks() throws IOException {
        try {
            return Files.readString(FILE_LOG, Charset.defaultCharset());
        } catch (NoSuchFileException e) {
            return "";
        }
    }
}