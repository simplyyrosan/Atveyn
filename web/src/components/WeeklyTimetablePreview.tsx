"use client";

import React, { useMemo, useState } from "react";
import { Clock, MapPin, User, X } from "lucide-react";
import type { PresetScheduleEntry, PresetSubject } from "@/lib/types";

const DAY_NAMES: Record<number, string> = {
  1: "Mon",
  2: "Tue",
  3: "Wed",
  4: "Thu",
  5: "Fri",
  6: "Sat",
  7: "Sun",
};

const FULL_DAY_NAMES: Record<number, string> = {
  1: "Monday",
  2: "Tuesday",
  3: "Wednesday",
  4: "Thursday",
  5: "Friday",
  6: "Saturday",
  7: "Sunday",
};

function toMinutes(hhmm: string): number {
  const [h, m] = hhmm.split(":").map(Number);
  return (h || 0) * 60 + (m || 0);
}

function format12h(hhmm: string): string {
  const [hRaw, m] = hhmm.split(":").map(Number);
  const h = hRaw ?? 0;
  if (h === 12 && (m ?? 0) === 0) return "12:00 NOON";
  const period = h >= 12 ? "PM" : "AM";
  const h12 = h % 12 === 0 ? 12 : h % 12;
  return `${h12}:${String(m ?? 0).padStart(2, "0")} ${period}`;
}

