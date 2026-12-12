# Binary Search Tree (BST)

A Binary Search Tree maintains the invariant that for every node `x`, all keys in `x.left` are strictly `< x.val` and all keys in `x.right` are `> x.val`.

**Complexity & Deletion:** Search and insert follow a single root-to-leaf path in `O(h)` time (`O(log n)` when balanced, `O(n)` when skewed). Inorder traversal visits keys in sorted ascending order; deleting a two-child node replaces its value with the inorder successor (minimum of right subtree).
