// Anonymous, aggregate-only community statistics for the public /stats page.
// Nothing here returns per-user data. Group figures are withheld until enough
// people have contributed, so a single user's entries can't be singled out.
export const MIN_USERS = 5;
const BUCKETS = [0, 100, 200, 300, 400, 600, 800, 1200];
const CACHE_MS = 5 * 60 * 1000;
const r = (x) => Math.round((x ?? 0) * 10) / 10;

let cache = { at: 0, data: null };

export async function communityStats(Footprint) {
  if (cache.data && Date.now() - cache.at < CACHE_MS) return cache.data;

  const [summary] = await Footprint.aggregate([
    {
      $group: {
        _id: null,
        users: { $addToSet: "$userId" },
        entries: { $sum: 1 },
        avgTotal: { $avg: "$result.totalKgCO2e" },
        electricity: { $avg: "$result.breakdown.electricity" },
        transport: { $avg: "$result.breakdown.transport" },
        food: { $avg: "$result.breakdown.food" },
        household: { $avg: "$result.breakdown.household" },
        totals: { $push: "$result.totalKgCO2e" },
      },
    },
    {
      $project: {
        _id: 0,
        users: { $size: "$users" },
        entries: 1,
        avgTotal: 1,
        electricity: 1,
        transport: 1,
        food: 1,
        household: 1,
        totals: 1,
      },
    },
  ]);

  const users = summary?.users ?? 0;
  const base = {
    users,
    entries: summary?.entries ?? 0,
    minUsers: MIN_USERS,
    updatedAt: new Date().toISOString(),
  };

  if (users < MIN_USERS) {
    cache = { at: Date.now(), data: { ...base, enoughData: false } };
    return cache.data;
  }

  const sorted = [...summary.totals].sort((a, b) => a - b);
  const median =
    sorted.length % 2
      ? sorted[(sorted.length - 1) / 2]
      : (sorted[sorted.length / 2 - 1] + sorted[sorted.length / 2]) / 2;

  const [diets, trend, distribution] = await Promise.all([
    Footprint.aggregate([
      { $group: { _id: { $ifNull: ["$inputs.diet", "mixed"] }, count: { $sum: 1 } } },
      { $sort: { count: -1 } },
    ]),
    Footprint.aggregate([
      {
        $group: {
          _id: "$month",
          users: { $addToSet: "$userId" },
          avg: { $avg: "$result.totalKgCO2e" },
        },
      },
      { $project: { users: { $size: "$users" }, avg: 1 } },
      { $sort: { _id: -1 } },
      { $limit: 12 },
    ]),
    Footprint.aggregate([
      {
        $bucket: {
          groupBy: "$result.totalKgCO2e",
          boundaries: BUCKETS,
          default: "1200+",
          output: { count: { $sum: 1 } },
        },
      },
    ]),
  ]);

  const data = {
    ...base,
    enoughData: true,
    avgMonthlyKg: r(summary.avgTotal),
    medianMonthlyKg: r(median),
    avgBreakdown: {
      electricity: r(summary.electricity),
      transport: r(summary.transport),
      food: r(summary.food),
      household: r(summary.household),
    },
    diets: diets.map((d) => ({ diet: d._id, share: r((d.count / summary.entries) * 100) })),
    // Months with too few contributors are dropped rather than shown.
    trend: trend
      .filter((m) => m.users >= MIN_USERS)
      .reverse()
      .map((m) => ({ month: m._id, avgKg: r(m.avg), users: m.users })),
    // Every range is listed, including empty ones, so the histogram has no gaps.
    distribution: [...BUCKETS.slice(0, -1), "1200+"].map((lo, i) => ({
      range: lo === "1200+" ? lo : `${lo}–${BUCKETS[i + 1]}`,
      count: distribution.find((b) => b._id === lo)?.count ?? 0,
    })),
  };
  cache = { at: Date.now(), data };
  return data;
}