export function MiniTimetableThumbnail({
  subjects,
  schedule,
}: {
  subjects: PresetSubject[];
  schedule: PresetScheduleEntry[];
}) {
  const subjectMap = useMemo(() => {
    const map = new Map<string, PresetSubject>();
    subjects.forEach((s) => map.set(s.key, s));
    return map;
  }, [subjects]);

  const activeDays = useMemo(() => {
    const hasSun = schedule.some((s) => s.dayOfWeek === 7);
    return hasSun ? [1, 2, 3, 4, 5, 6, 7] : [1, 2, 3, 4, 5, 6];
  }, [schedule]);

  const { minMin, maxMin } = useMemo(() => {
    if (schedule.length === 0) return { minMin: 8 * 60, maxMin: 18 * 60 };
    let lo = 24 * 60;
    let hi = 0;
    for (const s of schedule) {
      lo = Math.min(lo, toMinutes(s.startTime));
      hi = Math.max(hi, toMinutes(s.endTime));
    }
    return { minMin: Math.max(6 * 60, Math.floor(lo / 60) * 60), maxMin: Math.min(22 * 60, Math.ceil(hi / 60) * 60) };
  }, [schedule]);

  const totalRange = Math.max(60, maxMin - minMin);

  return (
    <div className="chip-surface rounded-xl p-2.5 overflow-hidden">
      <div className="grid gap-1" style={{ gridTemplateColumns: `repeat(${activeDays.length}, minmax(0, 1fr))` }}>
        {activeDays.map((day) => {
          const dayItems = schedule.filter((s) => s.dayOfWeek === day);
          return (
            <div key={day} className="flex flex-col gap-1">
              <div className="text-[9px] font-semibold text-center text-slate-400 uppercase">{DAY_NAMES[day]}</div>
              <div className="relative h-20 rounded-lg bg-slate-200/60 dark:bg-obsidian/70 overflow-hidden">
                {dayItems.map((item, idx) => {
                  const sub = subjectMap.get(item.subjectKey);
                  const top = ((toMinutes(item.startTime) - minMin) / totalRange) * 100;
                  const height = Math.max(10, ((toMinutes(item.endTime) - toMinutes(item.startTime)) / totalRange) * 100);
                  const color = sub?.colorHex || "#7059FE";
                  return (
                    <div
                      key={`${day}-${idx}`}
                      title={`${sub?.name || item.subjectKey} (${format12h(item.startTime)} - ${format12h(item.endTime)})`}
                      style={{
                        top: `${top}%`,
                        height: `${height}%`,
                        backgroundColor: `${color}CC`,
                      }}
                      className="absolute left-0.5 right-0.5 rounded-[4px]"
                    />
                  );
                })}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

export function WeeklyTimetablePreview({
  subjects,
  schedule,
}: {
  subjects: PresetSubject[];
  schedule: PresetScheduleEntry[];
}) {
  const [selectedEntry, setSelectedEntry] = useState<{
    entry: PresetScheduleEntry;
    subject?: PresetSubject;
  } | null>(null);
  const [mobileDay, setMobileDay] = useState<number>(1);

  const subjectMap = useMemo(() => {
    const map = new Map<string, PresetSubject>();
    subjects.forEach((s) => map.set(s.key, s));
    return map;
  }, [subjects]);

  const activeDays = useMemo(() => {
    const hasSun = schedule.some((s) => s.dayOfWeek === 7);
    return hasSun ? [1, 2, 3, 4, 5, 6, 7] : [1, 2, 3, 4, 5, 6];
  }, [schedule]);

  const { startHour, endHour, hours } = useMemo(() => {
    if (schedule.length === 0) {
      return { startHour: 8, endHour: 17, hours: [8, 9, 10, 11, 12, 13, 14, 15, 16, 17] };
    }
    let minH = 23;
    let maxH = 0;
    for (const s of schedule) {
      minH = Math.min(minH, Math.floor(toMinutes(s.startTime) / 60));
      maxH = Math.max(maxH, Math.ceil(toMinutes(s.endTime) / 60));
    }
    const sH = Math.max(6, minH);
    const eH = Math.max(sH + 2, Math.min(22, maxH));
    const list: number[] = [];
    for (let h = sH; h <= eH; h++) list.push(h);
    return { startHour: sH, endHour: eH, hours: list };
  }, [schedule]);

  const pxPerHour = 68;
  const totalHeight = (endHour - startHour) * pxPerHour;
  const minMinute = startHour * 60;

  if (schedule.length === 0) {
    return (
      <div className="card-surface rounded-2xl p-8 text-center text-sm text-slate-500 dark:text-slate-400">
        No weekly schedule slots available to preview.
      </div>
    );
  }

  return (
    <div className="space-y-4">
      {/* Mobile Day Switcher */}
      <div className="flex md:hidden gap-1.5 overflow-x-auto pb-1">
        {activeDays.map((day) => (
          <button
            key={day}
            type="button"
            onClick={() => setMobileDay(day)}
            className={`px-3.5 py-2 rounded-xl text-xs font-semibold shrink-0 transition ${
              mobileDay === day
                ? "bg-brand text-white"
                : "chip-surface text-slate-600 dark:text-slate-300"
            }`}
          >
            {DAY_NAMES[day]}
          </button>
        ))}
      </div>

      {/* Mobile Day List View */}
      <div className="md:hidden space-y-2.5">
        {schedule.filter((e) => e.dayOfWeek === mobileDay).length === 0 ? (
          <div className="card-surface rounded-2xl p-6 text-center text-xs text-slate-500 dark:text-slate-400">
            No classes scheduled on {FULL_DAY_NAMES[mobileDay]}.
          </div>
        ) : (
          schedule
            .filter((e) => e.dayOfWeek === mobileDay)
            .map((entry, idx) => {
              const sub = subjectMap.get(entry.subjectKey);
              const color = sub?.colorHex || "#7059FE";
              return (
                <button
                  key={`${mobileDay}-${idx}`}
                  type="button"
                  onClick={() => setSelectedEntry({ entry, subject: sub })}
                  className="w-full text-left card-surface rounded-2xl p-3.5 flex items-center gap-3 transition hover:border-brand/50"
                >
                  <span
                    className="w-1.5 h-11 rounded-full shrink-0"
                    style={{ backgroundColor: color }}
                  />
                  <div className="flex-1 min-w-0">
                    <div className="font-semibold text-sm truncate">{sub?.name || entry.subjectKey}</div>
                    <div className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                      {format12h(entry.startTime)} &ndash; {format12h(entry.endTime)}
                      {entry.room ? ` • ${entry.room}` : ""}
                    </div>
                  </div>
                  <span
                    className="text-[10px] font-bold uppercase px-2 py-1 rounded-lg"
                    style={{ backgroundColor: `${color}22`, color }}
                  >
                    {entry.classType}
                  </span>
                </button>
              );
            })
        )}
      </div>

      {/* Desktop Responsive Horizontal-Days / Vertical-Time Grid */}
      <div className="hidden md:block card-surface rounded-2xl p-4 overflow-x-auto">
        <div className="min-w-[780px]">
          {/* Horizontal Day Headers */}
          <div
            className="grid border-b border-slate-200 dark:border-rim pb-2.5 mb-2"
            style={{ gridTemplateColumns: `72px repeat(${activeDays.length}, minmax(0, 1fr))` }}
          >
            <div className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider pl-2">Time</div>
            {activeDays.map((day) => (
              <div key={day} className="text-center text-xs font-bold uppercase tracking-wide">
                {FULL_DAY_NAMES[day]}
              </div>
            ))}
          </div>

          {/* Vertical Time Grid */}
          <div
            className="grid relative"
            style={{
              gridTemplateColumns: `72px repeat(${activeDays.length}, minmax(0, 1fr))`,
              height: `${totalHeight + 16}px`,
            }}
          >
            {/* Hour labels */}
            <div className="relative">
              {hours.map((h) => (
                <div
                  key={h}
                  style={{ top: `${(h - startHour) * pxPerHour}px` }}
                  className="absolute left-0 right-2 text-[11px] text-slate-400 font-medium -translate-y-2"
                >
                  {format12h(`${String(h).padStart(2, "0")}:00`)}
                </div>
              ))}
            </div>

            {/* Day columns */}
            {activeDays.map((day) => {
              const items = schedule.filter((s) => s.dayOfWeek === day);
              return (
                <div
                  key={day}
                  className="relative border-l border-slate-200/70 dark:border-rim/70"
                  style={{ height: `${totalHeight}px` }}
                >
                  {/* Hour horizontal guide lines */}
                  {hours.map((h) => (
                    <div
                      key={h}
                      style={{ top: `${(h - startHour) * pxPerHour}px` }}
                      className="absolute left-0 right-0 border-t border-slate-200/50 dark:border-rim/40 pointer-events-none"
                    />
                  ))}

                  {/* Class / Lab Blocks */}
                  {items.map((entry, idx) => {
                    const sub = subjectMap.get(entry.subjectKey);
                    const color = sub?.colorHex || "#7059FE";
                    const topPx = ((toMinutes(entry.startTime) - minMinute) / 60) * pxPerHour;
                    const durationMins = Math.max(30, toMinutes(entry.endTime) - toMinutes(entry.startTime));
                    const heightPx = Math.max(38, (durationMins / 60) * pxPerHour - 4);
                    const isLongBlock = durationMins >= 90;

                    return (
                      <button
                        key={`${day}-${idx}`}
                        type="button"
                        onClick={() => setSelectedEntry({ entry, subject: sub })}
                        style={{
                          top: `${topPx + 2}px`,
                          height: `${heightPx}px`,
                          backgroundColor: `${color}22`,
                          borderColor: `${color}66`,
                        }}
                        className="absolute left-1.5 right-1.5 rounded-xl border p-2 text-left flex flex-col justify-between overflow-hidden transition hover:scale-[1.015] hover:shadow-md focus:outline-none focus:ring-2 focus:ring-brand"
                      >
                        <div className="flex items-start justify-between gap-1">
                          <span className="font-bold text-xs leading-tight line-clamp-2" style={{ color }}>
                            {sub?.name || entry.subjectKey}
                          </span>
                          {(isLongBlock || entry.classType !== "LECTURE") && (
                            <span
                              className="text-[9px] font-bold uppercase px-1.5 py-0.5 rounded shrink-0"
                              style={{ backgroundColor: `${color}30`, color }}
                            >
                              {entry.classType}
                            </span>
                          )}
                        </div>
                        <div className="text-[10px] text-slate-600 dark:text-slate-300 font-medium truncate">
                          {format12h(entry.startTime)} &ndash; {format12h(entry.endTime)}
                          {entry.room ? ` • ${entry.room}` : ""}
                        </div>
                      </button>
                    );
                  })}
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* Inspect Block Modal */}
      {selectedEntry && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setSelectedEntry(null)}
        >
          <div
            className="card-surface rounded-2xl p-5 max-w-sm w-full shadow-2xl space-y-3"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <span
                  className="inline-block text-[10px] font-bold uppercase px-2 py-0.5 rounded-md mb-1.5"
                  style={{
                    backgroundColor: `${selectedEntry.subject?.colorHex || "#7059FE"}24`,
                    color: selectedEntry.subject?.colorHex || "#7059FE",
                  }}
                >
                  {selectedEntry.entry.classType} &bull; {FULL_DAY_NAMES[selectedEntry.entry.dayOfWeek]}
                </span>
                <h4 className="text-lg font-bold">{selectedEntry.subject?.name || selectedEntry.entry.subjectKey}</h4>
                {selectedEntry.subject?.code && (
                  <p className="text-xs text-slate-500 dark:text-slate-400">Code: {selectedEntry.subject.code}</p>
                )}
              </div>
              <button
                type="button"
                onClick={() => setSelectedEntry(null)}
                className="chip-surface p-1.5 rounded-lg hover:opacity-80"
                aria-label="Close slot details"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="space-y-2 text-sm text-slate-600 dark:text-slate-300 pt-1">
              <div className="flex items-center gap-2">
                <Clock className="w-4 h-4 text-brand-light" />
                <span>
                  {format12h(selectedEntry.entry.startTime)} &ndash; {format12h(selectedEntry.entry.endTime)}
                </span>
              </div>
              {selectedEntry.entry.room && (
                <div className="flex items-center gap-2">
                  <MapPin className="w-4 h-4 text-brand-light" />
                  <span>Room: {selectedEntry.entry.room}</span>
                </div>
              )}
              {selectedEntry.entry.faculty && (
                <div className="flex items-center gap-2">
                  <User className="w-4 h-4 text-brand-light" />
                  <span>Faculty: {selectedEntry.entry.faculty}</span>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
