# Selection Sort Reference

Selection Sort partitions the array into a sorted prefix `[0, i)` and an unsorted suffix `[i, n - 1]`. On each outer iteration `i`, it scans `[i + 1, n - 1]` to find `minIdx`, then swaps `arr[i]` with `arr[minIdx]`.

**Complexity & Properties:** Performs `n(n - 1)/2` comparisons across best, average, and worst cases (`O(n^2)` time, `O(1)` space), at most `O(n)` swaps, and is not stable unless equal keys preserve index order.
