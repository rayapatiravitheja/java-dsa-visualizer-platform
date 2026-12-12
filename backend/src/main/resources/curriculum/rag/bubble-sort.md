# Bubble Sort Essentials

Bubble Sort repeatedly steps through an array, comparing adjacent pairs `arr[j]` and `arr[j + 1]` and swapping them whenever `arr[j] > arr[j + 1]`. After outer pass `i`, the largest `i + 1` elements have settled in their final positions at indices `n - 1 - i .. n - 1`.

**Complexity & Optimization:** Worst-case and average time complexity are `O(n^2)` comparisons and swaps with `O(1)` auxiliary space (in-place, stable). Tracking `boolean swapped = false` per outer pass lets the loop break early in `O(n)` when the array is already sorted.
