# Singly Linked Lists

A Linked List stores elements in nodes linked by `next` references, enabling `O(1)` head insert/delete and `O(n)` index traversal or tail append (without a tail pointer), using `O(n)` heap space.

**Java Pitfalls:** Guard `curr != null` and `curr.next != null` before dereferencing fields to prevent `NullPointerException`, and use a dummy sentinel head node when mutations may replace the first element.
