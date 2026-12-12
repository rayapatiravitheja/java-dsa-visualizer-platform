# AVL Self-Balancing Binary Search Tree

An AVL Tree keeps height balanced by enforcing `balanceFactor(node) = height(left) - height(right) in [-1, +1]` after every insertion or deletion.

**Rotations & Complexity:** Four structural cases (`LL` -> right rotate, `RR` -> left rotate, `LR` -> left-then-right rotate, `RL` -> right-then-left rotate) rebalance along the ancestor path in `O(log n)` time, guaranteeing worst-case `O(log n)` search, insert, and delete.
