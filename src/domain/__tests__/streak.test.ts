import {
    adherence,
    bestStreak,
    currentStreak,
    daysToGoal,
    takenToday,
    totalTaken,
} from "../streak";
import type { DoseLog } from "../types";

const SUPPLEMENT_ID = "creatina";

/** Build a minimal "taken" dose log for tests. */
function takenOn(date: string, opts: Partial<DoseLog> = {}): DoseLog {
  return {
    id: `log-${date}`,
    supplementId: SUPPLEMENT_ID,
    date,
    scheduledAt: `${date}T09:00:00Z`,
    takenAt: `${date}T09:00:00Z`,
    status: "taken",
    source: "manual",
    updatedAt: `${date}T09:00:00Z`,
    ...opts,
  };
}

function pendingOn(date: string): DoseLog {
  return {
    ...takenOn(date),
    status: "pending",
    takenAt: null,
  };
}

const TODAY = new Date(2026, 5, 11, 12); // 2026-06-11 (Thursday)

describe("domain/streak", () => {
  describe("currentStreak", () => {
    it("returns 0 with no logs", () => {
      expect(currentStreak([], TODAY)).toBe(0);
    });

    it("counts a single dose taken today", () => {
      expect(currentStreak([takenOn("2026-06-11")], TODAY)).toBe(1);
    });

    it("counts consecutive taken days ending today", () => {
      const logs = ["2026-06-09", "2026-06-10", "2026-06-11"].map((d) =>
        takenOn(d),
      );
      expect(currentStreak(logs, TODAY)).toBe(3);
    });

    it("uses yesterday as anchor when today is still pending", () => {
      // No dose taken today, but a 4-day run ending yesterday is still alive.
      const logs = ["2026-06-07", "2026-06-08", "2026-06-09", "2026-06-10"].map(
        (d) => takenOn(d),
      );
      expect(currentStreak(logs, TODAY)).toBe(4);
    });

    it("treats a gap as broken even if today is taken", () => {
      // Took 06-08 and 06-11 but missed 06-09 and 06-10.
      const logs = ["2026-06-08", "2026-06-11"].map((d) => takenOn(d));
      expect(currentStreak(logs, TODAY)).toBe(1);
    });

    it("ignores pending entries", () => {
      const logs = [takenOn("2026-06-10"), pendingOn("2026-06-11")];
      // 06-11 pending so anchor falls back to 06-10, streak is 1.
      expect(currentStreak(logs, TODAY)).toBe(1);
    });
  });

  describe("bestStreak", () => {
    it("returns 0 with no logs", () => {
      expect(bestStreak([])).toBe(0);
    });

    it("returns the length of the longest contiguous run", () => {
      const logs = [
        "2026-01-01",
        "2026-01-02",
        "2026-01-03",
        // gap
        "2026-02-01",
        "2026-02-02",
        "2026-02-03",
        "2026-02-04",
        "2026-02-05", // longest run = 5
        // gap
        "2026-03-01",
        "2026-03-02",
      ].map((d) => takenOn(d));
      expect(bestStreak(logs)).toBe(5);
    });

    it("deduplicates same-day duplicates", () => {
      const logs = [
        takenOn("2026-06-10"),
        takenOn("2026-06-10", { id: "dup" }),
      ];
      expect(bestStreak(logs)).toBe(1);
    });
  });

  describe("takenToday", () => {
    it("is true when a taken log exists for today", () => {
      expect(takenToday([takenOn("2026-06-11")], TODAY)).toBe(true);
    });

    it("is false for pending logs", () => {
      expect(takenToday([pendingOn("2026-06-11")], TODAY)).toBe(false);
    });
  });

  describe("totalTaken", () => {
    it("counts only the taken entries", () => {
      const logs = [
        takenOn("2026-06-10"),
        pendingOn("2026-06-11"),
        takenOn("2026-06-09"),
      ];
      expect(totalTaken(logs)).toBe(2);
    });
  });

  describe("adherence", () => {
    it("returns 0/0 ratio for a 0-day range when from > to", () => {
      const result = adherence([], "2026-06-11", "2026-06-10");
      expect(result.total).toBe(0);
      expect(result.ratio).toBe(0);
    });

    it("counts misses for days without taken logs", () => {
      const logs = ["2026-06-09", "2026-06-11"].map((d) => takenOn(d));
      const result = adherence(logs, "2026-06-08", "2026-06-11");
      expect(result.total).toBe(4);
      expect(result.taken).toBe(2);
      expect(result.missed).toBe(2);
      expect(result.ratio).toBeCloseTo(0.5);
    });

    it("returns 100% when every day in range is taken", () => {
      const days = ["2026-06-08", "2026-06-09", "2026-06-10", "2026-06-11"];
      const logs = days.map((d) => takenOn(d));
      const result = adherence(logs, "2026-06-08", "2026-06-11");
      expect(result.ratio).toBe(1);
      expect(result.missed).toBe(0);
    });
  });

  describe("daysToGoal", () => {
    it("returns the gap to the goal", () => {
      expect(daysToGoal(40, 100)).toBe(60);
    });

    it("clamps to 0 when the goal is reached or surpassed", () => {
      expect(daysToGoal(120, 100)).toBe(0);
      expect(daysToGoal(100, 100)).toBe(0);
    });
  });
});
