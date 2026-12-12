# Merge Sort Reference

Merge Sort uses divide-and-conquer: recursively split `[left, right]` at `mid = left + (right - left) / 2` until subarrays have size 1, then stably merge two sorted halves `[left, mid]` and `[mid + 1, right]` using temporary buffer arrays.

**Complexity & Pitfalls:** Guarantees `O(n log n)` worst, average, and best time with `O(n)` auxiliary memory for merging and `O(log n)` recursion stack. Guard `if (left >= right) return;` as the base case to avoid `StackOverflowError`.
