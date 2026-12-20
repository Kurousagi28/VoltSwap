package uas.voltswap.datastructures;

import uas.voltswap.model.BatteryPack;

/**
 * P14 — Binary Search Tree (BST) buatan sendiri untuk pengindeksan unit baterai berdasarkan batteryId.
 * Menyertakan fitur pengayaan: penghapusan simpul dengan dua anak menggunakan inorder successor.
 */
public class BatteryBST {
    public static class BatteryNode {
        public BatteryPack data;
        public BatteryNode left;
        public BatteryNode right;

        public BatteryNode(BatteryPack data) {
            this.data = data;
            this.left = null;
            this.right = null;
        }
    }

    private BatteryNode root;
    private int size;

    public BatteryBST() {
        this.root = null;
        this.size = 0;
    }

    /** Memasukkan unit baterai baru (atau memperbarui data jika ID sudah ada) — O(h). */
    public void insert(BatteryPack pack) {
        if (pack == null) {
            return;
        }
        boolean[] insertedNew = new boolean[]{false};
        root = insertRec(root, pack, insertedNew);
        if (insertedNew[0]) {
            size++;
        }
    }

    private BatteryNode insertRec(BatteryNode node, BatteryPack pack, boolean[] insertedNew) {
        if (node == null) {
            insertedNew[0] = true;
            return new BatteryNode(pack);
        }
        if (pack.getBatteryId() < node.data.getBatteryId()) {
            node.left = insertRec(node.left, pack, insertedNew);
        } else if (pack.getBatteryId() > node.data.getBatteryId()) {
            node.right = insertRec(node.right, pack, insertedNew);
        } else {
            node.data = pack; // ID sama: perbarui isi simpul
        }
        return node;
    }

    /** Mencari unit baterai berdasarkan batteryId — O(log n) rata-rata, O(n) terburuk. */
    public BatteryPack search(int batteryId) {
        BatteryNode node = searchRec(root, batteryId);
        return node == null ? null : node.data;
    }

    private BatteryNode searchRec(BatteryNode node, int batteryId) {
        if (node == null) {
            return null;
        }
        if (batteryId == node.data.getBatteryId()) {
            return node;
        }
        return (batteryId < node.data.getBatteryId())
                ? searchRec(node.left, batteryId)
                : searchRec(node.right, batteryId);
    }

    /** Menemukan unit dengan ID terkecil (simpul paling kiri) — O(h). */
    public BatteryPack min() {
        BatteryNode minNode = findMinNode(root);
        return minNode == null ? null : minNode.data;
    }

    private BatteryNode findMinNode(BatteryNode node) {
        if (node == null) {
            return null;
        }
        while (node.left != null) {
            node = node.left;
        }
        return node;
    }

    /** Menemukan unit dengan ID terbesar (simpul paling kanan) — O(h). */
    public BatteryPack max() {
        if (root == null) {
            return null;
        }
        BatteryNode curr = root;
        while (curr.right != null) {
            curr = curr.right;
        }
        return curr.data;
    }

    /**
     * Fitur pengayaan: menghapus simpul berdasarkan batteryId.
     * Menangani kasus daun, 1 anak, dan 2 anak (pengganti = inorder successor).
     */
    public boolean delete(int batteryId) {
        boolean[] deleted = new boolean[]{false};
        root = deleteRec(root, batteryId, deleted);
        if (deleted[0]) {
            size--;
        }
        return deleted[0];
    }

    private BatteryNode deleteRec(BatteryNode node, int batteryId, boolean[] deleted) {
        if (node == null) {
            return null;
        }
        if (batteryId < node.data.getBatteryId()) {
            node.left = deleteRec(node.left, batteryId, deleted);
        } else if (batteryId > node.data.getBatteryId()) {
            node.right = deleteRec(node.right, batteryId, deleted);
        } else {
            deleted[0] = true;
            // Kasus 1: daun atau hanya 1 anak kanan
            if (node.left == null) {
                return node.right;
            }
            // Kasus 2: hanya 1 anak kiri
            if (node.right == null) {
                return node.left;
            }
            // Kasus 3: 2 anak — cari inorder successor (terkecil di subtree kanan)
            BatteryNode successor = findMinNode(node.right);
            node.data = successor.data;
            boolean[] dummy = new boolean[]{false};
            node.right = deleteRec(node.right, successor.data.getBatteryId(), dummy);
        }
        return node;
    }

    /** Traversal Inorder (terurut naik berdasarkan batteryId) — O(n). */
    public void inorder() {
        if (isEmpty()) {
            System.out.println("  (BST baterai kosong)");
            return;
        }
        inorderRec(root);
    }

    private void inorderRec(BatteryNode node) {
        if (node == null) {
            return;
        }
        inorderRec(node.left);
        System.out.println("  - " + node.data);
        inorderRec(node.right);
    }

    /** Traversal Preorder (Root -> Left -> Right) — O(n). */
    public void preorder() {
        if (isEmpty()) {
            System.out.println("  (BST baterai kosong)");
            return;
        }
        preorderRec(root);
    }

    private void preorderRec(BatteryNode node) {
        if (node == null) {
            return;
        }
        System.out.println("  - " + node.data);
        preorderRec(node.left);
        preorderRec(node.right);
    }

    /** Traversal Postorder (Left -> Right -> Root) — O(n). */
    public void postorder() {
        if (isEmpty()) {
            System.out.println("  (BST baterai kosong)");
            return;
        }
        postorderRec(root);
    }

    private void postorderRec(BatteryNode node) {
        if (node == null) {
            return;
        }
        postorderRec(node.left);
        postorderRec(node.right);
        System.out.println("  - " + node.data);
    }

    /** Mengembalikan seluruh baterai dalam urutan Inorder ke array — O(n). */
    public BatteryPack[] toInorderArray() {
        BatteryPack[] result = new BatteryPack[size];
        int[] index = new int[]{0};
        fillInorderArray(root, result, index);
        return result;
    }

    private void fillInorderArray(BatteryNode node, BatteryPack[] result, int[] index) {
        if (node == null) {
            return;
        }
        fillInorderArray(node.left, result, index);
        result[index[0]++] = node.data;
        fillInorderArray(node.right, result, index);
    }

    /** Mengembalikan unit baterai dengan kesehatan SoH terendah melalui penelusuran seluruh pohon — O(n). */
    public BatteryPack findLowestSoH() {
        BatteryPack[] best = new BatteryPack[]{null};
        findLowestSoHRec(root, best);
        return best[0];
    }

    private void findLowestSoHRec(BatteryNode node, BatteryPack[] best) {
        if (node == null) {
            return;
        }
        if (best[0] == null || node.data.getSohPercent() < best[0].getSohPercent()) {
            best[0] = node.data;
        }
        findLowestSoHRec(node.left, best);
        findLowestSoHRec(node.right, best);
    }

    public int height() {
        return heightRec(root);
    }

    private int heightRec(BatteryNode node) {
        if (node == null) {
            return 0;
        }
        int lh = heightRec(node.left);
        int rh = heightRec(node.right);
        return 1 + Math.max(lh, rh);
    }

    public BatteryNode getRoot() {
        return root;
    }

    public boolean isEmpty() {
        return root == null;
    }

    public int size() {
        return size;
    }
}
