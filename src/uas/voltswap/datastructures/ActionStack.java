package uas.voltswap.datastructures;

import uas.voltswap.model.ActionLog;

/**
 * P12 — Bounded Stack (LIFO) buatan sendiri berbasis array untuk fitur Undo & riwayat aksi.
 */
public class ActionStack {
    public static final int DEFAULT_CAPACITY = 50;

    private final ActionLog[] elements;
    private int top;

    public ActionStack() {
        this(DEFAULT_CAPACITY);
    }

    public ActionStack(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Kapasitas stack minimal 1");
        }
        this.elements = new ActionLog[capacity];
        this.top = -1;
    }

    /** Menambahkan snapshot aksi ke puncak stack — O(1). Mengembalikan false jika penuh. */
    public boolean push(ActionLog log) {
        if (log == null || isFull()) {
            return false;
        }
        elements[++top] = log;
        return true;
    }

    /** Mengambil dan menghapus aksi paling atas untuk di-undo — O(1). Mengembalikan null jika kosong. */
    public ActionLog pop() {
        if (isEmpty()) {
            return null;
        }
        ActionLog popped = elements[top];
        elements[top--] = null;
        return popped;
    }

    /** Melihat aksi paling atas tanpa menghapusnya — O(1). */
    public ActionLog peek() {
        if (isEmpty()) {
            return null;
        }
        return elements[top];
    }

    public boolean isEmpty() {
        return top == -1;
    }

    public boolean isFull() {
        return top == elements.length - 1;
    }

    public int size() {
        return top + 1;
    }

    public int getCapacity() {
        return elements.length;
    }

    /** Mengosongkan seluruh riwayat stack — O(n). */
    public void clear() {
        for (int i = 0; i <= top; i++) {
            elements[i] = null;
        }
        top = -1;
    }

    /** Menampilkan riwayat aksi dari yang terbaru (TOP) ke terlama — O(n). */
    public void displayHistory() {
        if (isEmpty()) {
            System.out.println("  (Riwayat aksi kosong)");
            return;
        }
        for (int i = top; i >= 0; i--) {
            String marker = (i == top) ? " [TOP]" : "";
            System.out.printf("  %s%s%n", elements[i], marker);
        }
    }

    /** Mengembalikan salinan riwayat dari terbaru (indeks 0) ke terlama. */
    public ActionLog[] toArray() {
        int count = size();
        ActionLog[] result = new ActionLog[count];
        for (int i = 0; i < count; i++) {
            result[i] = elements[top - i];
        }
        return result;
    }
}
