package com.chuong.dragonaistudy.model;

public class VaultItem {
    private final Card card;
    private int count;

    public VaultItem(Card card, int count) {
        this.card = card;
        this.count = count;
    }

    public Card getCard() { return card; }
    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }
    public void increment() { this.count++; }
}
