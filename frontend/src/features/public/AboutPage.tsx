import { Link } from 'react-router-dom';
import { ArrowLeft, ShieldCheck } from 'lucide-react';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';

export function AboutPage() {
  return (
    <div className="min-h-screen bg-[var(--background)] px-6 py-10 text-[var(--foreground)]">
      <main className="mx-auto max-w-4xl space-y-6">
        <div className="flex items-center justify-between">
          <Link to="/">
            <Button variant="ghost" size="sm">
              <ArrowLeft className="h-4 w-4" aria-hidden="true" />
              <span>Back to Home</span>
            </Button>
          </Link>
          <div className="flex gap-2">
            <Link to="/login">
              <Button variant="outline" size="sm">
                Sign In
              </Button>
            </Link>
            <Link to="/register">
              <Button size="sm">Register</Button>
            </Link>
          </div>
        </div>

        <div>
          <h1 className="text-3xl font-bold tracking-tight">AlgoViz Java Architecture</h1>
          <p className="mt-2 text-[var(--muted-foreground)]">
            A modular monolith capstone platform designed around safe Java execution, deterministic
            visualizations, and resilient AI tutoring.
          </p>
        </div>

        <div className="grid gap-4 md:grid-cols-3">
          <Card>
            <CardHeader>
              <CardTitle>P0 Core</CardTitle>
              <Badge variant="success">Essential</Badge>
            </CardHeader>
            <CardContent className="text-sm text-[var(--muted-foreground)]">
              RBAC Auth, LMS courses/lessons, Bubble/Selection/Insertion/Merge/Quick Sort,
              Linear/Binary Search, Stack/Queue/Linked List, and Hardened Docker Java Sandbox.
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <CardTitle>P1 Intelligence</CardTitle>
              <Badge variant="primary">Academic</Badge>
            </CardHeader>
            <CardContent className="text-sm text-[var(--muted-foreground)]">
              BST, Heap, BFS/DFS visualizers, RAG-grounded Gemini AI Tutor with configurable quotas
              &amp; fallback, MCQ assessments, topic mastery, Instructor Studio &amp; Admin
              Governance.
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <CardTitle>P2 Buffer</CardTitle>
              <Badge variant="accent">Optional</Badge>
            </CardHeader>
            <CardContent className="text-sm text-[var(--muted-foreground)]">
              AVL rotations, Dijkstra shortest path, AI practice question generation,
              XP/badges/streaks, opt-in leaderboard, and weakest-topic recommendations.
            </CardContent>
          </Card>
        </div>

        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <ShieldCheck className="h-5 w-5 text-[var(--success)]" aria-hidden="true" />
              <CardTitle>Hardened Sandbox Guarantees</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="text-sm text-[var(--muted-foreground)]">
            Untrusted student code never executes inside the API JVM. Programs run in disposable
            non-root containers with network isolation, dropped Linux capabilities, seccomp
            filtering, read-only root filesystems, strict CPU/memory/PID caps, and an external
            trusted grading boundary.
          </CardContent>
        </Card>
      </main>
    </div>
  );
}
