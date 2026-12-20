package uas.voltswap.datastructures;

/**
 * Fitur pengayaan: Priority Queue (Binary Min-Heap) buatan sendiri tanpa java.util.PriorityQueue.
 * Digunakan di dalam algoritma Dijkstra untuk selalu mengambil simpul berjarak sementara terkecil.
 */
public class MinHeapPriorityQueue {
    public static class HeapEntry {
        public final int vertexId;
        public final int distance;

        public HeapEntry(int vertexId, int distance) {
            this.vertexId = vertexId;
            this.distance = distance;
        }
    }

    private HeapEntry[] heap;
    private int size;

    public MinHeapPriorityQueue(int initialCapacity) {
        this.heap = new HeapEntry[Math.max(4, initialCapacity)];
        this.size = 0;
    }

    /** Memasukkan pasangan (vertexId, distance) ke heap — O(log n). */
    public void insert(int vertexId, int distance) {
        if (size == heap.length) {
            grow();
        }
        heap[size] = new HeapEntry(vertexId, distance);
        siftUp(size);
        size++;
    }

    /** Mengambil elemen dengan distance terkecil — O(log n). */
    public HeapEntry extractMin() {
        if (isEmpty()) {
            return null;
        }
        HeapEntry min = heap[0];
        size--;
        heap[0] = heap[size];
        heap[size] = null;
        if (size > 0) {
            siftDown(0);
        }
        return min;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    private void siftUp(int idx) {
        while (idx > 0) {
            int parent = (idx - 1) / 2;
            if (heap[idx].distance < heap[parent].distance) {
                swap(idx, parent);
                idx = parent;
            } else {
                break;
            }
        }
    }

    private void siftDown(int idx) {
        while (true) {
            int left = 2 * idx + 1;
            int right = 2 * idx + 2;
            int smallest = idx;

            if (left < size && heap[left].distance < heap[smallest].distance) {
                smallest = left;
            }
            if (right < size && heap[right].distance < heap[smallest].distance) {
                smallest = right;
            }
            if (smallest != idx) {
                swap(idx, smallest);
                idx = smallest;
            } else {
                break;
            }
        }
    }

    private void swap(int i, int j) {
        HeapEntry tmp = heap[i];
        heap[i] = heap[j];
        heap[j] = tmp;
    }

    private void grow() {
        HeapEntry[] bigger = new HeapEntry[heap.length * 2];
        System.arraycopy(heap, 0, bigger, 0, heap.length);
        heap = bigger;
    }
}
