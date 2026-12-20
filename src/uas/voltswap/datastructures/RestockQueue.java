package uas.voltswap.datastructures;

import uas.voltswap.model.RestockRequest;

/**
 * P13 — Bounded Queue (FIFO) buatan sendiri berbasis circular array
 * untuk antrean permintaan isi ulang (restock) stasiun SPBKLU.
 */
public class RestockQueue {
    public static final int DEFAULT_CAPACITY = 20;

    private final RestockRequest[] data;
    private int front;
    private int rear;
    private int size;

    public RestockQueue() {
        this(DEFAULT_CAPACITY);
    }

    public RestockQueue(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Kapasitas queue minimal 1");
        }
        this.data = new RestockRequest[capacity];
        this.front = 0;
        this.rear = -1;
        this.size = 0;
    }

    /** Memasukkan permintaan restock ke belakang antrean — O(1). */
    public boolean enqueue(RestockRequest request) {
        if (request == null || isFull()) {
            return false;
        }
        rear = (rear + 1) % data.length;
        data[rear] = request;
        size++;
        return true;
    }

    /** Mengeluarkan permintaan paling depan (FIFO) — O(1). */
    public RestockRequest dequeue() {
        if (isEmpty()) {
            return null;
        }
        RestockRequest removed = data[front];
        data[front] = null;
        front = (front + 1) % data.length;
        size--;
        if (size == 0) {
            front = 0;
            rear = -1;
        }
        return removed;
    }

    /** Helper rollback Undo: mengembalikan permintaan ke posisi paling depan — O(1). */
    public boolean prependFront(RestockRequest request) {
        if (request == null || isFull()) {
            return false;
        }
        if (isEmpty()) {
            return enqueue(request);
        }
        front = (front - 1 + data.length) % data.length;
        data[front] = request;
        size++;
        return true;
    }

    /** Helper rollback Undo: menghapus permintaan tertentu dari antrean — O(n). */
    public RestockRequest removeByRequestId(String requestId) {
        if (isEmpty() || requestId == null) {
            return null;
        }
        RestockRequest removed = null;
        RestockRequest[] kept = new RestockRequest[size];
        int keptCount = 0;
        for (int i = 0; i < size; i++) {
            int idx = (front + i) % data.length;
            RestockRequest item = data[idx];
            if (removed == null && item.getRequestId().equalsIgnoreCase(requestId.trim())) {
                removed = item;
            } else {
                kept[keptCount++] = item;
            }
        }
        if (removed != null) {
            clear();
            for (int i = 0; i < keptCount; i++) {
                enqueue(kept[i]);
            }
        }
        return removed;
    }

    /** Melihat permintaan paling depan tanpa mengeluarkan — O(1). */
    public RestockRequest peek() {
        return isEmpty() ? null : data[front];
    }

    /** Mengecek apakah stasiun sudah memiliki tiket restock aktif di antrean — O(n). */
    public boolean containsStation(String stationId) {
        if (isEmpty() || stationId == null) {
            return false;
        }
        for (int i = 0; i < size; i++) {
            int idx = (front + i) % data.length;
            if (data[idx].getStationId().equalsIgnoreCase(stationId.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public boolean isFull() {
        return size == data.length;
    }

    public int size() {
        return size;
    }

    public int getCapacity() {
        return data.length;
    }

    /** Mengosongkan antrean — O(n). */
    public void clear() {
        for (int i = 0; i < data.length; i++) {
            data[i] = null;
        }
        front = 0;
        rear = -1;
        size = 0;
    }

    /** Mencetak seluruh isi antrean dari depan ke belakang — O(n). */
    public void print() {
        if (isEmpty()) {
            System.out.println("  (Antrean restock kosong)");
            return;
        }
        for (int i = 0; i < size; i++) {
            int idx = (front + i) % data.length;
            String marker = (i == 0) ? " <-- DEPAN" : "";
            System.out.printf("  %d. %s%s%n", i + 1, data[idx], marker);
        }
    }

    public RestockRequest[] toArray() {
        RestockRequest[] result = new RestockRequest[size];
        for (int i = 0; i < size; i++) {
            result[i] = data[(front + i) % data.length];
        }
        return result;
    }
}
