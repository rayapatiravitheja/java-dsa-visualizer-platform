import { useMemo, useState } from 'react';
import { Code2, PlayCircle, Search } from 'lucide-react';
import {
  ALGORITHM_CATEGORIES,
  normalizeAlgorithmCategory,
  type AlgorithmCategoryMeta,
} from '@/features/visualizer/algorithmCategories';
import { Badge } from '@/shared/ui/Badge';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { Input } from '@/shared/ui/FormControls';
import type { AlgorithmCategory, AlgorithmSummary } from '@/types/api';

export interface AlgorithmCatalogBrowserProps {
  catalog: AlgorithmSummary[];
  selectedSlug: string;
  onSelect: (slug: string) => void;
}

function sortAlgorithms(items: AlgorithmSummary[]): AlgorithmSummary[] {
  return [...items].sort((a, b) => {
    const orderDiff = (a.displayOrder ?? 0) - (b.displayOrder ?? 0);
    if (orderDiff !== 0) {
      return orderDiff;
    }
    return a.name.localeCompare(b.name);
  });
}

function groupBySubCategory(
  items: AlgorithmSummary[],
): Array<{ subCategory: string | null; items: AlgorithmSummary[] }> {
  const groups = new Map<string, AlgorithmSummary[]>();
  const orderedKeys: string[] = [];

  for (const item of sortAlgorithms(items)) {
    const key = item.subCategory ?? '';
    if (!groups.has(key)) {
      groups.set(key, []);
      orderedKeys.push(key);
    }
    groups.get(key)!.push(item);
  }

  return orderedKeys.map((key) => ({
    subCategory: key === '' ? null : key,
    items: groups.get(key) ?? [],
  }));
}

