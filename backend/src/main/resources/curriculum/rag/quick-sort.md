# Quick Sort Reference

Quick Sort picks a pivot (Lomuto uses `arr[high]`) and partitions `[low, high]` so elements `<= pivot` move before index `p` and elements `> pivot` remain right of `p`, then recurses on `[low, p - 1]` and `[p + 1, high]`.

**Complexity & Pitfalls:** Average time is `O(n log n)` with `O(log n)` call-stack space (`O(n)` worst-case time on sorted/all-equal inputs under deterministic last-element pivots). Always place the pivot in its final index `p` so recursive bounds strictly shrink (`high - 1` and `low + 1`).
