package uas.voltswap.datastructures;

import uas.voltswap.model.Technician;

/**
 * P11 — Circular Linked List buatan sendiri untuk rotasi giliran teknisi (battery runner).
 * Simpul terakhir (tail) selalu menunjuk kembali ke simpul pertama (head).
 */
public class TechnicianCircularList {
    public static class TechNode {
        public Technician data;
        public TechNode next;

        public TechNode(Technician data) {
            this.data = data;
            this.next = null;
        }
    }

    private TechNode head;
    private TechNode tail;
    private TechNode currentTurn;
    private int size;

    public TechnicianCircularList() {
        this.head = null;
        this.tail = null;
        this.currentTurn = null;
        this.size = 0;
    }

    /** Menambahkan teknisi ke lingkaran rotasi — O(1). */
    public void insert(Technician tech) {
        if (tech == null) {
            return;
        }
        TechNode newNode = new TechNode(tech);
        if (isEmpty()) {
            head = newNode;
            tail = newNode;
            newNode.next = head; // menunjuk ke diri sendiri (circular)
            currentTurn = head;
        } else {
            tail.next = newNode;
            newNode.next = head;
            tail = newNode;
        }
        size++;
    }

    /** Menghapus teknisi berdasarkan techId sambil menjaga tautan melingkar — O(n). */
    public Technician deleteById(String techId) {
        if (isEmpty() || techId == null) {
            return null;
        }
        TechNode curr = head;
        TechNode prev = tail;

        for (int i = 0; i < size; i++) {
            if (curr.data.getTechId().equalsIgnoreCase(techId.trim())) {
                Technician removed = curr.data;
                if (size == 1) {
                    head = null;
                    tail = null;
                    currentTurn = null;
                } else {
                    prev.next = curr.next;
                    if (curr == head) {
                        head = curr.next;
                    }
                    if (curr == tail) {
                        tail = prev;
                    }
                    if (curr == currentTurn) {
                        currentTurn = curr.next;
                    }
                }
                size--;
                return removed;
            }
            prev = curr;
            curr = curr.next;
        }
        return null;
    }

    /**
     * Mengambil teknisi pada giliran aktif saat ini, lalu memutar pointer ke teknisi berikutnya — O(1).
     */
    public Technician rotateNext() {
        if (isEmpty()) {
            return null;
        }
        Technician assigned = currentTurn.data;
        currentTurn = currentTurn.next;
        return assigned;
    }

    /** Melihat teknisi yang akan mendapat giliran berikutnya tanpa memutar pointer — O(1). */
    public Technician peekCurrent() {
        return isEmpty() ? null : currentTurn.data;
    }

    /** Memulihkan pointer giliran ke teknisi tertentu (digunakan oleh Undo Stack) — O(n). */
    public boolean setCurrentById(String techId) {
        if (isEmpty() || techId == null) {
            return false;
        }
        TechNode curr = head;
        for (int i = 0; i < size; i++) {
            if (curr.data.getTechId().equalsIgnoreCase(techId.trim())) {
                currentTurn = curr;
                return true;
            }
            curr = curr.next;
        }
        return false;
    }

    public Technician searchById(String techId) {
        if (isEmpty() || techId == null) {
            return null;
        }
        TechNode curr = head;
        for (int i = 0; i < size; i++) {
            if (curr.data.getTechId().equalsIgnoreCase(techId.trim())) {
                return curr.data;
            }
            curr = curr.next;
        }
        return null;
    }

    /** Menampilkan seluruh daftar rotasi beserta penanda giliran aktif — O(n). */
    public void displayRotation() {
        if (isEmpty()) {
            System.out.println("  (Daftar rotasi teknisi kosong)");
            return;
        }
        TechNode curr = head;
        for (int i = 0; i < size; i++) {
            String marker = (curr == currentTurn) ? "  <-- GILIRAN BERIKUTNYA" : "";
            System.out.printf("  %d. %s%s%n", i + 1, curr.data, marker);
            curr = curr.next;
        }
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public Technician[] toArray() {
        Technician[] result = new Technician[size];
        if (isEmpty()) {
            return result;
        }
        TechNode curr = head;
        for (int i = 0; i < size; i++) {
            result[i] = curr.data;
            curr = curr.next;
        }
        return result;
    }
}
