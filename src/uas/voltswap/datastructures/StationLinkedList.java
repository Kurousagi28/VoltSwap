package uas.voltswap.datastructures;

import uas.voltswap.model.SwapStation;

/**
 * P10 — Singly Linked List Non-Circular buatan sendiri untuk data master stasiun SPBKLU.
 * Menggunakan pointer head dan tail agar insertFirst maupun insertLast berjalan O(1).
 */
public class StationLinkedList {
    public static class StationNode {
        public SwapStation data;
        public StationNode next;

        public StationNode(SwapStation data) {
            this.data = data;
            this.next = null;
        }
    }

    private StationNode head;
    private StationNode tail;
    private int size;

    public StationLinkedList() {
        this.head = null;
        this.tail = null;
        this.size = 0;
    }

    /** Menambahkan stasiun di awal daftar — O(1). */
    public void insertFirst(SwapStation station) {
        if (station == null) {
            return;
        }
        StationNode newNode = new StationNode(station);
        if (isEmpty()) {
            head = newNode;
            tail = newNode;
        } else {
            newNode.next = head;
            head = newNode;
        }
        size++;
    }

    /** Menambahkan stasiun di akhir daftar — O(1) karena menyimpan pointer tail. */
    public void insertLast(SwapStation station) {
        if (station == null) {
            return;
        }
        StationNode newNode = new StationNode(station);
        if (isEmpty()) {
            head = newNode;
            tail = newNode;
        } else {
            tail.next = newNode;
            tail = newNode;
        }
        size++;
    }

    /** Menambahkan stasiun di posisi indeks tertentu (0..size) untuk mendukung Undo presisi — O(n). */
    public void insertAt(int index, SwapStation station) {
        if (station == null) {
            return;
        }
        if (index <= 0 || isEmpty()) {
            insertFirst(station);
            return;
        }
        if (index >= size) {
            insertLast(station);
            return;
        }
        StationNode prev = head;
        for (int i = 0; i < index - 1; i++) {
            prev = prev.next;
        }
        StationNode newNode = new StationNode(station);
        newNode.next = prev.next;
        prev.next = newNode;
        size++;
    }

    /** Mengembalikan indeks posisi (0-based) stasiun berdasarkan stationId, atau -1 jika tidak ada — O(n). */
    public int indexOf(String stationId) {
        if (stationId == null) {
            return -1;
        }
        StationNode current = head;
        int idx = 0;
        while (current != null) {
            if (current.data.getStationId().equalsIgnoreCase(stationId.trim())) {
                return idx;
            }
            current = current.next;
            idx++;
        }
        return -1;
    }

    /** Menghapus stasiun berdasarkan stationId — O(n). Mengembalikan data terhapus atau null. */
    public SwapStation deleteById(String stationId) {
        if (isEmpty() || stationId == null) {
            return null;
        }
        StationNode current = head;
        StationNode previous = null;

        while (current != null) {
            if (current.data.getStationId().equalsIgnoreCase(stationId.trim())) {
                if (previous == null) {
                    head = current.next;
                    if (head == null) {
                        tail = null;
                    }
                } else {
                    previous.next = current.next;
                    if (current == tail) {
                        tail = previous;
                    }
                }
                size--;
                return current.data;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    /** Mencari satu stasiun berdasarkan stationId — O(n). */
    public SwapStation searchById(String stationId) {
        if (stationId == null) {
            return null;
        }
        StationNode current = head;
        while (current != null) {
            if (current.data.getStationId().equalsIgnoreCase(stationId.trim())) {
                return current.data;
            }
            current = current.next;
        }
        return null;
    }

    /** Mencari stasiun berdasarkan potongan nama atau ID — O(n). */
    public StationLinkedList searchByKeyword(String keyword) {
        StationLinkedList matches = new StationLinkedList();
        if (keyword == null || keyword.trim().isEmpty()) {
            return matches;
        }
        String key = keyword.trim().toLowerCase();
        StationNode current = head;
        while (current != null) {
            String id = current.data.getStationId().toLowerCase();
            String name = current.data.getName().toLowerCase();
            if (id.contains(key) || name.contains(key)) {
                matches.insertLast(current.data);
            }
            current = current.next;
        }
        return matches;
    }

    /** Menampilkan seluruh stasiun SPBKLU ke konsol — O(n). */
    public void displayAll() {
        if (isEmpty()) {
            System.out.println("  (Daftar stasiun kosong)");
            return;
        }
        StationNode current = head;
        int no = 1;
        while (current != null) {
            System.out.printf("  %2d. %s%n", no++, current.data);
            current = current.next;
        }
    }

    public boolean isEmpty() {
        return head == null;
    }

    public int size() {
        return size;
    }

    public StationNode getHead() {
        return head;
    }

    /** Menyalin isi linked list ke array agar mudah ditampilkan tabel GUI atau diekspor ke CSV. */
    public SwapStation[] toArray() {
        SwapStation[] result = new SwapStation[size];
        StationNode current = head;
        int idx = 0;
        while (current != null) {
            result[idx++] = current.data;
            current = current.next;
        }
        return result;
    }
}
