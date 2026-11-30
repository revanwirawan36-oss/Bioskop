package com.mycompany.bioskop.model;

public class LoketTiket {
    private int jumlahLoket;

    public LoketTiket(int jumlahLoket) {
        this.jumlahLoket = jumlahLoket;
    }

    public void bukaLoket() {
        System.out.println("-> [Loket Tiket] dibuka. Loket aktif: " + jumlahLoket + ".");
    }

    public String infoTeks() {
        return "Loket aktif: " + jumlahLoket;
    }
}
