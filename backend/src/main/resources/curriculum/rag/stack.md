# Stacks in Java

A Stack enforces Last-In-First-Out (LIFO) ordering where `push`, `pop`, and `peek` operate on the same top end in `O(1)` amortized time and `O(n)` space.

**Java 21 Best Practice:** Use `Deque<Integer> stack = new ArrayDeque<>();` rather than legacy synchronized `java.util.Stack`. Always verify `!stack.isEmpty()` before calling `pop()` or `peek()` to prevent `NoSuchElementException`.
