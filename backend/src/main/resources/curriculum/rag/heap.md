# Binary Heap (Min-Heap / Max-Heap)

A Binary Heap is a complete binary tree packed inside an array (`parent = (i - 1) / 2`, `left = 2*i + 1`, `right = 2*i + 2`). In a Min-Heap, every parent key is `<=` both children.

**Complexity & Operations:** `peek` takes `O(1)` time; insertion (sift-up) and extract-min/max (swap root with last element, then sift-down) take `O(log n)` time using `O(n)` storage. Building a heap bottom-up via Floyd's algorithm runs in `O(n)`.
