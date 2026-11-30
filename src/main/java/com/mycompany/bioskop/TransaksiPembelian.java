package com.mycompany.bioskop;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TransaksiPembelian {
    private static final DateTimeFormatter FORMAT_WAKTU =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void prosesBeli(Pelanggan pelanggan, Film film, int jumlah,
                                  double diskonPersen) {
        try {
            System.out.println(beliDanCatat(pelanggan, film, jumlah, diskonPersen));
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Gagal mencatat transaksi: " + e.getMessage());
        }
    }

    public static String beliDanCatat(Pelanggan pelanggan, Film film, int jumlah,
                                     double diskonPersen) throws IOException {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah tiket harus lebih dari 0.");
        }

        if (!Double.isFinite(diskonPersen)
                || (diskonPersen != 0 && (diskonPersen < 1 || diskonPersen > 50))) {
            throw new IllegalArgumentException("Diskon harus kosong, 0, atau antara 1 dan 50%.");
        }

        double harga = film.hitungHargaTiket();
        double subtotal = harga * jumlah;
        double total = subtotal - subtotal * diskonPersen / 100;
        if (!Double.isFinite(total)) {
            throw new IllegalArgumentException("Total pembayaran di luar batas.");
        }

        String waktu = LocalDateTime.now().format(FORMAT_WAKTU);
        try (FileWriter penulis = new FileWriter("log_transaksi.txt", true)) {
            penulis.write(String.format(
                    "[%s] Pembeli: %s (%s) | Film: %s | Jumlah: %d | Total: Rp%,.0f%n",
                    waktu, pelanggan.getNama(), pelanggan.getId(),
                    film.getJudul(), jumlah, total));
        }

        String fasilitas = film instanceof Fasilitas f
                ? "\nFasilitas: " + f.getDeskripsiFasilitas()
                : "";

        return String.format("""
                STRUK PEMBELIAN
                Pembeli: %s (%s)
                Film: %s (%s)
                Studio: %s | Jam tayang: %s%s
                Harga per tiket: Rp%,.0f
                Jumlah tiket: %d
                Diskon: %s%%
                Total bayar: Rp%,.0f

                Transaksi tercatat di log_transaksi.txt.
                """, pelanggan.getNama(), pelanggan.getId(), film.getJudul(),
                film.getTipe(), film.getStudio(), film.getJamTayang(), fasilitas,
                harga, jumlah, Double.toString(diskonPersen), total);
    }
}