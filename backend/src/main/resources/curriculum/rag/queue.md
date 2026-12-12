# Queues in Java

A Queue enforces First-In-First-Out (FIFO) ordering (`offer` at the tail, `poll` from the head, `peek` at head) in `O(1)` amortized time and `O(n)` space.

**Java 21 Best Practice:** Instantiate `Queue<Integer> q = new ArrayDeque<>();` (ring buffer without `LinkedList` node allocation overhead). Use `poll()` / `peek()` when empty queues should yield `null` rather than throwing `NoSuchElementException`.
