# Binary Search Invariants

Binary Search requires a sorted array and maintains a shrinking closed search interval `[left, right]`. Compute `mid = left + (right - left) / 2` to prevent signed 32-bit overflow.

**Complexity & Edge Cases:** Runs in `O(log n)` time and `O(1)` iterative space. Always loop while `left <= right` (so a single remaining candidate `left == right` is checked) and advance `left = mid + 1` or `right = mid - 1` so the interval strictly shrinks.
