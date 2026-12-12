# HashMap Lookup & Two-Pointers Patterns

Use `Map<Integer, Integer>` (`HashMap`) to convert quadratic `O(n^2)` nested pair scans (like Two Sum) into a single `O(n)` pass by querying `target - nums[i]` against previously indexed values in `O(1)` average time and `O(n)` space.

**Java Edge Cases:** Check for the complement BEFORE inserting the current index so a single element is not paired with itself. When inputs are already sorted, opposing two pointers (`left = 0`, `right = n - 1`) achieve `O(n)` time with `O(1)` extra space.
