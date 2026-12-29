package com.belajar.bnirevive.entity;

public enum InactiveReason {
    TUNAI("TUNAI"),
    QRIS_BANK_LAIN("QRIS BANK LAIN"),
    KENDALA_TEKNIS("KENDALA TEKNIS"),
    KENDALA_SETTLEMENT("KENDALA SETTLEMENT"),
    BELUM_PAHAM("BELUM PAHAM"),
    USAHA_TUTUP("USAHA TUTUP"),
    BELUM_PERNAH_TRANSAKSI("BELUM PERNAH TRANSAKSI");

    private final String label;

    InactiveReason(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
