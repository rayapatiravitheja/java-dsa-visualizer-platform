# Insertion Sort Reference

Insertion Sort builds a sorted prefix `[0, i]` by holding `key = arr[i]` and shifting larger elements right (`arr[j + 1] = arr[j]`) while `j >= 0 && arr[j] > key`, then placing `key` at `j + 1`.

**Complexity & Properties:** Best-case time is `O(n)` on nearly sorted inputs; worst-case and average time are `O(n^2)`. Insertion Sort is stable, in-place (`O(1)` auxiliary space), and efficient for small subarrays.