export function AlgorithmCatalogBrowser({
  catalog,
  selectedSlug,
  onSelect,
}: AlgorithmCatalogBrowserProps) {
  const [activeCategory, setActiveCategory] = useState<'ALL' | AlgorithmCategory>('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [liveTraceOnly, setLiveTraceOnly] = useState(false);

  const countsByCategory = useMemo(() => {
    const counts = new Map<AlgorithmCategory, number>();
    for (const item of catalog) {
      const cat = normalizeAlgorithmCategory(item.category);
      counts.set(cat, (counts.get(cat) ?? 0) + 1);
    }
    return counts;
  }, [catalog]);

  const filteredCatalog = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return catalog.filter((item) => {
      if (liveTraceOnly && !item.traceSupported) {
        return false;
      }
      if (
        activeCategory !== 'ALL' &&
        normalizeAlgorithmCategory(item.category) !== activeCategory
      ) {
        return false;
      }
      if (q.length > 0) {
        const matchesName = item.name.toLowerCase().includes(q);
        const matchesSlug = item.slug.toLowerCase().includes(q);
        const matchesSub = (item.subCategory ?? '').toLowerCase().includes(q);
        if (!matchesName && !matchesSlug && !matchesSub) {
          return false;
        }
      }
      return true;
    });
  }, [activeCategory, catalog, liveTraceOnly, searchQuery]);

  const visibleSections = useMemo(() => {
    const byCategory = new Map<AlgorithmCategory, AlgorithmSummary[]>();
    for (const item of filteredCatalog) {
      const cat = normalizeAlgorithmCategory(item.category);
      if (!byCategory.has(cat)) {
        byCategory.set(cat, []);
      }
      byCategory.get(cat)!.push(item);
    }

    const categoriesToRender: AlgorithmCategoryMeta[] =
      activeCategory === 'ALL'
        ? ALGORITHM_CATEGORIES.filter((meta) => (byCategory.get(meta.category)?.length ?? 0) > 0)
        : ALGORITHM_CATEGORIES.filter((meta) => meta.category === activeCategory);

    return categoriesToRender.map((meta) => ({
      meta,
      subGroups: groupBySubCategory(byCategory.get(meta.category) ?? []),
    }));
  }, [activeCategory, filteredCatalog]);

  return (
    <Card data-testid="algorithm-catalog-browser">
      <CardHeader className="flex-col items-stretch gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <CardTitle>DSA Curriculum Directory (14 Categories)</CardTitle>
          <p className="mt-0.5 text-xs text-[var(--muted-foreground)]">
            Browse all {catalog.length} algorithms category-wise with complexities, stability, and
            live trace availability.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="relative w-60">
            <Search
              className="pointer-events-none absolute top-2.5 left-2.5 h-4 w-4 text-[var(--muted-foreground)]"
              aria-hidden="true"
            />
            <Input
              aria-label="Search algorithms"
              label=""
              placeholder="Search algorithms..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="pl-8"
            />
          </div>

          <label className="inline-flex cursor-pointer items-center gap-2 rounded-md border border-[var(--border)] bg-[var(--card)] px-3 py-2 text-xs font-medium select-none">
            <input
              type="checkbox"
              checked={liveTraceOnly}
              onChange={(e) => setLiveTraceOnly(e.target.checked)}
              className="h-3.5 w-3.5 accent-[var(--primary)]"
            />
            <span>Live Trace Only</span>
          </label>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        <div
          className="flex flex-wrap gap-1.5"
          role="tablist"
          aria-label="Algorithm category filter"
        >
          <button
            type="button"
            role="tab"
            aria-selected={activeCategory === 'ALL'}
            onClick={() => setActiveCategory('ALL')}
            className={`cursor-pointer rounded-full border px-3 py-1 text-xs font-medium transition-colors ${
              activeCategory === 'ALL'
                ? 'border-[var(--primary)] bg-[var(--primary)] text-white'
                : 'border-[var(--border)] bg-[var(--muted)]/50 text-[var(--foreground)] hover:bg-[var(--muted)]'
            }`}
          >
            All Categories ({catalog.length})
          </button>

          {ALGORITHM_CATEGORIES.map((meta) => {
            const count = countsByCategory.get(meta.category) ?? 0;
            const selected = activeCategory === meta.category;
            return (
              <button
                key={meta.category}
                type="button"
                role="tab"
                aria-selected={selected}
                title={meta.title}
                onClick={() => setActiveCategory(meta.category)}
                className={`cursor-pointer rounded-full border px-3 py-1 text-xs font-medium transition-colors ${
                  selected
                    ? 'border-[var(--primary)] bg-[var(--primary)] text-white'
                    : 'border-[var(--border)] bg-[var(--card)] text-[var(--foreground)] hover:bg-[var(--muted)]'
                }`}
              >
                {meta.number}. {meta.shortTitle} ({count})
              </button>
            );
          })}
        </div>

        {visibleSections.length === 0 ? (
          <div className="rounded-lg border border-dashed border-[var(--border)] p-6 text-center text-sm text-[var(--muted-foreground)]">
            No algorithms match the current filter.
          </div>
        ) : (
          <div className="max-h-[420px] space-y-5 overflow-y-auto pr-1">
            {visibleSections.map(({ meta, subGroups }) => (
              <section key={meta.category} className="space-y-2.5">
                <div className="flex flex-wrap items-baseline justify-between gap-2 border-b border-[var(--border)] pb-1.5">
                  <h2 className="text-sm font-semibold text-[var(--foreground)]">{meta.title}</h2>
                  <span className="text-[11px] text-[var(--muted-foreground)]">
                    {meta.learningOrderHint}
                  </span>
                </div>

                {subGroups.length === 0 ? (
                  <p className="text-xs text-[var(--muted-foreground)]">
                    No matching algorithms in this category.
                  </p>
                ) : (
                  subGroups.map((group) => (
                    <div key={group.subCategory ?? 'default'} className="space-y-2">
                      {group.subCategory ? (
                        <h3 className="text-xs font-semibold tracking-wide text-[var(--muted-foreground)] uppercase">
                          {group.subCategory}
                        </h3>
                      ) : null}

                      <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
                        {group.items.map((item) => {
                          const isSelected = item.slug === selectedSlug;
                          return (
                            <button
                              key={item.slug}
                              type="button"
                              onClick={() => onSelect(item.slug)}
                              className={`flex cursor-pointer flex-col justify-between gap-2 rounded-lg border p-3 text-left transition-colors ${
                                isSelected
                                  ? 'border-[var(--primary)] bg-[var(--primary)]/5 ring-1 ring-[var(--primary)]'
                                  : 'border-[var(--border)] bg-[var(--card)] hover:border-[var(--primary)]/50 hover:bg-[var(--muted)]/40'
                              }`}
                            >
                              <div className="flex items-start justify-between gap-2">
                                <span className="text-sm font-semibold text-[var(--foreground)]">
                                  {item.name}
                                </span>
                                <Badge variant={item.traceSupported ? 'success' : 'outline'}>
                                  {item.traceSupported ? (
                                    <>
                                      <PlayCircle className="h-3 w-3" aria-hidden="true" />
                                      <span>Live Trace</span>
                                    </>
                                  ) : (
                                    <>
                                      <Code2 className="h-3 w-3" aria-hidden="true" />
                                      <span>Java Reference</span>
                                    </>
                                  )}
                                </Badge>
                              </div>

                              <div className="flex flex-wrap items-center gap-1.5">
                                <Badge variant="outline">{item.timeComplexity}</Badge>
                                <Badge variant="outline">Space: {item.spaceComplexity}</Badge>
                                {item.stable !== null && item.stable !== undefined ? (
                                  <Badge variant={item.stable ? 'primary' : 'warning'}>
                                    {item.stable ? 'Stable' : 'Unstable'}
                                  </Badge>
                                ) : null}
                              </div>
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  ))
                )}
              </section>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
